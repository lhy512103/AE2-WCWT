package com.lhy.wcwt.menu;

import appeng.api.behaviors.ContainerItemStrategies;
import appeng.api.config.Actionable;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKeyType;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantics;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.util.CraftingRecipeUtil;
import appeng.util.Platform;
import appeng.util.inv.CarriedItemInventory;
import appeng.util.inv.PlayerInternalInventory;
import appeng.util.prioritylist.IPartitionList;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.network.WcwtPullRecipeInputsPacket.RequestedIngredient;
import com.lhy.wcwt.pull.WcwtIngredientPriorities;
import com.lhy.wcwt.pull.WcwtMeIngredientExtraction;
import com.lhy.wcwt.pull.WcwtStackMatching;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * The crafting grid of the manual workspace. AE2 only replaces ingredients that run out with exactly the same item; with
 * substitution turned on, this also takes other items that fit the recipe and refills fluid containers.
 */
final class ManualCrafting {
    private static final int GRID_SIZE = 9;

    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final TerminalNetwork network;
    /** For each slot, what the recipe viewer offered when it last filled the grid. */
    private final List<List<ItemStack>> requestedAlternatives = new ArrayList<>(
            Collections.nCopies(GRID_SIZE, List.of()));
    private boolean substituteItems;
    private boolean substituteFluids;

    ManualCrafting(WirelessComprehensiveWorkTerminalMenu menu, TerminalNetwork network) {
        this.menu = menu;
        this.network = network;
    }

    boolean substitutesItems() {
        return substituteItems;
    }

    void setSubstituteItems(boolean substitute) {
        substituteItems = substitute;
    }

    boolean substitutesFluids() {
        return substituteFluids;
    }

    void setSubstituteFluids(boolean substitute) {
        substituteFluids = substitute;
    }

    void rememberAlternatives(List<RequestedIngredient> requestedIngredients) {
        Collections.fill(requestedAlternatives, List.of());
        for (var requested : requestedIngredients) {
            if (requested != null && requested.slotIndex() >= 0 && requested.slotIndex() < GRID_SIZE) {
                requestedAlternatives.set(requested.slotIndex(), WcwtIngredientPriorities.deduplicateItemAlternatives(
                        requested.alternatives().stream().filter(stack -> stack != null && !stack.isEmpty())
                                .map(stack -> stack.copyWithCount(1)).toList()));
            }
        }
    }

    void updateResult() {
        var input = createInput(menu.getCraftingMatrix());
        var level = menu.getPlayer().level();
        RecipeHolder<CraftingRecipe> recipe =
                WcwtPolymorphCompat.getCraftingRecipe(menu, input, level, menu.getPlayer(), menu.getCurrentRecipe())
                        .orElse(null);
        WcwtReflect.findDeclaredField(CraftingTermMenu.class, "currentRecipe")
                .ifPresent(field -> WcwtReflect.writeField(menu, field, recipe));
        ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(input, level.registryAccess());
        for (var slot : menu.getSlots(SlotSemantics.CRAFTING_RESULT)) {
            slot.set(result.copy());
        }
    }

    /** Without substitution AE2 does the crafting. */
    boolean handles(InventoryAction action, int slot) {
        return (substituteItems || substituteFluids) && ManualWorkspaces.isCraftingAction(action)
                && slot >= 0 && slot < menu.slots.size()
                && menu.getSlots(SlotSemantics.CRAFTING_RESULT).contains(menu.slots.get(slot));
    }

    void craft(Player player, InventoryAction action) {
        ItemStack expected = menu.getSlots(SlotSemantics.CRAFTING_RESULT).stream()
                .map(slot -> slot.getItem().copy()).filter(stack -> !stack.isEmpty()).findFirst()
                .orElse(ItemStack.EMPTY);
        if (expected.isEmpty()) {
            return;
        }
        int craftsPerStack = ManualStation.craftsPerStack(expected);
        int maxCrafts = switch (action) {
            case CRAFT_SHIFT, CRAFT_STACK -> craftsPerStack;
            case CRAFT_ALL -> craftsPerStack * Inventory.INVENTORY_SIZE;
            default -> 1;
        };
        boolean toInventory = action == InventoryAction.CRAFT_SHIFT || action == InventoryAction.CRAFT_ALL;
        InternalInventory target = toInventory ? new PlayerInternalInventory(player.getInventory())
                : new CarriedItemInventory(menu);
        var batch = new Batch(player, expected);
        try {
            for (int i = 0; i < maxCrafts && batch.craftOnce(target); i++) {
                // Everything happens in the condition.
            }
        } finally {
            if (batch.craftedAny) {
                menu.slotsChanged(menu.getCraftingMatrix().toContainer());
                // Let the normal server menu tick perform the full inventory broadcast once for the whole action.
                menu.forceInventorySyncOnNextBroadcast();
            }
        }
    }

    private static CraftingInput createInput(InternalInventory grid) {
        return CraftingInput.of(3, 3, Arrays.asList(copyGrid(grid)));
    }

