package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantic;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A workstation of the manual workspace besides the crafting grid. Its ingredients are stored in the terminal, and
 * ingredients that run out are replaced from the network.
 */
abstract class ManualStation {
    protected final WirelessComprehensiveWorkTerminalMenu menu;
    protected final TerminalNetwork network;
    protected final InternalInventory ingredients;
    private final List<Slot> ingredientSlots = new ArrayList<>();
    private ResultSlot resultSlot;
    private long lastSoundTime = Long.MIN_VALUE;

    protected ManualStation(WirelessComprehensiveWorkTerminalMenu menu, TerminalNetwork network,
                            InternalInventory ingredients) {
        this.menu = menu;
        this.network = network;
        this.ingredients = ingredients;
    }

    /** Adds one slot per ingredient and one for the result. */
    protected final void addSlots(Container result, SlotSemantic resultSemantic, SlotSemantic... ingredientSemantics) {
        for (int i = 0; i < ingredientSemantics.length; i++) {
            var slot = new IngredientSlot(i);
            ingredientSlots.add(slot);
            menu.addWorkspaceSlot(slot, ingredientSemantics[i]);
        }
        resultSlot = new ResultSlot(result);
        menu.addWorkspaceSlot(resultSlot, resultSemantic);
    }

    protected boolean accepts(int slot, ItemStack stack) {
        return true;
    }

    /** Recomputes what the ingredients make. */
    abstract void updateResult();

    /** Whether the player fulfills the requirements for the result, for example its cost. */
    protected boolean canPay(Player player) {
        return true;
    }

    /** Uses up the ingredients of one result. */
    protected abstract void consume(Player player, ItemStack result);

    final InternalInventory ingredients() {
        return ingredients;
    }

    final List<Slot> ingredientSlots() {
        return ingredientSlots;
    }

    final boolean isResult(Slot slot) {
        return slot == resultSlot;
    }

    final boolean isIngredient(Slot slot) {
        return ingredientSlots.contains(slot);
    }

    final void setActive(boolean active) {
        for (var slot : ingredientSlots) {
            ((AppEngSlot) slot).setActive(active);
        }
        resultSlot.setWcwtActive(active);
    }

    final boolean canTakeResult(Player player) {
        return resultSlot.isActive() && resultSlot.hasItem() && canPay(player);
    }

    protected final ItemStack result() {
        return resultSlot.getItem();
    }

    /** Shift-clicking the result. Returns what was moved, or an empty stack. */
    ItemStack quickMoveResult(Player player) {
        ItemStack result = result().copy();
        if (!canTakeResult(player) || !menu.moveWholeStackToPlayerInventory(result)) {
            return ItemStack.EMPTY;
        }
        consume(player, result.copy());
        updateResult();
        return result;
    }

    /** Clicking the result, as often as the action asks for. */
    void craft(Player player, InventoryAction action) {
        ItemStack template = result().copy();
        int craftsPerStack = craftsPerStack(template);
        int maxCrafts = switch (action) {
            case CRAFT_ITEM -> 1;
            case CRAFT_STACK, CRAFT_SHIFT -> craftsPerStack;
            case CRAFT_ALL -> craftsPerStack * Inventory.INVENTORY_SIZE;
            default -> 0;
        };
        boolean toHand = action == InventoryAction.CRAFT_ITEM || action == InventoryAction.CRAFT_STACK;
        for (int i = 0; i < maxCrafts && canTakeResult(player); i++) {
            ItemStack result = result().copy();
            if (!ItemStack.isSameItemSameComponents(template, result)
                    || !(toHand ? addToHand(result) : menu.moveWholeStackToPlayerInventory(result))) {
                break;
            }
            consume(player, result);
            updateResult();
        }
    }

    protected static int craftsPerStack(ItemStack result) {
        return Math.max(1, result.getMaxStackSize() / Math.max(1, result.getCount()));
    }

    private boolean addToHand(ItemStack result) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            menu.setCarried(result.copy());
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(carried, result)
                || carried.getCount() + result.getCount() > result.getMaxStackSize()) {
            return false;
        }
        menu.setCarried(carried.copyWithCount(carried.getCount() + result.getCount()));
        return true;
    }

    protected final ItemStack[] copyIngredients() {
        var copy = new ItemStack[ingredients.size()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = ingredients.getStackInSlot(i).copy();
        }
        return copy;
    }

    /** The stacks are copied first, because storing one can already refresh the workstation. */
    protected final void setIngredients(ItemStack... stacks) {
        var copies = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            copies[i] = stacks[i].copy();
        }
        for (int i = 0; i < copies.length; i++) {
            ingredients.setItemDirect(i, copies[i]);
        }
    }

    /** Plays the sound of the workstation, at most once per tick. */
    protected final void playSound(Player player, SoundEvent sound, boolean varyPitch) {
        long gameTime = player.level().getGameTime();
        if (lastSoundTime != gameTime) {
            lastSoundTime = gameTime;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.BLOCKS, 1.0F,
                    varyPitch ? player.level().random.nextFloat() * 0.1F + 0.9F : 1.0F);
        }
    }

    private final class IngredientSlot extends AppEngSlot {
        private final int index;

        IngredientSlot(int index) {
            super(ingredients, index);
            this.index = index;
            setActive(false);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return super.mayPlace(stack) && accepts(index, stack);
        }
    }

    /** Results are only taken through the crafting actions, which use up the ingredients. */
    private final class ResultSlot extends Slot implements WcwtActivatableSlot {
        private boolean active;

        ResultSlot(Container result) {
            super(result, 0, 0, 0);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            consume(player, stack);
            updateResult();
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }
}
