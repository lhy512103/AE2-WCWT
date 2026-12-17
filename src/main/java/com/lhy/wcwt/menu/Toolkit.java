package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import com.lhy.wcwt.helpers.ToolkitItemRules;
import com.lhy.wcwt.helpers.WcwtToolkitSync;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** The toolkit of the player. Each slot can be reserved for the item that it remembers. */
final class Toolkit {
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final InternalInventory items;
    private final InternalInventory memory;
    private final List<ToolkitSlot> slots = new ArrayList<>();

    Toolkit(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host) {
        this.menu = menu;
        items = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_TOOLKIT);
        memory = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_TOOLKIT_MEMORY);
        int size = items.size();
        if (menu.getPlayer() instanceof ServerPlayer player) {
            // The client sizes its toolkit from this sync, which must arrive before the open-screen packet.
            WcwtToolkitSync.ensureLayoutSynced(player);
        }
        for (int i = 0; i < size; i++) {
            var slot = new ToolkitSlot(items, i);
            slots.add(slot);
            menu.addWorkspaceSlot(slot, WcwtSlotSemantics.WCWT_TOOLKIT);
        }
    }

    ItemStack remembered(int slot) {
        return slot >= 0 && slot < memory.size() ? memory.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    void remember(int slot, boolean remember) {
        if (slot < 0 || slot >= memory.size() || slot >= items.size()) {
            return;
        }
        if (!remember) {
            memory.setItemDirect(slot, ItemStack.EMPTY);
        } else if (!items.getStackInSlot(slot).isEmpty()) {
            memory.setItemDirect(slot, items.getStackInSlot(slot).copyWithCount(1));
        }
    }

    /** Moves between the toolkit and the inventory. Returns what was in the slot, or nothing if it was not moved. */
    ItemStack quickMove(Slot source, boolean fromPlayer) {
        if (source instanceof ToolkitSlot) {
            return menu.moveToPlayerInventory(source);
        }
        var item = source.getItem().getItem();
        if (!fromPlayer || !ToolkitItemRules.isEligibleForToolkitQuickFill(source.getItem())) {
            return ItemStack.EMPTY;
        }
        // Slots that are reserved for the item come first, and those for other items are left alone.
        var moved = moveIntoFirst(source, slot -> remembered(slot).is(item));
        return moved.isEmpty() ? moveIntoFirst(source, slot -> remembered(slot).isEmpty()) : moved;
    }

    private ItemStack moveIntoFirst(Slot source, IntPredicate condition) {
        for (var slot : slots) {
            if (!slot.hasItem() && condition.test(slot.toolkitLogicalIndex()) && slot.mayPlace(source.getItem())) {
                var moved = menu.moveToSlots(source, slot.index, slot.index + 1);
                if (!moved.isEmpty()) {
                    return moved;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
