package com.lhy.wcwt.compat;

import com.lhy.wcwt.WcwtMod;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reports failures of integrations that WCWT can do without. Another mod changing its API must not crash the game,
 * but a feature that silently stops working cannot be fixed either.
 */
public final class CompatErrors {
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private CompatErrors() {
    }

    /**
     * Logs the first failure of its kind with the cause. Callers may run every frame.
     *
     * @param action what did not work, for example "read the JEI bookmarks"
     */
    public static void report(String action, Throwable cause) {
        if (cause instanceof VirtualMachineError fatal && !(cause instanceof StackOverflowError)) {
            throw fatal;
        }
        if (REPORTED.add(action + '|' + cause.getClass().getName())) {
            WcwtMod.LOGGER.warn("WCWT failed to {}. Another mod may have changed; this is only logged once.", action,
                    cause);
        } else {
            WcwtMod.LOGGER.debug("WCWT failed to {}", action, cause);
        }
    }
}
