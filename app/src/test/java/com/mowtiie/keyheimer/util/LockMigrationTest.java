package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LockMigrationTest {

    @Test
    public void withoutAnOldLockNothingChanges() {
        assertEquals(LockMigration.Outcome.NOTHING_TO_DO, LockMigration.outcomeFor(false, false, true));
    }

    @Test
    public void anOldLockCarriesOverToTheScreenLock() {
        assertEquals(LockMigration.Outcome.LOCK_ON, LockMigration.outcomeFor(true, false, true));
        assertEquals(LockMigration.Outcome.LOCK_ON, LockMigration.outcomeFor(false, true, true));
    }

    @Test
    public void withoutAScreenLockTheLockTurnsOff() {
        assertEquals(LockMigration.Outcome.LOCK_OFF, LockMigration.outcomeFor(true, true, false));
    }
}
