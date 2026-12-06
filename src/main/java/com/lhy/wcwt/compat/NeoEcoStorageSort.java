package com.lhy.wcwt.compat;

import appeng.api.config.SortDir;
import appeng.api.stacks.AEKey;
import appeng.menu.me.common.GridInventoryEntry;
import cn.dancingsnow.neoecoae.grid.crafting.display.terminal.ExactAmountClientCache;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.Comparator;

public final class NeoEcoStorageSort {
    private static final MethodHandle GET_EXACT_AMOUNT = findExactAmountAccessor();

    private NeoEcoStorageSort() {
    }

    public static boolean isAvailable() {
        return GET_EXACT_AMOUNT != null;
    }

    private static MethodHandle findExactAmountAccessor() {
        if (!NeoEcoApiCompat.isAvailable()) {
            return null;
        }
        try {
            // Neo ECO moved the return type to Computatio. Only the presence of a result matters here.
            var accessor = ExactAmountClientCache.class.getMethod("get", int.class, AEKey.class);
            if (!Modifier.isStatic(accessor.getModifiers()) || accessor.getReturnType().isPrimitive()) {
                return null;
            }
            return MethodHandles.lookup().unreflect(accessor)
                    .asType(MethodType.methodType(Object.class, int.class, AEKey.class));
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    public static Comparator<GridInventoryEntry> comparingAmounts(int menuId, SortDir direction,
            Comparator<? super GridInventoryEntry> original) {
        if (GET_EXACT_AMOUNT == null) {
            return original::compare;
        }
        return (left, right) -> {
            boolean useOriginal;
            try {
                useOriginal = (Object) GET_EXACT_AMOUNT.invokeExact(menuId, left.getWhat()) != null
                        || (Object) GET_EXACT_AMOUNT.invokeExact(menuId, right.getWhat()) != null;
            } catch (LinkageError unavailable) {
                useOriginal = true;
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Neo ECO exact amount cache lookup failed", failure);
            }
            if (useOriginal) {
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
