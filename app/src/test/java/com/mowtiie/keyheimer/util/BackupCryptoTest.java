package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

public class BackupCryptoTest {

    private static final byte[] PLAIN =
            "{\"schemaVersion\":1,\"secrets\":[]}".getBytes(StandardCharsets.UTF_8);
    private static final char[] PASSWORD = "long enough".toCharArray();

    private static String encrypted() throws Exception {
        return BackupCrypto.encrypt(PLAIN, PASSWORD);
    }

    @Test
    public void theRightPasswordGetsTheBackupBack() throws Exception {
        String envelope = encrypted();

        assertTrue(BackupCrypto.isEncrypted(envelope));
        assertFalse(envelope.contains("schemaVersion"));
        assertArrayEquals(PLAIN, BackupCrypto.decrypt(envelope, PASSWORD));
    }

    @Test
    public void aWrongPasswordIsRejected() throws Exception {
        String envelope = encrypted();

        assertThrows(GeneralSecurityException.class,
                () -> BackupCrypto.decrypt(envelope, "long enougj".toCharArray()));
    }

    @Test
    public void aChangedPayloadIsRejected() throws Exception {
        JSONObject envelope = new JSONObject(encrypted());
        byte[] data = Base64.getDecoder().decode(envelope.getString("data"));
        data[0] ^= 1;
        envelope.put("data", Base64.getEncoder().encodeToString(data));

        assertThrows(GeneralSecurityException.class,
                () -> BackupCrypto.decrypt(envelope.toString(), PASSWORD));
    }

    @Test
    public void iterationCountsOutsideTheBoundsAreRefused() throws Exception {
        String envelope = encrypted();
        for (int iterations : new int[]{1, 99_999, 2_000_001, Integer.MAX_VALUE}) {
            String changed = new JSONObject(envelope).put("iterations", iterations).toString();
            assertThrows(JSONException.class, () -> BackupCrypto.decrypt(changed, PASSWORD));
        }
    }

    @Test
    public void plainBackupsAndOtherFilesAreNotEncrypted() {
        assertFalse(BackupCrypto.isEncrypted(new String(PLAIN, StandardCharsets.UTF_8)));
        assertFalse(BackupCrypto.isEncrypted("not json"));
    }
}
