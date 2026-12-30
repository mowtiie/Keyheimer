package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertEquals;

import com.mowtiie.keyheimer.data.Secret;

import org.junit.Test;

public class GrowthTest {

    @Test
    public void theIntervalIsMultiplied() {
        assertEquals(12, Growth.effectiveInterval(3, Secret.IntervalUnit.WEEK, 4));
    }

    @Test
    public void growthStopsAtTheLongestAllowedInterval() {
        assertEquals(120, Growth.effectiveInterval(100, Secret.IntervalUnit.MONTH, 8));
        assertEquals(3650, Growth.effectiveInterval(Integer.MAX_VALUE, Secret.IntervalUnit.DAY, 8));
    }

    @Test
    public void passingADueCheckDoublesUpToEight() {
        assertEquals(2, Growth.multiplierAfterPass(true, 1, true, false));
        assertEquals(8, Growth.multiplierAfterPass(true, 4, true, false));
        assertEquals(8, Growth.multiplierAfterPass(true, 8, true, false));
    }

    @Test
    public void passingEarlyOrAfterAMissDoesNotDouble() {
        assertEquals(2, Growth.multiplierAfterPass(true, 2, false, false));
        assertEquals(1, Growth.multiplierAfterPass(true, 1, true, true));
    }

    @Test
    public void withoutGrowthTheMultiplierIsOne() {
        assertEquals(1, Growth.multiplierAfterPass(false, 4, true, false));
    }
}
