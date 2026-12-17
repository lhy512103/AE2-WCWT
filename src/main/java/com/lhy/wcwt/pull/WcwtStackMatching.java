package com.lhy.wcwt.pull;

import com.lhy.wcwt.client.RepoChanges;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import appeng.api.stacks.AEItemKey;
import appeng.menu.me.common.IClientRepo;
import appeng.menu.me.common.MEStorageMenu;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class WcwtStackMatching {
    private WcwtStackMatching() {
    }

    public static final class UniqueStacks {
        private final List<ItemStack> stacks = new ArrayList<>();
        private final LongOpenHashSet hashes = new LongOpenHashSet();

        public boolean add(ItemStack stack) {
            if (stack == null || stack.isEmpty()) {
                return false;
            }
            long hash = ItemStack.hashItemAndComponents(stack);
            if (!hashes.add(hash)) {
                for (ItemStack existing : stacks) {
                    if (ItemStack.isSameItemSameComponents(existing, stack)) {
                        return false;
                    }
                }
            }
            stacks.add(stack);
            return true;
        }

        public List<ItemStack> list() {
            return stacks;
        }
    }

    /** What the terminal shows, prepared for matching the ingredients of many recipes. */
    public static final class ClientRepoIndex {
        private static WeakReference<IClientRepo> lastRepo = new WeakReference<>(null);
        private static long lastVersion;
        private static ClientRepoIndex last = new ClientRepoIndex();

        private final Object2LongOpenHashMap<AEItemKey> stored = new Object2LongOpenHashMap<>();
        private final ObjectOpenHashSet<AEItemKey> craftable = new ObjectOpenHashSet<>();
        private final Map<Item, List<AEItemKey>> storedByItem = new IdentityHashMap<>();
        private final Map<Item, List<AEItemKey>> craftableByItem = new IdentityHashMap<>();

        private ClientRepoIndex() {
            stored.defaultReturnValue(0L);
        }

        /** Recipe viewers ask for every visible recipe, so the index is shared until the repository changes. */
        public static synchronized ClientRepoIndex of(MEStorageMenu menu) {
            var clientRepo = menu.getClientRepo();
            if (clientRepo == null) {
                return new ClientRepoIndex();
            }
            if (!(clientRepo instanceof RepoChanges changes)) {
                return build(clientRepo);
            }
            if (lastRepo.get() != clientRepo || lastVersion != changes.wcwt$contentVersion()) {
                last = build(clientRepo);
                lastRepo = new WeakReference<>(clientRepo);
                lastVersion = changes.wcwt$contentVersion();
            }
            return last;
        }

        private static ClientRepoIndex build(IClientRepo clientRepo) {
            var index = new ClientRepoIndex();
            for (var entry : clientRepo.getAllEntries()) {
                if (!(entry.getWhat() instanceof AEItemKey itemKey)) {
                    continue;
                }
                if (entry.getStoredAmount() > 0) {
                    index.stored.addTo(itemKey, entry.getStoredAmount());
                    index.storedByItem.computeIfAbsent(itemKey.getItem(), item -> new ArrayList<>(1)).add(itemKey);
                }
                if (entry.isCraftable()) {
                    index.craftable.add(itemKey);
                    index.craftableByItem.computeIfAbsent(itemKey.getItem(), item -> new ArrayList<>(1)).add(itemKey);
                }
            }
            return index;
        }
    }

    /**
     * All keys that match loosely: by the item of an alternative, or by the ingredient. Only ingredients added by mods
     * look at more than the item, so only those have to be tested against every key.
     */
    private static Iterable<AEItemKey> looseMatches(Map<Item, List<AEItemKey>> keysByItem, Set<AEItemKey> allKeys,
            List<ItemStack> alternatives, @Nullable Ingredient wideIngredient) {
        if (wideIngredient != null && wideIngredient.isCustom()) {
            var matches = new ArrayList<AEItemKey>();
            for (AEItemKey itemKey : allKeys) {
                if (matchesItemKey(itemKey, alternatives, wideIngredient)) {
                    matches.add(itemKey);
                }
            }
            return matches;
        }
        var items = new LinkedHashSet<Item>();
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty()) {
                items.add(alternative.getItem());
            }
        }
        if (wideIngredient != null) {
            for (ItemStack stack : wideIngredient.getItems()) {
                items.add(stack.getItem());
            }
        }
        var matches = new ArrayList<AEItemKey>();
        for (Item item : items) {
            matches.addAll(keysByItem.getOrDefault(item, List.of()));
        }
        return matches;
    }

    public static boolean hasSpecificData(ItemStack stack) {
        return WcwtPullIngredientOrdering.componentSpecificityRank(stack) > 0;
    }

    public static boolean requiresExactItemKeyMatch(List<ItemStack> alternatives) {
        for (ItemStack alternative : alternatives) {
            if (alternative != null && !alternative.isEmpty() && hasSpecificData(alternative)) {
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
            if (sameItemAndComponents(stack, alternative)) {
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

    public static boolean reserveClientRepoStoredIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient, Object2IntOpenHashMap<AEItemKey> reservedAmounts) {
        return reserveClientRepoStoredIngredient(menu, alternatives, wideIngredient, reservedAmounts, 1) == 1;
    }

    public static int reserveClientRepoStoredIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient, Object2IntOpenHashMap<AEItemKey> reservedAmounts,
            int requestedAmount) {
        return reserveFromIndex(ClientRepoIndex.of(menu), alternatives, wideIngredient, reservedAmounts, requestedAmount);
    }

    public static int reserveFromIndex(ClientRepoIndex index, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient, Object2IntOpenHashMap<AEItemKey> reservedAmounts,
            int requestedAmount) {
        if (index == null || requestedAmount <= 0) {
            return 0;
        }
        int reserved = 0;
        for (ItemStack alternative : alternatives) {
            AEItemKey key = AEItemKey.of(alternative);
            if (key == null) {
                continue;
            }
            reserved += takeStored(index, key, reservedAmounts, requestedAmount - reserved);
            if (reserved >= requestedAmount) {
                return reserved;
            }
        }
        if (requiresExactItemKeyMatch(alternatives)) {
            return reserved;
        }
        for (AEItemKey itemKey : looseMatches(index.storedByItem, index.stored.keySet(), alternatives, wideIngredient)) {
            reserved += takeStored(index, itemKey, reservedAmounts, requestedAmount - reserved);
            if (reserved >= requestedAmount) {
                return reserved;
            }
        }
        return reserved;
    }

    public static boolean hasClientRepoCraftableIngredient(MEStorageMenu menu, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        return hasCraftableFromIndex(ClientRepoIndex.of(menu), alternatives, wideIngredient);
    }

    public static boolean hasCraftableFromIndex(ClientRepoIndex index, List<ItemStack> alternatives,
            @Nullable Ingredient wideIngredient) {
        if (index == null) {
            return false;
        }
        for (ItemStack alternative : alternatives) {
            AEItemKey key = AEItemKey.of(alternative);
            if (key != null && index.craftable.contains(key)) {
                return true;
            }
        }
        if (requiresExactItemKeyMatch(alternatives)) {
            return false;
        }
        return looseMatches(index.craftableByItem, index.craftable, alternatives, wideIngredient).iterator().hasNext();
    }

    private static int takeStored(ClientRepoIndex index, AEItemKey itemKey,
            Object2IntOpenHashMap<AEItemKey> reservedAmounts, int remaining) {
        if (remaining <= 0) {
            return 0;
        }
        long available = index.stored.getLong(itemKey) - reservedAmounts.getInt(itemKey);
        if (available <= 0) {
            return 0;
        }
        int amount = (int) Math.min(available, remaining);
        reservedAmounts.addTo(itemKey, amount);
        return amount;
    }

    public static boolean sameItemAndComponents(ItemStack first, ItemStack second) {
        return first != null
                && second != null
                && !first.isEmpty()
                && !second.isEmpty()
                && ItemStack.isSameItemSameComponents(first, second);
    }
}
