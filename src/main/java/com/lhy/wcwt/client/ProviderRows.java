package com.lhy.wcwt.client;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import com.lhy.wcwt.client.ProviderListSettings.DisplayMode;
import com.lhy.wcwt.client.ProviderListSettings.SearchMode;
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.network.PatternProviderListPacket.Entry;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The rows of the provider list.
 * Providers with the same name share one row with that name, which is followed by the rows with their slots.
 */
final class ProviderRows {
    static final int ROW_HEIGHT = 18;
    static final int COLUMNS = 9;
    /** Takes the place of all empty slots of a provider. */
    static final int EMPTY_SLOTS = -1;

    sealed interface Row {
        boolean belongsTo(long providerId);

        /** The provider that the buttons of this row act on. */
        Entry provider();
    }

    record GroupRow(PatternContainerGroup group, List<Entry> providers) implements Row {
        @Override
        public Entry provider() {
            return providers.getFirst();
        }

        @Override
        public boolean belongsTo(long providerId) {
            return providers.stream().anyMatch(entry -> entry.providerId() == providerId);
        }
    }

    record SlotsRow(Entry provider, List<Integer> slots) implements Row {
        @Override
        public boolean belongsTo(long providerId) {
            return provider.providerId() == providerId;
        }

        /** The first row of a provider also has the button that shows where it is. */
        boolean isFirst() {
            return slots.contains(0) || slots.contains(EMPTY_SLOTS);
        }
    }

    record SlotKey(long providerId, int slot) {
    }

    interface PatternMatcher {
        boolean matches(ItemStack pattern, String lowerCaseQuery, SearchMode mode);
    }

    private record NamedProvider(Entry entry, PatternSearch.Name name) {
    }

    private final PatternMatcher patterns;
    private List<Entry> providers = List.of();
    private @Nullable List<NamedProvider> sorted;
    private final List<Row> rows = new ArrayList<>();
    private final Set<SlotKey> matches = new HashSet<>();

    ProviderRows(PatternMatcher patterns) {
        this.patterns = patterns;
    }

    void setProviders(List<Entry> entries) {
        providers = List.copyOf(entries);
        namesChanged();
    }

    /** Has to be called after the language may have changed. */
    void namesChanged() {
        sorted = null;
    }

    void rebuild(String query, ProviderListSettings settings, boolean compactEmptySlots) {
        rebuild(query, settings.displayMode(), settings.searchMode(), settings.showsSlots(), compactEmptySlots);
    }

    void rebuild(String query, DisplayMode displayMode, SearchMode searchMode, boolean showSlots,
                 boolean compactEmptySlots) {
        rows.clear();
        matches.clear();
        String lowerCaseQuery = query.trim().toLowerCase(Locale.ROOT);
        Map<PatternContainerGroup, List<Entry>> groups = new LinkedHashMap<>();
        for (var provider : sorted()) {
            if (isShown(provider.entry(), displayMode)
                    && (lowerCaseQuery.isEmpty() || matches(provider, lowerCaseQuery, searchMode))) {
                groups.computeIfAbsent(provider.entry().group(), ignored -> new ArrayList<>()).add(provider.entry());
            }
        }
        groups.forEach((group, entries) -> {
            rows.add(new GroupRow(group, List.copyOf(entries)));
            if (showSlots) {
                entries.forEach(entry -> addSlots(entry, compactEmptySlots));
            }
        });
    }

    private void addSlots(Entry entry, boolean compactEmptySlots) {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < entry.inventorySize(); slot++) {
            if (!compactEmptySlots || !entry.slots().getOrDefault(slot, ItemStack.EMPTY).isEmpty()) {
                slots.add(slot);
            }
        }
        if (compactEmptySlots && entry.inventorySize() > entry.slots().size()) {
            slots.add(EMPTY_SLOTS);
        }
        for (int from = 0; from < slots.size(); from += COLUMNS) {
            rows.add(new SlotsRow(entry, List.copyOf(slots.subList(from, Math.min(slots.size(), from + COLUMNS)))));
        }
    }

    private static boolean isShown(Entry entry, DisplayMode displayMode) {
        return switch (displayMode) {
            case ALL, VISIBLE -> true;
            case NOT_FULL -> entry.slots().size() < entry.inventorySize();
            case WITH_PATTERNS -> !entry.slots().isEmpty();
        };
    }

    private List<NamedProvider> sorted() {
        if (sorted == null) {
            sorted = providers.stream()
                    .map(entry -> new NamedProvider(entry, new PatternSearch.Name(nameOf(entry))))
                    .sorted(Comparator.comparing(provider -> provider.name().lowerCase()))
                    .toList();
        }
        return sorted;
    }

    private boolean matches(NamedProvider provider, String lowerCaseQuery, SearchMode mode) {
        if (provider.name().contains(lowerCaseQuery)) {
            return true;
        }
        boolean found = false;
        for (var slot : provider.entry().slots().int2ObjectEntrySet()) {
            if (patterns.matches(slot.getValue(), lowerCaseQuery, mode)) {
                matches.add(new SlotKey(provider.entry().providerId(), slot.getIntKey()));
                found = true;
            }
        }
        return found;
    }

    static String nameOf(Entry entry) {
        return entry.group().name().getString();
    }

    List<Entry> providers() {
        return providers;
    }

    boolean hasProvider(long providerId) {
        return providers.stream().anyMatch(entry -> entry.providerId() == providerId);
    }

    List<Entry> providersNamedLike(String query) {
        return providers.stream().filter(entry -> JecSearchCompat.contains(nameOf(entry), query)).toList();
    }

    /** Whether the pattern in this slot made its provider show up in the search. */
    boolean isMatch(long providerId, int slot) {
        return matches.contains(new SlotKey(providerId, slot));
    }

    List<Row> rows() {
        return rows;
    }

    /** The row of the slot, or the one with the name of the provider if the slot is not shown. -1 if neither is. */
    int indexOf(long providerId, int slot) {
        int group = -1;
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            if (!row.belongsTo(providerId)) {
                continue;
            }
            if (row instanceof GroupRow) {
                group = i;
            } else if (slot >= 0 && row instanceof SlotsRow slots && slots.slots().contains(slot)) {
                return i;
            }
        }
        return group;
    }

    /** The rows that are on screen in a list of this height. */
    List<Row> visible(int scroll, int height) {
        int count = height / ROW_HEIGHT;
        // A row of slots may lose its lowest line.
        if (height % ROW_HEIGHT == ROW_HEIGHT - 1 && scroll + count < rows.size()
                && rows.get(scroll + count) instanceof SlotsRow) {
            count++;
        }
        int end = Math.min(rows.size(), scroll + Math.max(1, count));
        return scroll < end ? rows.subList(scroll, end) : List.of();
    }

    int maxScroll(int height) {
        return height <= 0 ? 0 : Math.max(0, rows.size() - Math.ceilDiv(height, ROW_HEIGHT));
    }
}
