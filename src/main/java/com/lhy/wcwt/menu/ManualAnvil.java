package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The anvil of the manual workspace. The vanilla menu does the work and takes the experience. */
final class ManualAnvil extends ManualStation {
    private final Anvil anvil;
    private String name = "";
    private int cost;

    ManualAnvil(WirelessComprehensiveWorkTerminalMenu menu, TerminalNetwork network, InternalInventory ingredients) {
        super(menu, network, ingredients);
        anvil = new Anvil();
        addSlots(anvil.result(), WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT,
                WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT);
    }

    String name() {
        return name;
    }

    /** Returns whether the name changed. */
    boolean setName(@Nullable String newName) {
        String filtered = newName == null ? "" : StringUtil.filterText(newName);
        if (filtered.length() > AnvilMenu.MAX_NAME_LENGTH) {
            filtered = filtered.substring(0, AnvilMenu.MAX_NAME_LENGTH);
        }
        if (filtered.equals(name)) {
            return false;
        }
        name = filtered;
        return true;
    }

    /** The levels that the result costs. The server computes them. */
    int cost() {
        return cost;
    }

    void setSyncedCost(int syncedCost) {
        cost = syncedCost;
    }

    @Override
    void updateResult() {
        boolean empty = ingredients.getStackInSlot(0).isEmpty();
        anvil.setIngredients(ingredients.getStackInSlot(0), empty ? ItemStack.EMPTY : ingredients.getStackInSlot(1));
        if (!menu.isClientSide()) {
            cost = empty ? 0 : anvil.getCost();
        }
    }

    @Override
    protected boolean canPay(Player player) {
        return anvil.getSlot(AnvilMenu.RESULT_SLOT).mayPickup(player);
    }

    @Override
    protected void consume(Player player, ItemStack result) {
        var before = copyIngredients();
        anvil.onTake(player, result);
        playSound(player, SoundEvents.ANVIL_USE, true);
        setIngredients(anvil.getSlot(0).getItem(), anvil.getSlot(1).getItem());
        network.refillEmptied(ingredients, before);
    }

    private final class Anvil extends AnvilMenu {
        Anvil() {
            super(-1, menu.getPlayerInventory(), ContainerLevelAccess.NULL);
        }

        @Override
        protected boolean isValidBlock(BlockState state) {
            return true;
        }

        @Override
        protected void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
        }

        /** Vanilla computes a result after every single slot change. */
        @Override
        public void slotsChanged(Container container) {
        }

        ResultContainer result() {
            return resultSlots;
        }

        void setIngredients(ItemStack left, ItemStack right) {
            inputSlots.setItem(0, left.copy());
            inputSlots.setItem(1, right.copy());
            setItemName(name);
            createResult();
        }
    }
}
