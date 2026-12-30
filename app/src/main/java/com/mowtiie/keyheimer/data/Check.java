package com.mowtiie.keyheimer.data;

/** One answer in the check sheet: when, and whether the passphrase matched. */
public final class Check {

    private final long checkedAt;
    private final boolean passed;

    public Check(long checkedAt, boolean passed) {
        this.checkedAt = checkedAt;
        this.passed = passed;
    }

    public long getCheckedAt() {
        return checkedAt;
    }

    public boolean isPassed() {
        return passed;
    }
}
