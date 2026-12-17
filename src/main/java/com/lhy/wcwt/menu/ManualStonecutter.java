package com.lhy.wcwt.menu;

import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.helpers.InventoryAction;
import appeng.util.Platform;
import appeng.util.inv.PlayerInternalInventory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The stonecutter of the manual workspace. It crafts whole stacks at once, also from what is in the network. */
final class ManualStonecutter extends ManualStation {
    private final ResultContainer resultContainer = new ResultContainer();
    private final StonecuttingRecipes recipes = new StonecuttingRecipes();
    private @Nullable ResourceLocation recipeId;
    private int selected = -1;
    /** What the server selected before the client knew the input, and with it the recipes. */
    private int pendingSelection = -1;

    ManualStonecutter(WirelessComprehensiveWorkTerminalMenu menu, TerminalNetwork network,
                      InternalInventory ingredients) {
        super(menu, network, ingredients);
        addSlots(resultContainer, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT,
                WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT);
    }

    List<RecipeHolder<StonecutterRecipe>> recipes() {
        refreshRecipes();
        return recipes.list();
    }

    @Nullable
    ResourceLocation recipeId() {
        refreshRecipes();
        return recipeId;
    }

    void selectRecipe(@Nullable ResourceLocation id) {
        pendingSelection = -1;
        refreshRecipes();
        select(recipes.indexOf(id));
        updateResult();
    }

    int selectedIndex() {
        return selected;
    }

    void setSyncedIndex(int index) {
        pendingSelection = index;
        if (selected != index) {
            refreshRecipes();
            selected = index;
            recipeId = recipes.has(index) ? recipes.list().get(index).id() : null;
            updateResult();
        }
    }

    private void select(int index) {
        boolean valid = recipes.has(index);
        selected = valid ? index : -1;
        recipeId = valid ? recipes.list().get(index).id() : null;
    }

    private void refreshRecipes() {
        boolean changed = recipes.setInput(AEItemKey.of(ingredients.getStackInSlot(0)), menu.getPlayer().level());
        if (changed && recipeId == null && selected < 0 && recipes.has(pendingSelection)) {
            selected = pendingSelection;
            pendingSelection = -1;
        }
        int index = recipes.indexOf(recipeId);
        // Another material usually has the same shapes in the same places.
        select(index >= 0 ? index : selected);
    }

    @Override
    void updateResult() {
        refreshRecipes();
        ItemStack output = ItemStack.EMPTY;
        if (recipes.has(selected)) {
            var recipe = recipes.list().get(selected);
            var level = menu.getPlayer().level();
            output = recipe.value().assemble(
                    new SingleRecipeInput(ingredients.getStackInSlot(0).copyWithCount(1)), level.registryAccess());
            if (output.isItemEnabled(level.enabledFeatures())) {
                resultContainer.setRecipeUsed(recipe);
            } else {
                output = ItemStack.EMPTY;
            }
        }
        resultContainer.setItem(0, output);
    }

    @Override
    protected void consume(Player player, ItemStack crafted) {
        crafted.onCraftedBy(player.level(), player, crafted.getCount());
        consume(player, 1);
    }

    @Override
    ItemStack quickMoveResult(Player player) {
        ItemStack output = result().copy();
        if (!canTakeResult(player) || craftToInventory(player, output, craftsPerStack(output)) <= 0) {
            return ItemStack.EMPTY;
        }
        updateResult();
        return output;
    }

    @Override
    void craft(Player player, InventoryAction action) {
        ItemStack output = result().copy();
        if (!canTakeResult(player)) {
            return;
        }
        int perStack = craftsPerStack(output);
        switch (action) {
            case CRAFT_ITEM -> craftToHand(player, output, 1);
            case CRAFT_STACK -> craftToHand(player, output, perStack);
            case CRAFT_SHIFT -> craftToInventory(player, output, perStack);
            case CRAFT_ALL -> craftToInventory(player, output, Integer.MAX_VALUE);
            default -> {
            }
        }
        updateResult();
    }

    private void craftToHand(Player player, ItemStack output, int wantedCrafts) {
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, output)) {
            return;
        }
        int room = output.getMaxStackSize() - carried.getCount();
        int amount = consume(player, Math.min(wantedCrafts, room / output.getCount())) * output.getCount();
        if (amount > 0) {
            var crafted = output.copyWithCount(carried.getCount() + amount);
            crafted.onCraftedBy(player.level(), player, amount);
            menu.setCarried(crafted);
        }
    }

    /** Returns how often it crafted. */
    private int craftToInventory(Player player, ItemStack output, int wantedCrafts) {
        int crafts = consume(player, Math.min(wantedCrafts, roomFor(player, output) / output.getCount()));
        var inventory = new PlayerInternalInventory(player.getInventory());
        for (int left = crafts * output.getCount(); left > 0; left -= output.getMaxStackSize()) {
            var crafted = output.copyWithCount(Math.min(left, output.getMaxStackSize()));
            crafted.onCraftedBy(player.level(), player, crafted.getCount());
            var rest = inventory.addItems(crafted);
            if (!rest.isEmpty()) {
                Platform.spawnDrops(player.level(), player.blockPosition(), List.of(rest));
            }
        }
        return crafts;
    }

    private static int roomFor(Player player, ItemStack output) {
        int room = 0;
        for (var stack : player.getInventory().items) {
            if (stack.isEmpty()) {
                room += output.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(stack, output)) {
                room += Math.max(0, output.getMaxStackSize() - stack.getCount());
            }
        }
        return room;
    }

    /** Uses up ingredients, first from the slot and then from the network. Returns for how many crafts it was enough. */
    private int consume(Player player, int wantedCrafts) {
        ItemStack input = ingredients.getStackInSlot(0).copy();
        if (input.isEmpty() || wantedCrafts <= 0) {
            return 0;
        }
        int fromSlot = Math.min(input.getCount(), wantedCrafts);
        int crafts = fromSlot;
        if (fromSlot < wantedCrafts) {
            var filter = network.viewCellFilter();
            var key = AEItemKey.of(input);
            if (filter == null || filter.isListed(key)) {
                crafts += (int) network.extract(key, wantedCrafts - fromSlot);
            }
        }
        resultContainer.awardUsedRecipes(player, List.of(input));
        var before = copyIngredients();
        ingredients.setItemDirect(0, input.copyWithCount(input.getCount() - fromSlot));
        playSound(player, SoundEvents.UI_STONECUTTER_TAKE_RESULT, false);
        network.refillEmptied(ingredients, before);
        return crafts;
    }
}
