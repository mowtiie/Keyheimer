package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AppLockManagerTest {

    @Test
    public void timeoutsMatchTheStoredValues() {
        assertEquals(0L, AppLockManager.timeoutMillis("immediately"));
        assertEquals(30_000L, AppLockManager.timeoutMillis("30s"));
        assertEquals(60_000L, AppLockManager.timeoutMillis("1m"));
        assertEquals(300_000L, AppLockManager.timeoutMillis("5m"));
        assertEquals(900_000L, AppLockManager.timeoutMillis("15m"));
        assertEquals(-1L, AppLockManager.timeoutMillis("never"));
        assertEquals(0L, AppLockManager.timeoutMillis("unknown"));
    }
}
