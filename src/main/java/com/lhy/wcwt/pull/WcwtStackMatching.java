package com.lhy.wcwt.pull;

import appeng.api.stacks.AEItemKey;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.IClientRepo;
import appeng.menu.me.common.MEStorageMenu;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public final class WcwtStackMatching {
    private WcwtStackMatching() {
    }

    public static int getMaxStackSize(List<ItemStack> alternatives) {
        if (alternatives == null) {
            return 1;
        }
        return alternatives.stream()
                .filter(stack -> stack != null && !stack.isEmpty())
                .mapToInt(ItemStack::getMaxStackSize)
                .max()
                .orElse(1);
    }

    public static int clampRequestedAmount(List<ItemStack> alternatives, long requestedAmount) {
        return (int) Math.max(1L, Math.min(requestedAmount, getMaxStackSize(alternatives)));
    }

    public static boolean hasSpecificData(ItemStack stack) {
        return WcwtPullIngredientOrdering.componentSpecificityRank(stack) > 0;
    }

    /**
     * Returns true when the alternatives list requires an exact AEItemKey match
     * (i.e. NBT must also match).  Damageable items such as tools are excluded:
     * their {Damage:N} tag is part of the NBT, so insisting on an exact match
     * would prevent an undamaged network tool from satisfying a slot that lists
     * a specific durability value.  For tools we fall back to item-only matching.
     */
    public static boolean requiresExactItemKeyMatch(List<ItemStack> alternatives) {
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty()
                    && hasSpecificData(alternative)
                    && !isDamageable(alternative)) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesAnyAlternative(ItemStack stack, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        for (ItemStack alternative : alternatives) {
            if (sameItemAndTag(stack, alternative)) {
                return true;
            }
        }
        if (requiresExactItemKeyMatch(alternatives)) {
            return false;
        }
        if (wideIngredient != null && wideIngredient.test(stack)) {
            return true;
        }
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty() && ItemStack.isSameItem(stack, alternative)) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesItemKey(AEItemKey itemKey, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        if (itemKey == null) {
            return false;
        }
        for (ItemStack alternative : alternatives) {
            AEItemKey alternativeKey = AEItemKey.of(alternative);
            if (alternativeKey != null && alternativeKey.equals(itemKey)) {
                return true;
            }
        }
        if (requiresExactItemKeyMatch(alternatives)) {
            return false;
        }
        if (wideIngredient != null && itemKey.matches(wideIngredient)) {
            return true;
        }
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty() && itemKey.getItem() == alternative.getItem()) {
                return true;
            }
        }
        return false;
    }

    public static long reservePlayerInventoryIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient, int[] reservedAmounts, long requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        var playerItems = menu.getPlayerInventory().items;
        long remaining = requestedAmount;
        for (int slot = 0; slot < playerItems.size() && slot < reservedAmounts.length; slot++) {
            if (menu.isPlayerInventorySlotLocked(slot)) {
                continue;
            }
            var stack = playerItems.get(slot);
            if (!matchesAnyAlternative(stack, alternatives, wideIngredient)) {
                continue;
            }
            int available = stack.getCount() - reservedAmounts[slot];
            if (available <= 0) {
                continue;
            }
            int reserved = (int) Math.min(available, remaining);
            reservedAmounts[slot] += reserved;
            remaining -= reserved;
            if (remaining <= 0) {
                break;
            }
        }
        return requestedAmount - remaining;
    }

    // AE2 narrows the search by item. The caller still checks exact keys and available amounts.
    public static Collection<GridInventoryEntry> previewCandidates(IClientRepo repo, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        if (alternatives.isEmpty() || alternatives.stream().anyMatch(stack -> stack == null || stack.isEmpty())) {
            return repo.getAllEntries();
        }
        var items = alternatives.stream();
        if (wideIngredient != null && !requiresExactItemKeyMatch(alternatives)) {
            // Custom ingredients can accept items outside their displayed alternatives.
            if (wideIngredient.getClass() != Ingredient.class) {
                return repo.getAllEntries();
            }
            items = Stream.concat(items, Arrays.stream(wideIngredient.getItems()));
        }
        var candidates = items.map(ItemStack::getItem).distinct().map(ItemStack::new);
        return repo.getByIngredient(Ingredient.of(candidates));
    }

    public static long reserveClientRepoStoredIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient, Object2LongOpenHashMap<AEItemKey> reservedAmounts,
            long requestedAmount) {
        var clientRepo = menu.getClientRepo();
        if (clientRepo == null || requestedAmount <= 0) {
            return 0;
        }
        long remaining = requestedAmount;
        for (var entry : previewCandidates(clientRepo, alternatives, wideIngredient)) {
            if (entry.getStoredAmount() <= 0 || !(entry.getWhat() instanceof AEItemKey itemKey)) {
                continue;
            }
            if (!matchesItemKey(itemKey, alternatives, wideIngredient)) {
                continue;
            }

            long available = entry.getStoredAmount() - reservedAmounts.getLong(itemKey);
            if (available <= 0) {
                continue;
            }
            long reserved = Math.min(available, remaining);
            reservedAmounts.addTo(itemKey, reserved);
            remaining -= reserved;
            if (remaining <= 0) {
                break;
            }
        }
        return requestedAmount - remaining;
    }

    public static boolean hasClientRepoCraftableIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        var clientRepo = menu.getClientRepo();
        if (clientRepo == null) {
            return false;
        }
        for (var entry : previewCandidates(clientRepo, alternatives, wideIngredient)) {
            if (!entry.isCraftable() || !(entry.getWhat() instanceof AEItemKey itemKey)) {
                continue;
            }
            if (matchesItemKey(itemKey, alternatives, wideIngredient)) {
                return true;
            }
        }
        return false;
    }

    public static boolean sameItemAndTag(ItemStack first, ItemStack second) {
        return first != null
                && second != null
                && !first.isEmpty()
                && !second.isEmpty()
                && ItemStack.isSameItem(first, second)
                && Objects.equals(first.getTag(), second.getTag());
    }

    /** Returns true if the item has a durability bar (tools, armour, etc.). */
    public static boolean isDamageable(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem().canBeDepleted();
    }
}
