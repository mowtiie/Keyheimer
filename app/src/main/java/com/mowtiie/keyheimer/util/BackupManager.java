package com.mowtiie.keyheimer.util;

import java.util.Base64;

import com.mowtiie.keyheimer.data.Check;
import com.mowtiie.keyheimer.data.Secret;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class BackupManager {

    private static final int SCHEMA_VERSION = 1;
    private static final int MAX_IMPORT_CHARS = 20_000_000;
    private static final int MAX_IMPORT_SECRETS = 1000;
    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_HINT_LENGTH = 1000;
    private static final int MIN_SALT_BYTES = 8;
    private static final int MAX_SALT_BYTES = 64;
    private static final int MIN_ITERATIONS = 10_000;
    private static final int MAX_ITERATIONS = 2_000_000;
    private static final int HASH_BYTES = 32;
    public static final int MAX_HISTORY = 100;

    private BackupManager() {
    }

    public static void exportToJson(List<Secret> secrets, OutputStream outputStream)
            throws JSONException, IOException {
        JSONObject root = new JSONObject();
        root.put("schemaVersion", SCHEMA_VERSION);
        root.put("exportedAt", System.currentTimeMillis());

        JSONArray secretsArray = new JSONArray();
        for (Secret secret : secrets) {
            secretsArray.put(toJson(secret));
        }
        root.put("secrets", secretsArray);

        try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
            writer.write(root.toString(2));
        }
    }

    public static List<Secret> importFromJson(InputStream inputStream) throws JSONException, IOException {
        return parse(readText(inputStream));
    }

    /** The whole file, refused if it is too large to be a backup. */
    public static String readText(InputStream inputStream) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
                if (builder.length() > MAX_IMPORT_CHARS) {
                    throw new IOException("Backup file is too large");
                }
            }
        }
        return builder.toString();
    }

    public static List<Secret> parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        int schemaVersion = root.optInt("schemaVersion", 1);
        if (schemaVersion < 1 || schemaVersion > SCHEMA_VERSION) {
            throw new JSONException("Unsupported schema version: " + schemaVersion);
        }
        JSONArray secretsArray = root.getJSONArray("secrets");
        if (secretsArray.length() > MAX_IMPORT_SECRETS) {
            throw new JSONException("Too many secrets");
        }

        List<Secret> imported = new ArrayList<>();
        for (int i = 0; i < secretsArray.length(); i++) {
            imported.add(fromJson(secretsArray.getJSONObject(i)));
        }
        return imported;
    }

    public static List<Secret> withoutDuplicates(List<Secret> existing, List<Secret> imported) {
        Set<String> known = new HashSet<>();
        for (Secret secret : existing) {
            known.add(identityKey(secret));
        }
        List<Secret> fresh = new ArrayList<>();
        for (Secret secret : imported) {
            if (known.add(identityKey(secret))) {
                fresh.add(secret);
            }
        }
        return fresh;
    }

    private static String identityKey(Secret secret) {
        return Base64.getEncoder().encodeToString(secret.getSalt()) + ":" + secret.getHash();
    }

    private static JSONObject toJson(Secret secret) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("name", shortened(secret.getName(), MAX_NAME_LENGTH));
        object.put("hint", secret.getHint() == null
                ? JSONObject.NULL : shortened(secret.getHint(), MAX_HINT_LENGTH));
        object.put("salt", Base64.getEncoder().encodeToString(secret.getSalt()));
        object.put("hash", secret.getHash());
        object.put("iterations", secret.getIterations());
        object.put("intervalValue", secret.getIntervalValue());
        object.put("intervalUnit", secret.getIntervalUnit().name());
        object.put("reminderHour", secret.getReminderHour());
        object.put("reminderMinute", secret.getReminderMinute());
        object.put("nextTriggerAt", secret.getNextTriggerAt());
        object.put("lastVerifiedAt", secret.getLastVerifiedAt() == null ? JSONObject.NULL : secret.getLastVerifiedAt());
        object.put("successCount", secret.getSuccessCount());
        object.put("failCount", secret.getFailCount());
        object.put("active", secret.isActive());
        object.put("growInterval", secret.isGrowInterval());
        object.put("multiplier", secret.getMultiplier());
        object.put("dueAt", secret.getDueAt() == null ? JSONObject.NULL : secret.getDueAt());
        JSONArray history = new JSONArray();
        for (Check check : secret.getHistory()) {
            history.put(new JSONObject()
                    .put("checkedAt", check.getCheckedAt())
                    .put("passed", check.isPassed()));
        }
        object.put("history", history);
        return object;
    }

    private static Secret fromJson(JSONObject object) throws JSONException {
        Secret secret = new Secret();
        secret.setId(UUID.randomUUID().toString());
        secret.setName(object.getString("name"));
        secret.setHint(object.isNull("hint") ? null : object.getString("hint"));
        secret.setSalt(Base64.getDecoder().decode(object.getString("salt")));
        secret.setHash(object.getString("hash"));
        secret.setIterations(object.getInt("iterations"));
        secret.setIntervalValue(object.getInt("intervalValue"));
        secret.setIntervalUnit(Secret.IntervalUnit.valueOf(object.getString("intervalUnit")));
        secret.setReminderHour(object.getInt("reminderHour"));
        secret.setReminderMinute(object.getInt("reminderMinute"));
        secret.setNextTriggerAt(object.getLong("nextTriggerAt"));
        secret.setLastVerifiedAt(object.isNull("lastVerifiedAt") ? null : object.getLong("lastVerifiedAt"));
        secret.setSuccessCount(object.optInt("successCount", 0));
        secret.setFailCount(object.optInt("failCount", 0));
        secret.setActive(object.getBoolean("active"));
        // Added in 1.3: absent from older backups.
        secret.setGrowInterval(object.optBoolean("growInterval", false));
        secret.setMultiplier(object.optInt("multiplier", 1));
        secret.setDueAt(object.isNull("dueAt") ? null : object.getLong("dueAt"));
        secret.setHistory(historyFromJson(object.optJSONArray("history")));
        validate(secret);
        return secret;
    }

    private static List<Check> historyFromJson(JSONArray array) throws JSONException {
        List<Check> history = new ArrayList<>();
        if (array == null) {
            return history;
        }
        if (array.length() > MAX_HISTORY) {
            throw new JSONException("History too long");
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject check = array.getJSONObject(i);
            long checkedAt = check.getLong("checkedAt");
            if (checkedAt < 0) {
                throw new JSONException("Invalid check time");
            }
            history.add(new Check(checkedAt, check.getBoolean("passed")));
        }
        return history;
    }

    /** Earlier versions accepted longer text, which must not make the whole backup unreadable. */
    private static String shortened(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private static void validate(Secret secret) throws JSONException {
        String name = secret.getName().trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new JSONException("Invalid name");
        }
        secret.setName(name);
        if (secret.getHint() != null && secret.getHint().length() > MAX_HINT_LENGTH) {
            throw new JSONException("Invalid hint");
        }
        if (secret.getSalt().length < MIN_SALT_BYTES || secret.getSalt().length > MAX_SALT_BYTES) {
            throw new JSONException("Invalid salt");
        }
        if (secret.getIterations() < MIN_ITERATIONS || secret.getIterations() > MAX_ITERATIONS) {
            throw new JSONException("Invalid iteration count");
        }
        try {
            if (Base64.getDecoder().decode(secret.getHash()).length != HASH_BYTES) {
                throw new JSONException("Invalid hash");
            }
        } catch (IllegalArgumentException e) {
            throw new JSONException("Invalid hash");
        }
        if (!IntervalConverter.isValidInterval(secret.getIntervalValue(), secret.getIntervalUnit())) {
            throw new JSONException("Invalid interval");
        }
        if (secret.getReminderHour() < 0 || secret.getReminderHour() > 23
                || secret.getReminderMinute() < 0 || secret.getReminderMinute() > 59) {
            throw new JSONException("Invalid reminder time");
        }
        if (secret.getSuccessCount() < 0 || secret.getFailCount() < 0) {
            throw new JSONException("Invalid counters");
        }
        int multiplier = secret.getMultiplier();
        if (multiplier < 1 || multiplier > Growth.MAX_MULTIPLIER || Integer.bitCount(multiplier) != 1) {
            throw new JSONException("Invalid multiplier");
        }
        if (secret.getDueAt() != null && secret.getDueAt() < 0) {
            throw new JSONException("Invalid due time");
        }
    }
}