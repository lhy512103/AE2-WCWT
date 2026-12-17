package com.lhy.wcwt.helpers;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import com.google.common.collect.ImmutableSet;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Network storage as seen by one open terminal.
 * <p>
 * The network is scanned at most once every {@link #REFRESH_INTERVAL_TICKS}, or right after this terminal moved
 * something itself. Scans update one long-lived snapshot in place and remember which keys changed, so AE2's terminal
 * sync can reuse both instead of copying and comparing the whole network every tick. See {@code WcwtStorageMenuMixin}.
 */
public final class TerminalStorage implements MEStorage {
    private static final long REFRESH_INTERVAL_TICKS = Math.max(0L, Long.getLong("wcwt.storageCacheTicks", 5L));

    private final MEStorage network;
    private final Supplier<@Nullable KeyCounter> sharedScan;
    private final LongSupplier gameTime;

    /** Never contains zero amounts. */
    private final KeyCounter snapshot = new KeyCounter();
    /** Kept between scans because {@link KeyCounter#clear()} retains the capacity of its maps. */
    private final KeyCounter scan = new KeyCounter();
    /** Keys whose amount in {@link #snapshot} changed since the last {@link #takeChanges()}. */
    private Set<AEKey> changes = new HashSet<>();
    private long lastScan;
    private boolean neverScanned = true;
    /** Set when this terminal moved something, which neither the snapshot nor a shared scan may contain yet. */
    private boolean modified;

    private ImmutableSet<AEKey> craftables = ImmutableSet.of();
    private long lastCraftablesUpdate;
    private boolean craftablesKnown;

    /**
     * @param sharedScan supplies the network's inventory if something else already collected it recently
     */
    public TerminalStorage(MEStorage network, Supplier<@Nullable KeyCounter> sharedScan, LongSupplier gameTime) {
        this.network = network;
        this.sharedScan = sharedScan;
        this.gameTime = gameTime;
    }

    /**
     * The terminal's own snapshot. It is updated in place, so callers that keep it must not expect it to stay the same
     * and nobody may modify it.
     */
    public KeyCounter liveStacks() {
        long now = gameTime.getAsLong();
        if (neverScanned || modified || isDue(now, lastScan)) {
            var shared = modified ? null : sharedScan.get();
            update(shared != null ? shared : scanNetwork());
            lastScan = now;
            neverScanned = false;
            modified = false;
        }
        return snapshot;
    }

    public boolean isSnapshot(KeyCounter counter) {
        return counter == snapshot;
    }

    /** Returns the keys that changed in {@link #liveStacks()} since the last call. */
    public Set<AEKey> takeChanges() {
        if (changes.isEmpty()) {
            return Set.of();
        }
        var taken = changes;
        changes = new HashSet<>();
        return taken;
    }

    /**
     * Returns the same set for as long as the craftable keys stay the same. {@code lookup} is as expensive as a storage
     * scan on networks with many patterns, so it runs on the same schedule.
     */
    public ImmutableSet<AEKey> craftables(Supplier<Set<AEKey>> lookup) {
        long now = gameTime.getAsLong();
        if (!craftablesKnown || isDue(now, lastCraftablesUpdate)) {
            var current = lookup.get();
            if (!craftables.equals(current)) {
                craftables = ImmutableSet.copyOf(current);
            }
            lastCraftablesUpdate = now;
            craftablesKnown = true;
        }
        return craftables;
    }

    private static boolean isDue(long now, long last) {
        // Game time can jump backwards through commands.
        return now < last || now - last > REFRESH_INTERVAL_TICKS || REFRESH_INTERVAL_TICKS == 0;
    }

    private KeyCounter scanNetwork() {
        scan.clear();
        network.getAvailableStacks(scan);
        scan.removeEmptySubmaps();
        return scan;
    }

    private void update(KeyCounter current) {
        int present = 0;
        for (var entry : current) {
            long amount = entry.getLongValue();
            if (amount == 0) {
                continue;
            }
            present++;
            var key = entry.getKey();
            if (snapshot.get(key) != amount) {
                snapshot.set(key, amount);
                changes.add(key);
            }
        }
        if (snapshot.size() == present) {
            return;
        }
        List<AEKey> removed = new ArrayList<>();
        for (var entry : snapshot) {
            if (current.get(entry.getKey()) == 0) {
                removed.add(entry.getKey());
            }
        }
        for (var key : removed) {
            snapshot.remove(key);
            changes.add(key);
        }
    }

    @Override
    public KeyCounter getAvailableStacks() {
        var copy = new KeyCounter();
        copy.addAll(liveStacks());
        return copy;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        out.addAll(liveStacks());
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        return network.isPreferredStorageFor(what, source);
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        long inserted = network.insert(what, amount, mode, source);
        if (mode == Actionable.MODULATE && inserted != 0) {
            modified = true;
        }
        return inserted;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        long extracted = network.extract(what, amount, mode, source);
        if (mode == Actionable.MODULATE && extracted != 0) {
            modified = true;
        }
        return extracted;
    }

    @Override
    public Component getDescription() {
        return network.getDescription();
    }
}
