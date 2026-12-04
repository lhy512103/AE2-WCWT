package com.lhy.wcwt.compat;

import appeng.api.config.SortDir;
import appeng.menu.me.common.GridInventoryEntry;
import cn.dancingsnow.neoecoae.grid.crafting.display.terminal.ExactAmountClientCache;

import java.util.Comparator;

public final class NeoEcoStorageSort {
    private static final boolean AVAILABLE = detectExactAmounts();

    private NeoEcoStorageSort() {
    }

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    private static boolean detectExactAmounts() {
        if (!NeoEcoApiCompat.isAvailable()) {
            return false;
        }
        try {
            ExactAmountClientCache.revision();
            return true;
        } catch (LinkageError unavailable) {
            // Older ECO releases used a different cache class.
            return false;
        }
    }

    public static Comparator<GridInventoryEntry> comparingAmounts(int menuId, SortDir direction,
            Comparator<? super GridInventoryEntry> original) {
        return (left, right) -> {
            if (ExactAmountClientCache.get(menuId, left.getWhat()) != null
                    || ExactAmountClientCache.get(menuId, right.getWhat()) != null) {
                return original.compare(left, right);
            }
            int order = compareFiniteAmounts(left.getStoredAmount(), left.getWhat().getAmountPerUnit(),
                    right.getStoredAmount(), right.getWhat().getAmountPerUnit());
            return direction == SortDir.ASCENDING ? order : -order;
        };
    }

    static int compareFiniteAmounts(long left, int leftUnit, long right, int rightUnit) {
        if (leftUnit == rightUnit && leftUnit > 0) {
            return Long.compare(left, right);
        }
        // Compare the full signed products so large counts and fractional fluid units keep ECO's order.
        int highOrder = Long.compare(Math.multiplyHigh(left, rightUnit), Math.multiplyHigh(right, leftUnit));
        if (highOrder != 0) {
            return highOrder;
        }
        return Long.compareUnsigned(left * rightUnit, right * leftUnit);
    }
}
