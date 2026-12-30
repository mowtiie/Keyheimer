package com.mowtiie.keyheimer.util;

/**
 * Whether this process has to be unlocked again. Times are from a clock that only moves forward,
 * so changing the phone's date can't skip the lock.
 */
final class SessionLock {

    private static final long NOT_AWAY = -1L;
    static final long PROMPT_GRACE_MILLIS = 60_000L;

    // A new process has not been unlocked by anyone.
    private boolean unlocked;
    private long leftAt = NOT_AWAY;
    private boolean prompting;

    boolean isLockRequired(boolean configured, long timeoutMillis, long now) {
        if (!configured) {
            unlock();
            return false;
        }
        if (unlocked && leftAt != NOT_AWAY) {
            long allowed = prompting ? Math.max(timeoutMillis, PROMPT_GRACE_MILLIS) : timeoutMillis;
            if (timeoutMillis >= 0 && now - leftAt >= allowed) {
                unlocked = false;
            }
            leftAt = NOT_AWAY;
        }
        return !unlocked;
    }

    void unlock() {
        unlocked = true;
        leftAt = NOT_AWAY;
    }

    void lock() {
        unlocked = false;
        leftAt = NOT_AWAY;
    }

    /** Android 10 shows the PIN prompt on its own screen, and going there is not leaving the app. */
    void setPrompting(boolean prompting) {
        this.prompting = prompting;
    }

    void leave(long now) {
        leftAt = now;
    }
}
