package com.lhy.wcwt.mixin.optional;

import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.stacks.AEKey;
import appeng.client.gui.me.common.PinnedKeys;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.widgets.ISortSource;
import appeng.menu.me.common.GridInventoryEntry;
import com.google.common.collect.BiMap;
import com.lhy.wcwt.client.IncrementalRepoView;
import com.lhy.wcwt.client.RepoChanges;
import com.lhy.wcwt.client.WcwtFavorites;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.compat.NeoEcoStorageSort;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AE2 filters and sorts the whole item list again for every update from the server, which is every tick in a busy
 * network. In the terminal of this mod only the changed entries are moved.
 */
@Mixin(value = Repo.class, remap = false)
public abstract class WcwtStorageRepoMixin implements RepoChanges {
    @Shadow @Final private BiMap<Long, GridInventoryEntry> entries;
    @Shadow @Final private ArrayList<GridInventoryEntry> view;
    @Shadow @Final private ArrayList<GridInventoryEntry> pinnedRow;
    @Shadow @Final private ISortSource sortSrc;
    @Shadow private Runnable updateViewListener;

    @Shadow
    private void handleUpdate(GridInventoryEntry entry) {
        throw new AssertionError();
    }

    @Shadow
    private void addEntriesToView(Collection<GridInventoryEntry> entries) {
        throw new AssertionError();
    }

    @Shadow
    private Comparator<? super GridInventoryEntry> getComparator(SortOrder sortOrder, SortDir sortDir) {
        throw new AssertionError();
    }

    @Unique private IncrementalRepoView wcwt$incrementalView;
    @Unique private Map<AEKey, Instant> wcwt$viewPins = Map.of();
    @Unique private int wcwt$viewRowSize;
    @Unique private long wcwt$version;

    @Override
    public long wcwt$contentVersion() {
        return wcwt$version;
    }

    @Inject(method = {"updateView", "clear"}, at = @At("RETURN"), remap = false)
    private void wcwt$viewWasRebuilt(CallbackInfo ci) {
        wcwt$version++;
        if (sortSrc instanceof WirelessComprehensiveWorkTerminalScreen) {
            // The update listener has already applied the favorite order.
            wcwt$incrementalView = null;
            wcwt$viewPins = wcwt$currentPins();
            wcwt$viewRowSize = ((Repo) (Object) this).getRowSize();
        }
    }

    @Unique
    private static Map<AEKey, Instant> wcwt$currentPins() {
        if (PinnedKeys.isEmpty()) {
            return Map.of();
        }
        var pins = new HashMap<AEKey, Instant>();
        for (var key : PinnedKeys.getPinnedKeys()) {
            pins.put(key, PinnedKeys.getPinInfo(key).since);
        }
        return pins;
    }

    @WrapOperation(method = "updateView", at = @At(value = "INVOKE",
            target = "Lappeng/client/gui/me/common/Repo;getComparator(Lappeng/api/config/SortOrder;Lappeng/api/config/SortDir;)Ljava/util/Comparator;"))
    private Comparator<? super GridInventoryEntry> wcwt$amountComparatorForRebuild(Repo repo, SortOrder order,
            SortDir direction, Operation<Comparator<? super GridInventoryEntry>> original) {
        return wcwt$amountComparator(order, direction, original.call(repo, order, direction));
    }

