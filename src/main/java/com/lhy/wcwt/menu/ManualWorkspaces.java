package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import appeng.util.inv.PlayerInternalInventory;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The area for crafting by hand: a crafting grid, a smithing table, an anvil and a stonecutter, one at a time. */
final class ManualWorkspaces {
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private final TerminalNetwork network;
    final ManualCrafting crafting;
    final ManualSmithing smithing;
    final ManualAnvil anvil;
    final ManualStonecutter stonecutter;

    ManualWorkspaces(WirelessComprehensiveWorkTerminalMenu menu, WirelessComprehensiveWorkTerminalMenuHost host,
                     TerminalNetwork network) {
        this.menu = menu;
        this.host = host;
        this.network = network;
        crafting = new ManualCrafting(menu, network);
        crafting.setSubstituteItems(host.isManualCraftingItemSubstitution());
        crafting.setSubstituteFluids(host.isManualCraftingFluidSubstitution());
        smithing = new ManualSmithing(menu, network,
                host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_SMITHING));
        anvil = new ManualAnvil(menu, network,
                host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_ANVIL));
        anvil.setName(host.getManualAnvilName());
        stonecutter = new ManualStonecutter(menu, network,
                host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER));
    }

    void syncOptions() {
        menu.sync(() -> mode().ordinal(), value -> setMode(ManualWorkspaceMode.fromOrdinal(value)));
        menu.sync(() -> crafting.substitutesItems() ? 1 : 0, value -> crafting.setSubstituteItems(value != 0));
        menu.sync(() -> crafting.substitutesFluids() ? 1 : 0, value -> crafting.setSubstituteFluids(value != 0));
        menu.sync(anvil::cost, anvil::setSyncedCost);
        menu.sync(stonecutter::selectedIndex, stonecutter::setSyncedIndex);
    }

    ManualWorkspaceMode mode() {
        return ManualWorkspaceMode.fromOrdinal(host.getManualWorkspaceMode());
    }

    void setMode(ManualWorkspaceMode mode) {
        host.setManualWorkspaceMode(mode.ordinal());
        activateSlots();
        updateResult();
    }

    /** The workstation that is open, or null for the crafting grid. */
    @Nullable
    private ManualStation station() {
        return station(mode());
    }

    @Nullable
    private ManualStation station(ManualWorkspaceMode mode) {
        return switch (mode) {
            case CRAFTING -> null;
            case SMITHING -> smithing;
            case ANVIL -> anvil;
            case STONECUTTER -> stonecutter;
        };
    }

    private List<ManualStation> stations() {
        return List.of(smithing, anvil, stonecutter);
    }

    void activateSlots() {
        var open = station();
        for (var station : stations()) {
            station.setActive(station == open);
        }
        for (var semantic : List.of(SlotSemantics.CRAFTING_GRID, SlotSemantics.CRAFTING_RESULT)) {
            for (var slot : menu.getSlots(semantic)) {
                if (slot instanceof AppEngSlot appEngSlot) {
                    appEngSlot.setActive(open == null);
                }
            }
        }
    }

    /** Opening another workstation computes its result, so only the open one has to be kept up to date. */
    void updateResult() {
        var open = station();
        if (open == null) {
            crafting.updateResult();
        } else {
            open.updateResult();
        }
    }

    boolean isIngredient(Slot slot) {
        return stations().stream().anyMatch(station -> station.isIngredient(slot));
    }

    boolean isResult(@Nullable Slot slot) {
        return slot != null && stations().stream().anyMatch(station -> station.isResult(slot));
    }

    boolean isOpen(Slot ingredientSlot) {
        return ingredientSlots().contains(ingredientSlot);
    }

    /** The slots that hold the ingredients of the open workstation. */
    List<Slot> ingredientSlots() {
        var open = station();
        return open == null ? menu.getSlots(SlotSemantics.CRAFTING_GRID) : open.ingredientSlots();
    }

    InternalInventory ingredients(ManualWorkspaceMode mode) {
        var station = station(mode);
        return station == null ? menu.getCraftingMatrix() : station.ingredients();
    }

    static boolean isCraftingAction(InventoryAction action) {
        return action == InventoryAction.CRAFT_SHIFT || action == InventoryAction.CRAFT_ALL
                || action == InventoryAction.CRAFT_ITEM || action == InventoryAction.CRAFT_STACK;
    }

    /** Returns false if AE2 should handle the action. */
    boolean craft(Player player, InventoryAction action, int slotIndex) {
        var open = station();
        if (open == null) {
            if (!crafting.handles(action, slotIndex)) {
                return false;
            }
            crafting.craft(player, action);
            return true;
        }
        if (!isCraftingAction(action) || slotIndex < 0 || slotIndex >= menu.slots.size()
                || !isResult(menu.slots.get(slotIndex))) {
            return false;
        }
        if (open.isResult(menu.slots.get(slotIndex)) && open.canTakeResult(player)) {
            open.craft(player, action);
            menu.forceInventorySyncOnNextBroadcast();
            menu.broadcastChanges();
        }
        return true;
    }

    ItemStack quickMoveResult(Player player, Slot slot) {
        var open = station();
        return open != null && open.isResult(slot) ? open.quickMoveResult(player) : ItemStack.EMPTY;
    }

    /** Returns whether anything was moved. */
    boolean moveIngredientsToNetwork(ManualWorkspaceMode mode) {
        var ingredients = ingredients(mode);
        boolean changed = false;
        for (int i = 0; i < ingredients.size(); i++) {
            var stack = ingredients.getStackInSlot(i);
            var key = AEItemKey.of(stack);
            int inserted = key == null ? 0 : (int) network.insert(key, stack.getCount());
            if (inserted > 0) {
                ingredients.setItemDirect(i, stack.copyWithCount(stack.getCount() - inserted));
                changed = true;
            }
        }
        if (changed) {
            updateResult();
            menu.broadcastChanges();
        }
        return changed;
    }

    /** Fills up stacks in the inventory first, then empty slots, and the hotbar before the rest, like AE2. */
    void moveIngredientsToPlayer() {
        var ingredients = ingredients(mode());
        var inventory = new PlayerInternalInventory(menu.getPlayerInventory());
        for (int i = 0; i < ingredients.size(); i++) {
            for (boolean empty : new boolean[]{false, true}) {
                for (int j = Inventory.getSelectionSize(); j-- > 0;) {
                    moveIngredient(ingredients, i, inventory, j, empty);
                }
                for (int j = Inventory.getSelectionSize(); j < Inventory.INVENTORY_SIZE; j++) {
                    moveIngredient(ingredients, i, inventory, j, empty);
                }
            }
        }
        updateResult();
        menu.broadcastChanges();
    }

    private static void moveIngredient(InternalInventory ingredients, int from, InternalInventory inventory, int to,
                                       boolean empty) {
        var stack = ingredients.getStackInSlot(from);
        if (!stack.isEmpty() && inventory.getStackInSlot(to).isEmpty() == empty) {
            ingredients.setItemDirect(from, inventory.getSlotInv(to).addItems(stack));
        }
    }
}
