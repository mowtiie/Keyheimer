package com.mowtiie.keyheimer.util;

import org.json.JSONException;
import org.json.JSONObject;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The envelope of a password-protected backup: AES-256-GCM with a PBKDF2 key, around the same
 * JSON a plain backup holds. A changed salt, count, IV or payload fails to decrypt.
 */
public final class BackupCrypto {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final String FORMAT = "keyheimer-encrypted-backup";
    private static final int VERSION = 1;
    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int SALT_BYTES_MIN = 16;
    private static final int SALT_BYTES_MAX = 64;
    // Bounds what an untrusted file can make the phone compute, and refuses a weakened one.
    private static final int MIN_ITERATIONS = 100_000;
    private static final int MAX_ITERATIONS = 2_000_000;

    private BackupCrypto() {
    }

    public static boolean isEncrypted(String text) {
        try {
            return FORMAT.equals(new JSONObject(text).optString("format"));
        } catch (JSONException e) {
            return false;
        }
    }

    public static String encrypt(byte[] plain, char[] password)
            throws GeneralSecurityException, JSONException {
        byte[] salt = HashUtil.generateSalt();
        byte[] iv = new byte[IV_BYTES];
        new SecureRandom().nextBytes(iv);
        byte[] data = run(Cipher.ENCRYPT_MODE, plain, password, salt, iv, HashUtil.DEFAULT_ITERATIONS);

        Base64.Encoder base64 = Base64.getEncoder();
        return new JSONObject()
                .put("format", FORMAT)
                .put("version", VERSION)
                .put("iterations", HashUtil.DEFAULT_ITERATIONS)
                .put("salt", base64.encodeToString(salt))
                .put("iv", base64.encodeToString(iv))
                .put("data", base64.encodeToString(data))
                .toString();
    }

    /**
     * @throws GeneralSecurityException if the password is wrong or the file was changed
     * @throws JSONException if the file is not a backup this version can read
     */
    public static byte[] decrypt(String envelope, char[] password)
            throws GeneralSecurityException, JSONException {
        JSONObject root = new JSONObject(envelope);
        if (!FORMAT.equals(root.optString("format")) || root.getInt("version") != VERSION) {
            throw new JSONException("Unsupported backup format");
        }
        int iterations = root.getInt("iterations");
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw new JSONException("Invalid iteration count");
        }
        byte[] salt = decode(root.getString("salt"));
        byte[] iv = decode(root.getString("iv"));
        if (salt.length < SALT_BYTES_MIN || salt.length > SALT_BYTES_MAX || iv.length != IV_BYTES) {
            throw new JSONException("Invalid salt or IV");
        }
        return run(Cipher.DECRYPT_MODE, decode(root.getString("data")), password, salt, iv, iterations);
    }

    private static byte[] decode(String value) throws JSONException {
        try {
            return Base64.getDecoder().decode(value);
        } catch (IllegalArgumentException e) {
            throw new JSONException("Invalid encoding");
        }
    }

    private static byte[] run(int mode, byte[] input, char[] password, byte[] salt, byte[] iv,
                              int iterations) throws GeneralSecurityException {
        byte[] key = Base64.getDecoder().decode(HashUtil.hash(password, salt, iterations));
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(input);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }
}
