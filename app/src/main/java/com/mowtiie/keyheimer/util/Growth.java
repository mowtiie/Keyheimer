package com.mowtiie.keyheimer.util;

import com.mowtiie.keyheimer.data.Secret;

/** The rules for intervals that grow: double after a passed check that was due, start over on a miss. */
public final class Growth {

    public static final int MAX_MULTIPLIER = 8;

    private Growth() {
    }

    public static int effectiveInterval(int intervalValue, Secret.IntervalUnit unit, int multiplier) {
        long grown = (long) intervalValue * multiplier;
        return IntervalConverter.clampInterval((int) Math.min(grown, Integer.MAX_VALUE), unit);
    }

    /**
     * Only a check that a reminder asked for counts, and only if it was answered first time.
     * Checking early, or after a miss, leaves the interval as it is.
     */
    public static int multiplierAfterPass(boolean grows, int multiplier, boolean due, boolean missedSinceDue) {
        if (!grows) {
            return 1;
        }
        return due && !missedSinceDue ? Math.min(multiplier * 2, MAX_MULTIPLIER) : multiplier;
    }
}
