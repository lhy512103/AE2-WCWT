package com.lhy.wcwt.compat;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoEcoStorageSortTest {
    @Test
    void comparesCountsInDisplayedUnitsWithoutOverflowOrRounding() {
        assertEquals(0, NeoEcoStorageSort.compareFiniteAmounts(1, 1, 1000, 1000));
        assertEquals(1, NeoEcoStorageSort.compareFiniteAmounts(1, 1, 999, 1000));
        assertEquals(1, NeoEcoStorageSort.compareFiniteAmounts(Long.MAX_VALUE, 1, Long.MAX_VALUE - 1, 1));
        assertEquals(-1, NeoEcoStorageSort.compareFiniteAmounts(Long.MAX_VALUE, 1000, Long.MAX_VALUE, 1));

        var random = new Random(611);
        for (int i = 0; i < 10_000; i++) {
            long left = random.nextLong();
            long right = random.nextLong();
            int leftUnit = random.nextInt(1, Integer.MAX_VALUE);
            int rightUnit = random.nextInt(1, Integer.MAX_VALUE);
            int expected = BigInteger.valueOf(left).multiply(BigInteger.valueOf(rightUnit))
                    .compareTo(BigInteger.valueOf(right).multiply(BigInteger.valueOf(leftUnit)));
            assertEquals(expected, NeoEcoStorageSort.compareFiniteAmounts(left, leftUnit, right, rightUnit));
        }
    }
}