    private static ItemStack[] copyGrid(InternalInventory grid) {
        var items = new ItemStack[GRID_SIZE];
        for (int i = 0; i < GRID_SIZE; i++) {
            items[i] = i < grid.size() ? grid.getStackInSlot(i).copy() : ItemStack.EMPTY;
        }
        return items;
    }

    /** One click, which may craft many times. What the recipe and the network offer is looked up once. */
    private final class Batch {
        private final Player player;
        private final ItemStack expected;
        private final InternalInventory grid = menu.getCraftingMatrix();
        private final @Nullable IPartitionList filter = network.viewCellFilter();
        private @Nullable WcwtMeIngredientExtraction.AvailableItems available;
        private @Nullable RecipeHolder<CraftingRecipe> alternativesRecipe;
        private final Map<AEItemKey, List<ItemStack>> recipeAlternatives = new HashMap<>();
        private boolean craftedAny;

        Batch(Player player, ItemStack expected) {
            this.player = player;
            this.expected = expected;
        }

        /** Returns whether it can go on. */
        boolean craftOnce(InternalInventory target) {
            var input = createInput(grid);
            var recipe = menu.getCurrentRecipe();
            if (recipe == null || !recipe.value().matches(input, player.level())) {
                updateResult();
                recipe = menu.getCurrentRecipe();
                if (recipe == null || !recipe.value().matches(input, player.level())) {
                    return false;
                }
            }
            ItemStack output = recipe.value().assemble(input, player.level().registryAccess());
            if (output.isEmpty() || !ItemStack.isSameItemSameComponents(expected, output)
                    || !target.simulateAdd(output).isEmpty()) {
                return false;
            }

            var before = copyGrid(grid);
            output.onCraftedBy(player.level(), player, output.getCount());
            EventHooks.firePlayerCraftingEvent(player, output, grid.toContainer());
            consumeIngredients(recipe);
            refill(before, recipe, output);
            craftedAny = true;

            ItemStack rest = target.addItems(output);
            if (!rest.isEmpty()) {
                Platform.spawnDrops(player.level(), player.blockPosition(), List.of(rest));
                return false;
            }
            return true;
        }

        private void consumeIngredients(RecipeHolder<CraftingRecipe> recipe) {
            var positioned = CraftingInput.ofPositioned(3, 3, Arrays.asList(copyGrid(grid)));
            CommonHooks.setCraftingPlayer(player);
            NonNullList<ItemStack> remainders;
            try {
                remainders = recipe.value().getRemainingItems(positioned.input());
            } finally {
                CommonHooks.setCraftingPlayer(null);
            }
            for (int slot = 0; slot < Math.min(GRID_SIZE, grid.size()); slot++) {
                grid.extractItem(slot, 1, false);
                // The recipe only sees the part of the grid that has items in it, so its rows can be shorter than 3.
                int x = slot % 3 - positioned.left();
                int y = slot / 3 - positioned.top();
                int width = positioned.input().width();
                if (x < 0 || x >= width || y < 0 || y * width + x >= remainders.size()) {
                    continue;
                }
                ItemStack remainder = remainders.get(y * width + x).copy();
                if (remainder.isEmpty()) {
                    continue;
                }
                if (grid.getStackInSlot(slot).isEmpty()) {
                    grid.setItemDirect(slot, remainder);
                } else if (!player.getInventory().add(remainder)) {
                    player.drop(remainder, false);
                }
            }
        }

        private void refill(ItemStack[] before, RecipeHolder<CraftingRecipe> recipe, ItemStack output) {
            for (int slot = 0; slot < Math.min(GRID_SIZE, grid.size()); slot++) {
                if (before[slot].isEmpty()) {
                    continue;
                }
                var current = grid.getStackInSlot(slot);
                ItemStack replacement = !current.isEmpty()
                        ? substituteFluids ? refillContainer(slot, current, before, recipe, output) : ItemStack.EMPTY
                        : findReplacement(slot, before, recipe, output);
                if (!replacement.isEmpty()) {
                    grid.setItemDirect(slot, replacement);
                }
            }
        }

        private ItemStack findReplacement(int slot, ItemStack[] before, RecipeHolder<CraftingRecipe> recipe,
                                          ItemStack output) {
            var key = AEItemKey.of(before[slot]);
            if ((filter == null || filter.isListed(key)) && network.extract(key, 1) > 0) {
                return key.toStack(1);
            }
            if (!substituteItems) {
                return ItemStack.EMPTY;
            }
            var requested = requestedAlternativesFor(slot, before[slot]);
            var replacement = extractAlternative(requested, slot, before, recipe, output);
            if (!replacement.isEmpty()) {
                return replacement;
            }
            var all = new ArrayList<>(requested);
            for (var alternative : alternativesOf(recipe, key, before[slot])) {
                addIfAbsent(all, alternative);
            }
            return all.size() == requested.size() ? ItemStack.EMPTY
                    : extractAlternative(all, slot, before, recipe, output);
        }

