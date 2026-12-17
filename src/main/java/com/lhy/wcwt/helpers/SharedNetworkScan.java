package com.lhy.wcwt.helpers;

import appeng.api.stacks.KeyCounter;
import org.jetbrains.annotations.Nullable;

/** Implemented by AE2's storage service through {@code WcwtStorageServiceMixin}. */
public interface SharedNetworkScan {
    /**
     * The inventory AE2 already collected for its own watchers, or null if asking for it would cost another scan. It is
     * at most one tick old. Must not be modified.
     */
    @Nullable
    KeyCounter wcwt$currentStacks();
}