    @Inject(method = "handleUpdate(ZLjava/util/List;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void wcwt$moveChangedEntries(boolean fullUpdate, List<GridInventoryEntry> changes, CallbackInfo ci) {
        wcwt$version++;
        Repo repo = (Repo) (Object) this;
        if (fullUpdate || !(sortSrc instanceof WirelessComprehensiveWorkTerminalScreen)
                || repo.isPaused() || !repo.isEnabled() || repo.getRowSize() != wcwt$viewRowSize
                // Sorting everything is cheaper when most of it changes.
                || changes.size() > 64 + view.size() / 4
                || !wcwt$viewPins.equals(wcwt$currentPins())) {
            return;
        }
        boolean onlyAmounts = true;
        for (var change : changes) {
            var previous = entries.get(change.getSerial());
            if (previous == null && change.getWhat() == null) {
                return;
            }
            onlyAmounts &= previous != null && change.getWhat() == null && change.isMeaningful()
                    && change.isCraftable() == previous.isCraftable()
                    && (change.getStoredAmount() == 0) == (previous.getStoredAmount() == 0);
        }
        if (!onlyAmounts && !wcwt$viewPins.isEmpty()) {
            return;
        }

        if (wcwt$incrementalView == null) {
            wcwt$incrementalView = new IncrementalRepoView(view, entries.keySet());
        }
        var changed = new ArrayList<Long>(changes.size());
        for (var change : changes) {
            // Keeps AE2's own entries and ingredient lookup in sync with the displayed rows.
            handleUpdate(change);
            changed.add(change.getSerial());
        }
        var visible = onlyAmounts ? wcwt$stillVisible(changed) : wcwt$filter(changed);
        var sortOrder = sortSrc.getSortBy();
        wcwt$incrementalView.update(changed, visible, wcwt$viewOrder(sortOrder),
                sortOrder == SortOrder.NAME || sortOrder == SortOrder.MOD);
        if (onlyAmounts) {
            wcwt$updatePinnedRow();
        } else if (updateViewListener != null) {
            updateViewListener.run();
        }
        ci.cancel();
    }

    /** Amounts that change do not show or hide anything, as long as they do not change from or to zero. */
    @Unique
    private List<GridInventoryEntry> wcwt$stillVisible(List<Long> changed) {
        var visible = new ArrayList<GridInventoryEntry>(changed.size());
        for (var serial : changed) {
            if (wcwt$incrementalView.isShown(serial)) {
                visible.add(entries.get(serial));
            }
        }
        return visible;
    }

    /** Lets AE2 apply its filters, which other mods may have extended. It appends what passes to the view. */
    @Unique
    private List<GridInventoryEntry> wcwt$filter(List<Long> changed) {
        var present = new ArrayList<GridInventoryEntry>(changed.size());
        for (var serial : changed) {
            var entry = entries.get(serial);
            if (entry != null) {
                present.add(entry);
            }
        }
        int size = view.size();
        addEntriesToView(present);
        var added = view.subList(size, view.size());
        var visible = new ArrayList<>(added);
        added.clear();
        return visible;
    }

    @Unique
    private void wcwt$updatePinnedRow() {
        for (int i = 0; i < pinnedRow.size(); i++) {
            var current = entries.get(pinnedRow.get(i).getSerial());
            if (current != null) {
                pinnedRow.set(i, current);
            }
        }
    }

    @Unique
    private Comparator<? super GridInventoryEntry> wcwt$viewOrder(SortOrder sortOrder) {
        var direction = sortSrc.getSortDir();
        // This is also the comparator overridden by ECO for counts larger than a long.
        var comparator = wcwt$amountComparator(sortOrder, direction, getComparator(sortOrder, direction));
        if (WcwtFavorites.isEnabled() && !WcwtFavorites.isEmpty()) {
            return Comparator.<GridInventoryEntry, Boolean>comparing(entry -> !WcwtFavorites.isFavorited(entry.getWhat()))
                    .thenComparing(comparator);
        }
        return comparator;
    }

    @Unique
    private Comparator<? super GridInventoryEntry> wcwt$amountComparator(SortOrder order, SortDir direction,
            Comparator<? super GridInventoryEntry> original) {
        if (order == SortOrder.AMOUNT && sortSrc instanceof WirelessComprehensiveWorkTerminalScreen screen
                && NeoEcoStorageSort.isAvailable()) {
            return NeoEcoStorageSort.comparingAmounts(screen.getMenu().containerId, direction, original);
        }
        return original;
    }
}
