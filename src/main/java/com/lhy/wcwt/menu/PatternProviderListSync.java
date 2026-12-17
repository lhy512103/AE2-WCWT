package com.lhy.wcwt.menu;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.parts.AEBasePart;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderListPacket.Location;
import com.lhy.wcwt.util.PatternProviderIds;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Remembers which pattern providers a player has been sent, so that only the changed ones are sent again. A large
 * network has thousands of patterns, and every uploaded pattern changes one of them.
 */
final class PatternProviderListSync {
    /** More providers than this in one list is not a real network; entries past it are dropped with a warning. */
    private static final int MAX_PROVIDERS = 4096;
    private static final AtomicBoolean TOTAL_LIMIT_WARNED = new AtomicBoolean();

    private record SentStack(Item item, int count, DataComponentPatch components) {
        SentStack(ItemStack stack) {
            this(stack.getItem(), stack.getCount(), stack.getComponentsPatch());
        }

        boolean matches(ItemStack stack) {
            return stack.getItem() == item && stack.getCount() == count
                    && stack.getComponentsPatch().equals(components);
        }
    }

    private record SentProvider(PatternContainerGroup group, int inventorySize, Location location,
                                Int2ObjectMap<SentStack> slots) {
    }

    private Map<Long, SentProvider> sent = new HashMap<>();
    private List<Long> sentOrder = List.of();
    private boolean complete;

    /** The next packet will contain everything. */
    void reset() {
        sent = new HashMap<>();
        sentOrder = List.of();
        complete = false;
    }

    /** Returns what changed since the last call, or null if nothing did. */
    @Nullable
    PatternProviderListPacket update(NetworkPatternProviders providers) {
        int perProviderLimit = WcwtServerConfig.maxSyncedSlotsPerProvider();
        // The whole packet has to fit Minecraft's size limit; the per-provider limit alone does not bound it.
        int remaining = WcwtServerConfig.maxSyncedSlotsTotal();
        var now = new HashMap<Long, SentProvider>();
        var order = new ArrayList<Long>();
        var changed = new ArrayList<PatternProviderListPacket.Entry>();
        var sorted = providers.sorted();
        for (var provider : sorted) {
            if (order.size() >= MAX_PROVIDERS) {
                break;
            }
            var inventory = provider.getTerminalPatternInventory();
            var group = providers.groupOf(provider);
            if (inventory == null || group == null) {
                continue;
            }
            long id = PatternProviderIds.idOf(provider);
            int limit = Math.min(perProviderLimit, remaining);
            var before = sent.get(id);
            var location = locationOf(provider);
            if (before == null || before.inventorySize != inventory.size() || !before.group.equals(group)
                    || !before.location.equals(location) || !hasSameStacks(provider, before.slots, limit)) {
                var entry = createEntry(id, provider, group, location, limit, perProviderLimit);
                changed.add(entry);
                var slots = new Int2ObjectArrayMap<SentStack>(entry.slots().size());
                entry.slots().forEach((slot, stack) -> slots.put((int) slot, new SentStack(stack)));
                before = new SentProvider(group, inventory.size(), location, slots);
            }
            now.put(id, before);
            order.add(id);
            remaining -= before.slots.size();
        }
        if ((remaining <= 0 || order.size() >= MAX_PROVIDERS) && TOTAL_LIMIT_WARNED.compareAndSet(false, true)) {
            WcwtMod.LOGGER.warn("A pattern provider list hit the sync limit ({} of {} providers, at most {} patterns "
                    + "synced, configurable via maxSyncedSlotsTotal); patterns beyond it are not shown in the terminal",
                    order.size(), sorted.size(), WcwtServerConfig.maxSyncedSlotsTotal());
        }

        boolean sameOrder = order.equals(sentOrder);
        boolean wasComplete = complete;
        sent = now;
        sentOrder = order;
        complete = true;
        if (!wasComplete || order.isEmpty() && !sameOrder) {
            return new PatternProviderListPacket(true, List.of(), changed, "");
        }
        return sameOrder && changed.isEmpty() ? null
                : new PatternProviderListPacket(false, sameOrder ? List.of() : order, changed, "");
    }

    /** Compares the first {@code limit} patterns, which are the ones that are sent. */
    private static boolean hasSameStacks(PatternContainer provider, Int2ObjectMap<SentStack> before, int limit) {
        var inventory = provider.getTerminalPatternInventory();
        int seen = 0;
        for (int slot = 0; slot < inventory.size() && seen < limit && slot <= Short.MAX_VALUE; slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                seen++;
                var sent = before.get(slot);
                if (sent == null || !sent.matches(stack)) {
                    return false;
                }
            }
        }
        return seen == before.size();
    }

    private static PatternProviderListPacket.Entry createEntry(long id, PatternContainer provider,
            PatternContainerGroup group, Location location, int limit, int perProviderLimit) {
        var inventory = provider.getTerminalPatternInventory();
        var slots = new Int2ObjectArrayMap<ItemStack>();
        int hidden = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            // The packet cannot carry more, and a packet that fails to encode disconnects the player.
            if (slots.size() < limit && slot <= Short.MAX_VALUE) {
                slots.put(slot, stack.copy());
            } else {
                hidden++;
            }
        }
        if (hidden > 0 && limit == perProviderLimit) {
            WcwtMod.LOGGER.warn("Pattern provider '{}' has too many patterns to sync; {} are not shown in the terminal "
                    + "(limit {} per provider, configurable via maxSyncedSlotsPerProvider)",
                    group.name().getString(), hidden, perProviderLimit);
        }
        return new PatternProviderListPacket.Entry(id, group, inventory.size(), slots, location);
    }

    private static Location locationOf(PatternContainer container) {
        if (container instanceof PatternProviderLogicHost host) {
            var blockEntity = host.getBlockEntity();
            if (blockEntity != null && blockEntity.getLevel() != null) {
                var targets = host.getTargets();
                return new Location(blockEntity.getBlockPos(), blockEntity.getLevel().dimension(),
                        targets != null && targets.size() == 1 ? targets.iterator().next() : null);
            }
        }
        if (container instanceof BlockEntity blockEntity && blockEntity.getLevel() != null) {
            return new Location(blockEntity.getBlockPos(), blockEntity.getLevel().dimension(), null);
        }
        if (container instanceof AEBasePart part && part.getLevel() != null) {
            return new Location(part.getBlockEntity().getBlockPos(), part.getLevel().dimension(), part.getSide());
        }
        return Location.UNKNOWN;
    }
}
