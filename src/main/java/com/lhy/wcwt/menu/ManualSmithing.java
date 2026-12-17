package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import org.jetbrains.annotations.Nullable;

/** The smithing table of the manual workspace. The vanilla menu does the work. */
final class ManualSmithing extends ManualStation {
    private final Table table;

    ManualSmithing(WirelessComprehensiveWorkTerminalMenu menu, TerminalNetwork network, InternalInventory ingredients) {
        super(menu, network, ingredients);
        table = new Table();
        addSlots(table.result(), WcwtSlotSemantics.WCWT_MANUAL_SMITHING_RESULT,
                WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE,
                WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return table.getSlot(slot).mayPlace(stack);
    }

    @Override
    void updateResult() {
        table.setIngredients(ingredients);
        var level = menu.getPlayer().level();
        var input = new SmithingRecipeInput(ingredients.getStackInSlot(0).copy(),
                ingredients.getStackInSlot(1).copy(), ingredients.getStackInSlot(2).copy());
        // Polymorph lets the player choose if several recipes match.
        RecipeHolder<SmithingRecipe> recipe = WcwtPolymorphCompat.getSmithingRecipe(menu, input, level,
                menu.getPlayer()).orElse(null);
        ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(input, level.registryAccess());
        if (!result.isItemEnabled(level.enabledFeatures())) {
            recipe = null;
            result = ItemStack.EMPTY;
        }
        table.setRecipe(recipe, result);
    }

    @Override
    protected boolean canPay(Player player) {
        return table.getSlot(SmithingMenu.RESULT_SLOT).mayPickup(player);
    }

    @Override
    protected void consume(Player player, ItemStack result) {
        var before = copyIngredients();
        table.take(player, result);
        playSound(player, SoundEvents.SMITHING_TABLE_USE, true);
        setIngredients(table.getSlot(0).getItem(), table.getSlot(1).getItem(), table.getSlot(2).getItem());
        network.refillEmptied(ingredients, before);
    }

    private final class Table extends SmithingMenu {
        Table() {
            super(-1, menu.getPlayerInventory(), ContainerLevelAccess.NULL);
        }

        /** The recipe is chosen in {@link #updateResult}. */
        @Override
        public void slotsChanged(Container container) {
        }

        ResultContainer result() {
            return resultSlots;
        }

        void setIngredients(InternalInventory from) {
            for (int i = 0; i < inputSlots.getContainerSize(); i++) {
                inputSlots.setItem(i, from.getStackInSlot(i).copy());
            }
        }

        void setRecipe(@Nullable RecipeHolder<SmithingRecipe> recipe, ItemStack result) {
            selectedRecipe = recipe;
            if (recipe != null) {
                resultSlots.setRecipeUsed(recipe);
            }
            resultSlots.setItem(0, result);
        }

        void take(Player player, ItemStack result) {
            resultSlots.setItem(0, result.copy());
            var slot = getSlot(RESULT_SLOT);
            slot.remove(result.getCount());
            slot.onTake(player, result);
        }
    }
}
