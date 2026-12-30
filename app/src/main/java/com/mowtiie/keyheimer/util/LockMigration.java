package com.mowtiie.keyheimer.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** Moves a lock set up before 1.3, with its own password, over to the phone's screen lock. */
public final class LockMigration {

    enum Outcome { NOTHING_TO_DO, LOCK_ON, LOCK_OFF }

    private LockMigration() {
    }

    static Outcome outcomeFor(boolean hadPassword, boolean hadBiometric, boolean deviceSecure) {
        if (!hadPassword && !hadBiometric) {
            return Outcome.NOTHING_TO_DO;
        }
        return deviceSecure ? Outcome.LOCK_ON : Outcome.LOCK_OFF;
    }

    public static void run(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Outcome outcome = outcomeFor(
                prefs.contains(PreferenceKeys.LEGACY_PASSWORD_HASH),
                prefs.getBoolean(PreferenceKeys.LEGACY_BIOMETRIC_ENABLED, false),
                AppLockManager.isDeviceSecure(context));

        SharedPreferences.Editor editor = prefs.edit();
        for (String key : PreferenceKeys.LEGACY_LOCK_KEYS) {
            editor.remove(key);
        }
        if (outcome == Outcome.LOCK_ON) {
            editor.putBoolean(PreferenceKeys.KEY_APP_LOCK_ENABLED, true);
        } else if (outcome == Outcome.LOCK_OFF) {
            editor.putBoolean(PreferenceKeys.KEY_LOCK_REMOVED_NOTICE, true);
        }
        editor.apply();
    }
}
