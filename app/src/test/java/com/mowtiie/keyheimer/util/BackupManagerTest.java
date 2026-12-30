package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.mowtiie.keyheimer.data.Check;
import com.mowtiie.keyheimer.data.Secret;

import org.json.JSONException;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

public class BackupManagerTest {

    private static final int ITERATIONS = 10_000;

    private static Secret secret() {
        byte[] salt = HashUtil.generateSalt();
        Secret secret = new Secret();
        secret.setId("original-id");
        secret.setName("Vault master");
        secret.setHint("the first pet");
        secret.setSalt(salt);
        secret.setIterations(ITERATIONS);
        secret.setHash(HashUtil.hash("passphrase".toCharArray(), salt, ITERATIONS));
        secret.setIntervalValue(2);
        secret.setIntervalUnit(Secret.IntervalUnit.WEEK);
        secret.setReminderHour(7);
        secret.setReminderMinute(30);
        secret.setNextTriggerAt(1_800_000_000_000L);
        secret.setLastVerifiedAt(1_700_000_000_000L);
        secret.setSuccessCount(4);
        secret.setFailCount(1);
        secret.setActive(true);
        return secret;
    }

    private static byte[] export(Secret secret) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BackupManager.exportToJson(Collections.singletonList(secret), out);
        return out.toByteArray();
    }

    private static List<Secret> importFrom(byte[] json) throws Exception {
        return BackupManager.importFromJson(new ByteArrayInputStream(json));
    }

    private static List<Secret> importFrom(String json) throws Exception {
        return importFrom(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void roundTrip_preservesFieldsAndAssignsAFreshId() throws Exception {
        Secret original = secret();

        Secret imported = importFrom(export(original)).get(0);

        assertNotEquals(original.getId(), imported.getId());
        assertEquals(original.getName(), imported.getName());
        assertEquals(original.getHint(), imported.getHint());
        assertArrayEquals(original.getSalt(), imported.getSalt());
        assertEquals(original.getHash(), imported.getHash());
        assertEquals(original.getIterations(), imported.getIterations());
        assertEquals(original.getIntervalValue(), imported.getIntervalValue());
        assertEquals(original.getIntervalUnit(), imported.getIntervalUnit());
        assertEquals(original.getReminderHour(), imported.getReminderHour());
        assertEquals(original.getReminderMinute(), imported.getReminderMinute());
        assertEquals(original.getNextTriggerAt(), imported.getNextTriggerAt());
        assertEquals(original.getLastVerifiedAt(), imported.getLastVerifiedAt());
        assertEquals(original.getSuccessCount(), imported.getSuccessCount());
        assertEquals(original.getFailCount(), imported.getFailCount());
        assertTrue(imported.isActive());
    }

    @Test
    public void roundTrip_keepsGrowthDueAndHistory() throws Exception {
        Secret original = secret();
        original.setGrowInterval(true);
        original.setMultiplier(4);
        original.setDueAt(1_750_000_000_000L);
        original.setHistory(java.util.Arrays.asList(new Check(1L, false), new Check(2L, true)));

        Secret imported = importFrom(export(original)).get(0);

        assertTrue(imported.isGrowInterval());
        assertEquals(4, imported.getMultiplier());
        assertEquals(Long.valueOf(1_750_000_000_000L), imported.getDueAt());
        assertEquals(2, imported.getHistory().size());
        assertEquals(1L, imported.getHistory().get(0).getCheckedAt());
        assertFalse(imported.getHistory().get(0).isPassed());
        assertTrue(imported.getHistory().get(1).isPassed());
    }

    @Test
    public void import_givesAFileFromBefore13TheDefaults() throws Exception {
        org.json.JSONObject root = new org.json.JSONObject(
                new String(export(secret()), StandardCharsets.UTF_8));
        org.json.JSONObject old = root.getJSONArray("secrets").getJSONObject(0);
        for (String key : new String[]{"growInterval", "multiplier", "dueAt", "history"}) {
            old.remove(key);
        }

        Secret imported = importFrom(root.toString()).get(0);

        assertFalse(imported.isGrowInterval());
        assertEquals(1, imported.getMultiplier());
        assertNull(imported.getDueAt());
        assertTrue(imported.getHistory().isEmpty());
    }

    @Test
    public void export_shortensTextTooLongToImport() throws Exception {
        Secret wordy = secret();
        wordy.setName(String.join("", Collections.nCopies(300, "n")));
        wordy.setHint(String.join("", Collections.nCopies(1500, "h")));

        Secret imported = importFrom(export(wordy)).get(0);

        assertEquals(200, imported.getName().length());
        assertEquals(1000, imported.getHint().length());
    }

    @Test
    public void import_rejectsAnImpossibleMultiplier() throws Exception {
        for (int multiplier : new int[]{0, 3, 16, -8}) {
            Secret bad = secret();
            bad.setMultiplier(multiplier);
            byte[] json = export(bad);

            assertThrows(JSONException.class, () -> importFrom(json));
        }
    }

    @Test
    public void import_rejectsTooMuchHistoryOrANegativeTime() throws Exception {
        Secret crowded = secret();
        crowded.setHistory(Collections.nCopies(BackupManager.MAX_HISTORY + 1, new Check(1L, true)));
        Secret negative = secret();
        negative.setHistory(Collections.singletonList(new Check(-1L, true)));

        byte[] crowdedJson = export(crowded);
        byte[] negativeJson = export(negative);

        assertThrows(JSONException.class, () -> importFrom(crowdedJson));
        assertThrows(JSONException.class, () -> importFrom(negativeJson));
    }

    @Test
    public void roundTrip_keepsNullHintAndLastVerified() throws Exception {
        Secret original = secret();
        original.setHint(null);
        original.setLastVerifiedAt(null);

        Secret imported = importFrom(export(original)).get(0);

        assertNull(imported.getHint());
        assertNull(imported.getLastVerifiedAt());
    }

    @Test
    public void importedPassphraseStillVerifies() throws Exception {
        Secret imported = importFrom(export(secret())).get(0);

        assertTrue(HashUtil.verify("passphrase".toCharArray(), imported.getSalt(),
                imported.getIterations(), imported.getHash()));
    }

    @Test
    public void withoutDuplicates_dropsSecretsAlreadyPresentAndRepeatsInTheFile() throws Exception {
        Secret existing = secret();
        Secret sameAsExisting = importFrom(export(existing)).get(0);
        Secret other = secret();
        Secret otherCopy = importFrom(export(other)).get(0);

        List<Secret> fresh = BackupManager.withoutDuplicates(
                Collections.singletonList(existing),
                java.util.Arrays.asList(sameAsExisting, other, otherCopy));

        assertEquals(1, fresh.size());
        assertEquals(other.getHash(), fresh.get(0).getHash());
    }

    @Test
    public void import_rejectsAnUnsupportedSchemaVersion() {
        assertThrows(JSONException.class, () -> importFrom("{\"schemaVersion\":99,\"secrets\":[]}"));
    }

    @Test
    public void import_rejectsAnIterationCountThatIsTooLowOrTooHigh() throws Exception {
        Secret low = secret();
        low.setIterations(1);
        Secret high = secret();
        high.setIterations(Integer.MAX_VALUE);

        byte[] lowJson = export(low);
        byte[] highJson = export(high);

        assertThrows(JSONException.class, () -> importFrom(lowJson));
        assertThrows(JSONException.class, () -> importFrom(highJson));
    }

    @Test
    public void import_rejectsAnOutOfRangeInterval() throws Exception {
        Secret zero = secret();
        zero.setIntervalValue(0);
        Secret huge = secret();
        huge.setIntervalValue(Integer.MAX_VALUE);

        byte[] zeroJson = export(zero);
        byte[] hugeJson = export(huge);

        assertThrows(JSONException.class, () -> importFrom(zeroJson));
        assertThrows(JSONException.class, () -> importFrom(hugeJson));
    }

    @Test
    public void import_rejectsAnInvalidReminderTime() throws Exception {
        Secret badHour = secret();
        badHour.setReminderHour(24);
        Secret badMinute = secret();
        badMinute.setReminderMinute(60);

        byte[] hourJson = export(badHour);
        byte[] minuteJson = export(badMinute);

        assertThrows(JSONException.class, () -> importFrom(hourJson));
        assertThrows(JSONException.class, () -> importFrom(minuteJson));
    }

    @Test
    public void import_rejectsAHashOfTheWrongLength() throws Exception {
        Secret shortHash = secret();
        shortHash.setHash("AAAA");

        byte[] json = export(shortHash);

        assertThrows(JSONException.class, () -> importFrom(json));
    }

    @Test
    public void import_rejectsABlankName() throws Exception {
        Secret blank = secret();
        blank.setName("   ");

        byte[] json = export(blank);

        assertThrows(JSONException.class, () -> importFrom(json));
    }
}
