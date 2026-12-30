package com.mowtiie.keyheimer.data;

public final class SecretContract {

    private SecretContract() {
    }

    public static final String TABLE_NAME = "secrets";

    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_SALT = "salt";
    public static final String COLUMN_HASH = "hash";
    public static final String COLUMN_ITERATIONS = "iterations";
    public static final String COLUMN_HINT = "hint";
    public static final String COLUMN_INTERVAL_VALUE = "interval_value";
    public static final String COLUMN_INTERVAL_UNIT = "interval_unit";
    public static final String COLUMN_NEXT_TRIGGER_AT = "next_trigger_at";
    public static final String COLUMN_LAST_VERIFIED_AT = "last_verified_at";
    public static final String COLUMN_SUCCESS_COUNT = "success_count";
    public static final String COLUMN_FAIL_COUNT = "fail_count";
    public static final String COLUMN_IS_ACTIVE = "is_active";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_UPDATED_AT = "updated_at";
    public static final String COLUMN_REMINDER_HOUR = "reminder_hour";
    public static final String COLUMN_REMINDER_MINUTE = "reminder_minute";

    // These two are in schema version 2 but unused: growing intervals was dropped before 1.3 shipped.
    public static final String COLUMN_GROW_INTERVAL = "grow_interval";
    public static final String COLUMN_MULTIPLIER = "multiplier";
    public static final String COLUMN_DUE_AT = "due_at";

    public static final String CHECKS_TABLE_NAME = "checks";
    public static final String CHECKS_COLUMN_ID = "id";
    public static final String CHECKS_COLUMN_SECRET_ID = "secret_id";
    public static final String CHECKS_COLUMN_CHECKED_AT = "checked_at";
    public static final String CHECKS_COLUMN_PASSED = "passed";

    // Also run by the upgrade from version 1: a later schema change needs new statements, not edits to these.
    public static final String CREATE_CHECKS_TABLE_SQL =
            "CREATE TABLE " + CHECKS_TABLE_NAME + " (" +
                    CHECKS_COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    CHECKS_COLUMN_SECRET_ID + " TEXT NOT NULL REFERENCES " +
                    TABLE_NAME + " (" + COLUMN_ID + ") ON DELETE CASCADE, " +
                    CHECKS_COLUMN_CHECKED_AT + " INTEGER NOT NULL, " +
                    CHECKS_COLUMN_PASSED + " INTEGER NOT NULL" +
                    ");";
    public static final String CREATE_CHECKS_INDEX_SQL =
            "CREATE INDEX checks_secret_id ON " + CHECKS_TABLE_NAME +
                    " (" + CHECKS_COLUMN_SECRET_ID + ");";

    public static final String CREATE_TABLE_SQL =
            "CREATE TABLE " + TABLE_NAME + " (" +
                    COLUMN_ID + " TEXT PRIMARY KEY, " +
                    COLUMN_NAME + " TEXT NOT NULL, " +
                    COLUMN_SALT + " BLOB NOT NULL, " +
                    COLUMN_HASH + " TEXT NOT NULL, " +
                    COLUMN_ITERATIONS + " INTEGER NOT NULL, " +
                    COLUMN_HINT + " TEXT, " +
                    COLUMN_INTERVAL_VALUE + " INTEGER NOT NULL, " +
                    COLUMN_INTERVAL_UNIT + " TEXT NOT NULL, " +
                    COLUMN_NEXT_TRIGGER_AT + " INTEGER NOT NULL, " +
                    COLUMN_LAST_VERIFIED_AT + " INTEGER, " +
                    COLUMN_SUCCESS_COUNT + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_FAIL_COUNT + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_IS_ACTIVE + " INTEGER NOT NULL DEFAULT 1, " +
                    COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
                    COLUMN_UPDATED_AT + " INTEGER NOT NULL, " +
                    COLUMN_REMINDER_HOUR + " INTEGER NOT NULL DEFAULT 9, " +
                    COLUMN_REMINDER_MINUTE + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_GROW_INTERVAL + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_MULTIPLIER + " INTEGER NOT NULL DEFAULT 1, " +
                    COLUMN_DUE_AT + " INTEGER" +
                    ");";
}