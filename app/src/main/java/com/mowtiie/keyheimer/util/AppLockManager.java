package com.mowtiie.keyheimer.util;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.preference.PreferenceManager;

/** The app lock, which is opened with the phone's own screen lock. The app stores no password. */
public final class AppLockManager {

    private static final AppLockManager INSTANCE = new AppLockManager();

    private final SessionLock session = new SessionLock();

    private AppLockManager() {
    }

    public static AppLockManager getInstance() {
        return INSTANCE;
    }

    public boolean isLockRequired(Context context) {
        String timeout = prefs(context)
                .getString(PreferenceKeys.KEY_LOCK_TIMEOUT, PreferenceKeys.LOCK_TIMEOUT_1M);
        return session.isLockRequired(
                isLockConfigured(context), timeoutMillis(timeout), SystemClock.elapsedRealtime());
    }

    /** Off while the phone has no screen lock, as there would be nothing to unlock with. */
    public boolean isLockConfigured(Context context) {
        return prefs(context).getBoolean(PreferenceKeys.KEY_APP_LOCK_ENABLED, false)
                && isDeviceSecure(context);
    }

    public static boolean isDeviceSecure(Context context) {
        return context.getSystemService(KeyguardManager.class).isDeviceSecure();
    }

    public void markUnlocked() {
        session.unlock();
    }

    /** Called when the whole app goes to background, which starts the timeout. */
    public void markLocked() {
        session.leave(SystemClock.elapsedRealtime());
    }

    /** Set while the app itself has the unlock prompt open. */
    public void setPrompting(boolean prompting) {
        session.setPrompting(prompting);
    }

    /** Locks at once, whatever the timeout. Used by the Lock button. */
    public void forceLock() {
        session.lock();
    }

    /** A negative result means never. */
    static long timeoutMillis(String value) {
        switch (value) {
            case PreferenceKeys.LOCK_TIMEOUT_NEVER:
                return -1L;
            case PreferenceKeys.LOCK_TIMEOUT_30S:
                return 30_000L;
            case PreferenceKeys.LOCK_TIMEOUT_1M:
                return 60_000L;
            case PreferenceKeys.LOCK_TIMEOUT_5M:
                return 5 * 60_000L;
            case PreferenceKeys.LOCK_TIMEOUT_15M:
                return 15 * 60_000L;
        }
        // LOCK_TIMEOUT_IMMEDIATELY, and the fallback for any unrecognized value.
        return 0L;
    }

    private static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }
}
