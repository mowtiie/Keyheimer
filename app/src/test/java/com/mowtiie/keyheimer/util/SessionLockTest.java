package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SessionLockTest {

    private final SessionLock lock = new SessionLock();

    @Test
    public void aNewProcessIsLocked() {
        assertTrue(lock.isLockRequired(true, 60_000L, 5L));
    }

    @Test
    public void noConfiguredLockNeverAsks() {
        assertFalse(lock.isLockRequired(false, 0L, 5L));
    }

    @Test
    public void turningTheLockOnDoesNotLockTheRunningApp() {
        lock.isLockRequired(false, 0L, 5L);
        assertFalse(lock.isLockRequired(true, 0L, 6L));
    }

    @Test
    public void staysOpenWhenBackWithinTheTimeout() {
        lock.unlock();
        lock.leave(1_000L);
        assertFalse(lock.isLockRequired(true, 60_000L, 60_999L));
        assertFalse(lock.isLockRequired(true, 60_000L, 500_000L));
    }

    @Test
    public void locksOnceTheTimeoutHasPassed() {
        lock.unlock();
        lock.leave(1_000L);
        assertTrue(lock.isLockRequired(true, 60_000L, 61_000L));
        assertTrue(lock.isLockRequired(true, 60_000L, 61_001L));
    }

    @Test
    public void neverMeansNoTimeout() {
        lock.unlock();
        lock.leave(0L);
        assertFalse(lock.isLockRequired(true, -1L, Long.MAX_VALUE));
    }

    @Test
    public void theAppsOwnPromptGetsAGracePeriod() {
        lock.unlock();
        lock.setPrompting(true);
        lock.leave(0L);
        assertFalse(lock.isLockRequired(true, 0L, 5_000L));
        lock.leave(10_000L);
        assertTrue(lock.isLockRequired(true, 0L, 10_000L + SessionLock.PROMPT_GRACE_MILLIS));
    }

    @Test
    public void lockingAtOnceIgnoresTheTimeout() {
        lock.unlock();
        lock.lock();
        assertTrue(lock.isLockRequired(true, -1L, 0L));
    }
}
