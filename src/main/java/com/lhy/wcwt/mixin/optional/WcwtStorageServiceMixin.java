package com.lhy.wcwt.mixin.optional;

import appeng.api.stacks.KeyCounter;
import appeng.me.service.StorageService;
import com.lhy.wcwt.helpers.SharedNetworkScan;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = StorageService.class, remap = false)
public abstract class WcwtStorageServiceMixin implements SharedNetworkScan {
    @Shadow @Final private KeyCounter cachedAvailableStacks;
    @Shadow private boolean cachedStacksNeedUpdate;

    @Nullable
    @Override
    public KeyCounter wcwt$currentStacks() {
        return cachedStacksNeedUpdate ? null : cachedAvailableStacks;
    }
}
