package com.lhy.wcwt.compat;

import appeng.api.inventories.InternalInventory;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** 调用样板磁盘的可选上传接口。 */
public final class PatternDiskUploadCompat {
    private static final String MOD_ID = "ae2_pattern_disk";
    private static final String API = "io.github.lounode.ae2pattern.api.PatternDiskApi";

    private PatternDiskUploadCompat() {
    }

    public static boolean supports(@Nullable InternalInventory inventory) {
        return inventory != null && Boolean.TRUE.equals(WcwtReflect.invokeStatic(MOD_ID, API,
                "supportsTerminalUpload", new Class<?>[]{InternalInventory.class}, inventory).orElse(false));
    }

    public static boolean isDiskRow(InternalInventory inventory, int slot) {
        return Boolean.TRUE.equals(WcwtReflect.invokeStatic(MOD_ID, API, "isTerminalDiskRow",
                new Class<?>[]{InternalInventory.class, int.class}, inventory, slot).orElse(false));
    }

    public static ItemStack insert(InternalInventory inventory, ItemStack stack) {
        int remaining = stack.getCount();
        while (remaining > 0 && WcwtReflect.invokeStatic(MOD_ID, API, "uploadToTerminalDisks",
                new Class<?>[]{InternalInventory.class, ItemStack.class, boolean.class},
                inventory, stack.copyWithCount(1), false).filter(ItemStack.class::isInstance)
                .map(ItemStack.class::cast).filter(ItemStack::isEmpty).isPresent()) {
            remaining--;
        }
        return stack.copyWithCount(remaining);
    }
}