        private ItemStack extractAlternative(List<ItemStack> alternatives, int slot, ItemStack[] before,
                                             RecipeHolder<CraftingRecipe> recipe, ItemStack output) {
            if (!alternatives.isEmpty()) {
                for (var candidate : storedAlternatives(alternatives)) {
                    if (fits(candidate.toStack(), slot, before, recipe, output) && network.extract(candidate, 1) > 0) {
                        return candidate.toStack(1);
                    }
                }
            }
            return ItemStack.EMPTY;
        }

        private Iterable<AEItemKey> storedAlternatives(List<ItemStack> alternatives) {
            if (available == null) {
                available = network.availableItems();
            }
            var ordered = WcwtIngredientPriorities.deduplicateItemAlternatives(alternatives);
            var candidates = new LinkedHashSet<AEItemKey>();
            for (var alternative : ordered) {
                var key = AEItemKey.of(alternative);
                if (key != null && available.amount(key) > 0) {
                    candidates.add(key);
                }
            }
            if (!WcwtStackMatching.requiresExactItemKeyMatch(alternatives)) {
                // Only keys of the alternatives' items can match, so the rest of the network is not looked at.
                var ingredient = WcwtMeIngredientExtraction.ingredientFromItemStacks(alternatives);
                for (var alternative : ordered) {
                    for (var key : available.keysFor(alternative.getItem())) {
                        if (!candidates.contains(key)
                                && WcwtStackMatching.matchesItemKey(key, alternatives, ingredient)) {
                            candidates.add(key);
                        }
                    }
                }
            }
            return candidates;
        }

        private List<ItemStack> alternativesOf(RecipeHolder<CraftingRecipe> recipe, AEItemKey key, ItemStack used) {
            if (alternativesRecipe != recipe) {
                alternativesRecipe = recipe;
                recipeAlternatives.clear();
            }
            return recipeAlternatives.computeIfAbsent(key, ignored -> {
                var result = new ArrayList<ItemStack>();
                for (Ingredient ingredient : CraftingRecipeUtil.getIngredients(recipe.value())) {
                    if (!ingredient.isEmpty() && ingredient.test(used)) {
                        Arrays.stream(ingredient.getItems()).forEach(item -> addIfAbsent(result, item));
                    }
                }
                return result;
            });
        }

        /** Whether the recipe still makes the same thing with another item in the slot. */
        private boolean fits(ItemStack candidate, int slot, ItemStack[] before, RecipeHolder<CraftingRecipe> recipe,
                             ItemStack output) {
            var items = new ItemStack[GRID_SIZE];
            for (int i = 0; i < GRID_SIZE; i++) {
                items[i] = i == slot ? candidate.copyWithCount(1) : before[i].copy();
            }
            var input = CraftingInput.of(3, 3, Arrays.asList(items));
            return recipe.value().matches(input, player.level()) && ItemStack.isSameItemSameComponents(output,
                    recipe.value().assemble(input, player.level().registryAccess()));
        }

        /** Fills the container that the recipe emptied with the same fluid from the network. */
        private ItemStack refillContainer(int slot, ItemStack emptied, ItemStack[] before,
                                          RecipeHolder<CraftingRecipe> recipe, ItemStack output) {
            var contained = ContainerItemStrategies.getContainedStack(before[slot], AEKeyType.fluids());
            if (emptied.getCount() != 1 || contained == null || !(contained.what() instanceof AEFluidKey fluid)
                    || contained.amount() <= 0) {
                return ItemStack.EMPTY;
            }
            int amount = (int) Math.min(Integer.MAX_VALUE, contained.amount());
            var filled = fill(emptied, fluid, amount);
            return !filled.isEmpty() && fits(filled, slot, before, recipe, output) && network.extractAll(fluid, amount)
                    ? filled.copyWithCount(1) : ItemStack.EMPTY;
        }
    }

    private List<ItemStack> requestedAlternativesFor(int slot, ItemStack used) {
        var alternatives = requestedAlternatives.get(slot);
        return !alternatives.isEmpty() && WcwtStackMatching.matchesAnyAlternative(used, alternatives,
                WcwtMeIngredientExtraction.ingredientFromItemStacks(alternatives)) ? alternatives : List.of();
    }

    private static void addIfAbsent(List<ItemStack> stacks, ItemStack candidate) {
        if (!candidate.isEmpty()
                && stacks.stream().noneMatch(stack -> ItemStack.isSameItemSameComponents(stack, candidate))) {
            stacks.add(candidate.copyWithCount(1));
        }
    }

    private static ItemStack fill(ItemStack container, AEFluidKey fluid, int amount) {
        var handler = FluidUtil.getFluidHandler(container.copyWithCount(1)).orElse(null);
        if (handler != null && handler.fill(fluid.toStack(amount), Actionable.SIMULATE.getFluidAction()) >= amount
                && handler.fill(fluid.toStack(amount), Actionable.MODULATE.getFluidAction()) >= amount) {
            return handler.getContainer();
        }
        return container.is(Items.BUCKET) ? FluidUtil.getFilledBucket(fluid.toStack(amount)) : ItemStack.EMPTY;
    }
}
