package com.mowtiie.keyheimer.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SecretDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "keyheimer.db";
    private static final int DATABASE_VERSION = 2;

    private static volatile SecretDbHelper instance;

    private SecretDbHelper(Context context) {
        this(context, DATABASE_NAME);
    }

    /** For upgrade tests, which need their own file. The app uses {@link #getInstance}. */
    SecretDbHelper(Context context, String databaseName) {
        super(context.getApplicationContext(), databaseName, null, DATABASE_VERSION);
    }

    public static SecretDbHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (SecretDbHelper.class) {
                if (instance == null) {
                    instance = new SecretDbHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SecretContract.CREATE_TABLE_SQL);
        db.execSQL(SecretContract.CREATE_CHECKS_TABLE_SQL);
        db.execSQL(SecretContract.CREATE_CHECKS_INDEX_SQL);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        for (int version = oldVersion; version < newVersion; version++) {
            migrate(db, version);
        }
    }

    // When DATABASE_VERSION is bumped, add `case <old version>:` running the ALTER TABLE
    // statements that take the schema to the next version, and update SecretContract.CREATE_TABLE_SQL.
    private void migrate(SQLiteDatabase db, int fromVersion) {
        switch (fromVersion) {
            case 1:
                db.execSQL("ALTER TABLE secrets ADD COLUMN grow_interval INTEGER NOT NULL DEFAULT 0");
                db.execSQL("ALTER TABLE secrets ADD COLUMN multiplier INTEGER NOT NULL DEFAULT 1");
                db.execSQL("ALTER TABLE secrets ADD COLUMN due_at INTEGER");
                db.execSQL(SecretContract.CREATE_CHECKS_TABLE_SQL);
                db.execSQL(SecretContract.CREATE_CHECKS_INDEX_SQL);
                break;
            default:
                throw new IllegalStateException("No migration from database version " + fromVersion);
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }
}