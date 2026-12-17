package com.lhy.wcwt.menu;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import com.lhy.wcwt.util.PatternProviderIds;
import com.lhy.wcwt.util.PatternProviderSorts;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The pattern providers on the network of a terminal. A menu reads its provider slots every tick, and every action
 * looks for a provider, so the network is searched at most once per tick.
 */
final class NetworkPatternProviders {
    /** How long a slot may show a provider that has just been hidden or lost its channel. */
    private static final int DISPLAY_INTERVAL_TICKS = 5;

    private final Supplier<@Nullable IGrid> grid;
    private final LongSupplier gameTime;

    /** Valid for {@link #tick}. The sorted view needs the group of every provider, so it is only built on demand. */
    private List<PatternContainer> found = List.of();
    @Nullable
    private Map<Long, PatternContainer> byId;
    @Nullable
    private List<PatternContainer> sorted;
    private final Map<PatternContainer, PatternContainerGroup> groups = new IdentityHashMap<>();
    private long tick = Long.MIN_VALUE;

    private Map<Long, PatternContainer> displayed = Map.of();
    private long displayedSince = Long.MIN_VALUE;

    NetworkPatternProviders(Supplier<@Nullable IGrid> grid, LongSupplier gameTime) {
        this.grid = grid;
        this.gameTime = gameTime;
    }

    /** Visible providers in terminal order. */
    List<PatternContainer> sorted() {
        refresh();
        if (sorted == null) {
            var providers = new ArrayList<PatternContainer>(found.size());
            for (var provider : found) {
                if (groupOf(provider) != null) {
                    providers.add(provider);
                }
            }
            PatternProviderSorts.sortStable(providers, this::groupOf);
            sorted = providers;
        }
        return sorted;
    }

    /** Looks at the machines around the provider, so the answer is kept for the rest of the tick. */
    @Nullable
    PatternContainerGroup groupOf(PatternContainer provider) {
        refresh();
        return groups.computeIfAbsent(provider, PatternContainer::getTerminalGroup);
    }

    /** The provider with this id, or {@code null} once it is gone. */
    @Nullable
    PatternContainer byId(long id) {
        if (id <= 0) {
            return null;
        }
        refresh();
        if (byId == null) {
            var providers = new HashMap<Long, PatternContainer>(found.size() * 2);
            for (var provider : found) {
                providers.put(PatternProviderIds.idOf(provider), provider);
            }
            byId = providers;
        }
        return byId.get(id);
    }

    /**
     * Like {@link #byId}, but without searching the network every tick. Good enough to show the contents of a
     * provider, not to change them.
     */
    @Nullable
    PatternContainer byIdForDisplay(long id) {
        long now = gameTime.getAsLong();
        if (displayedSince == Long.MIN_VALUE || now - displayedSince >= DISPLAY_INTERVAL_TICKS || now < displayedSince) {
            byId(id);
            displayed = byId != null ? byId : Map.of();
            displayedSince = now;
        }
        var provider = displayed.get(id);
        // Providers that were removed or are now part of another network must not be touched any more.
        return provider != null && provider.getGrid() != null && provider.getGrid() == grid.get() ? provider : byId(id);
    }

    private void refresh() {
        long now = gameTime.getAsLong();
        if (now != tick) {
            tick = now;
            found = search(grid.get());
            byId = null;
            sorted = null;
            groups.clear();
        }
    }

    private static List<PatternContainer> search(@Nullable IGrid grid) {
        if (grid == null) {
            return List.of();
        }
        var providers = new ArrayList<PatternContainer>();
        for (var machineClass : grid.getMachineClasses()) {
            if (!PatternContainer.class.isAssignableFrom(machineClass)) {
                continue;
            }
            for (var container : grid.getActiveMachines(machineClass.asSubclass(PatternContainer.class))) {
                if (container != null && container.isVisibleInTerminal()) {
                    var inventory = container.getTerminalPatternInventory();
                    if (inventory != null && inventory.size() > 0) {
                        providers.add(container);
                    }
                }
            }
        }
        return providers;
    }
}
