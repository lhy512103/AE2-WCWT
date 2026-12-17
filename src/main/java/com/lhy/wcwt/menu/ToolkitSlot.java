package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import appeng.menu.slot.AppEngSlot;
import com.lhy.wcwt.helpers.ToolkitItemRules;
import net.minecraft.world.item.ItemStack;

/** Inventory Profiles Next is told to leave these slots alone by their class name. */
public final class ToolkitSlot extends AppEngSlot {
    private final int toolkitIndex;

    ToolkitSlot(InternalInventory inventory, int toolkitIndex) {
        super(inventory, toolkitIndex);
        this.toolkitIndex = toolkitIndex;
    }

    public int toolkitLogicalIndex() {
        return toolkitIndex;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return ToolkitItemRules.mayPlace(toolkitIndex, stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }
}
