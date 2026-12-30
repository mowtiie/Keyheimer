package com.mowtiie.keyheimer.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class SecretDbUpgradeTest {

    private static final String UPGRADED = "upgrade-test.db";
    private static final String FRESH = "fresh-test.db";

    // Schema version 1 as 1.0 to 1.2 shipped it. Deliberately not built from SecretContract.
    private static final String V1_SQL = "CREATE TABLE secrets (id TEXT PRIMARY KEY, name TEXT NOT NULL, "
            + "salt BLOB NOT NULL, hash TEXT NOT NULL, iterations INTEGER NOT NULL, hint TEXT, "
            + "interval_value INTEGER NOT NULL, interval_unit TEXT NOT NULL, "
            + "next_trigger_at INTEGER NOT NULL, last_verified_at INTEGER, "
            + "success_count INTEGER NOT NULL DEFAULT 0, fail_count INTEGER NOT NULL DEFAULT 0, "
            + "is_active INTEGER NOT NULL DEFAULT 1, created_at INTEGER NOT NULL, "
            + "updated_at INTEGER NOT NULL, reminder_hour INTEGER NOT NULL DEFAULT 9, "
            + "reminder_minute INTEGER NOT NULL DEFAULT 0);";

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Before
    @After
    public void deleteTestDatabases() {
        context.deleteDatabase(UPGRADED);
        context.deleteDatabase(FRESH);
    }

    private void createVersion1WithOneSecret() {
        context.getDatabasePath(UPGRADED).getParentFile().mkdirs();
        try (SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(UPGRADED), null)) {
            db.execSQL(V1_SQL);
            db.execSQL("INSERT INTO secrets VALUES ('a', 'Vault', x'01020304', 'hash', 600000, 'hint', "
                    + "3, 'WEEK', 1800000000000, 1700000000000, 4, 1, 1, 1600000000000, 1650000000000, 7, 30)");
            db.setVersion(1);
        }
    }

    @Test
    public void upgradeKeepsSecretsAndFillsTheNewColumns() {
        createVersion1WithOneSecret();

        try (SecretDbHelper helper = new SecretDbHelper(context, UPGRADED)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            assertEquals(2, db.getVersion());
            try (Cursor row = db.rawQuery("SELECT * FROM secrets", null)) {
                assertEquals(1, row.getCount());
                assertTrue(row.moveToFirst());
                assertEquals("Vault", row.getString(row.getColumnIndexOrThrow("name")));
                assertEquals("hash", row.getString(row.getColumnIndexOrThrow("hash")));
                assertEquals(3, row.getInt(row.getColumnIndexOrThrow("interval_value")));
                assertEquals(1800000000000L, row.getLong(row.getColumnIndexOrThrow("next_trigger_at")));
                assertEquals(4, row.getInt(row.getColumnIndexOrThrow("success_count")));
                assertEquals(30, row.getInt(row.getColumnIndexOrThrow("reminder_minute")));
                assertEquals(0, row.getInt(row.getColumnIndexOrThrow("grow_interval")));
                assertEquals(1, row.getInt(row.getColumnIndexOrThrow("multiplier")));
                assertTrue(row.isNull(row.getColumnIndexOrThrow("due_at")));
            }
        }
    }

    @Test
    public void upgradedAndFreshDatabasesHaveTheSameSchema() {
        createVersion1WithOneSecret();

        try (SecretDbHelper upgraded = new SecretDbHelper(context, UPGRADED);
             SecretDbHelper fresh = new SecretDbHelper(context, FRESH)) {
            for (String pragma : new String[]{"table_info(secrets)", "table_info(checks)",
                    "foreign_key_list(checks)", "index_list(checks)"}) {
                assertEquals(pragma, rows(fresh.getWritableDatabase(), pragma),
                        rows(upgraded.getWritableDatabase(), pragma));
            }
        }
    }

    @Test
    public void deletingASecretDeletesItsChecks() {
        createVersion1WithOneSecret();

        try (SecretDbHelper helper = new SecretDbHelper(context, UPGRADED)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("INSERT INTO checks (secret_id, checked_at, passed) VALUES ('a', 1, 1)");
            db.execSQL("DELETE FROM secrets WHERE id = 'a'");

            assertTrue(rows(db, "table_info(checks)").size() > 0);
            try (Cursor count = db.rawQuery("SELECT COUNT(*) FROM checks", null)) {
                assertTrue(count.moveToFirst());
                assertEquals(0, count.getInt(0));
            }
        }
    }

    private static List<String> rows(SQLiteDatabase db, String pragma) {
        List<String> rows = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("PRAGMA " + pragma, null)) {
            while (cursor.moveToNext()) {
                StringBuilder row = new StringBuilder();
                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    row.append(cursor.getString(i)).append('|');
                }
                rows.add(row.toString());
            }
        }
        return rows;
    }
}
