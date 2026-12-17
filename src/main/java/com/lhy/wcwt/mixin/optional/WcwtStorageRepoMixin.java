package com.lhy.wcwt.mixin.optional;

import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.stacks.AEKey;
import appeng.client.gui.me.common.PinnedKeys;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.widgets.ISortSource;
import appeng.menu.me.common.GridInventoryEntry;
import com.google.common.collect.BiMap;
import com.lhy.wcwt.client.WcwtFavorites;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.compat.NeoEcoStorageSort;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(value = Repo.class, remap = false)
public abstract class WcwtStorageRepoMixin {
    @Shadow @Final private BiMap<Long, GridInventoryEntry> entries;
    @Shadow @Final private ArrayList<GridInventoryEntry> view;
    @Shadow @Final private ArrayList<GridInventoryEntry> pinnedRow;
    @Shadow @Final private ISortSource sortSrc;

    @Shadow
    private void handleUpdate(GridInventoryEntry entry) {
        throw new AssertionError();
    }

    @Shadow
    private Comparator<? super GridInventoryEntry> getComparator(SortOrder sortOrder, SortDir sortDir) {
        throw new AssertionError();
    }

    @Unique private static final int WCWT_HIDDEN = -1;
    @Unique private Long2IntOpenHashMap wcwt$positions;
    @Unique private Map<AEKey, Instant> wcwt$viewPins = Map.of();
    @Unique private int wcwt$viewRowSize;

    @Inject(method = {"updateView", "clear"}, at = @At("RETURN"), remap = false)
    private void wcwt$invalidateViewPositions(CallbackInfo ci) {
        if (sortSrc instanceof WirelessComprehensiveWorkTerminalScreen) {
            // The update listener has already applied the favorite order.
            wcwt$positions = null;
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
    private void wcwt$applyQuantityUpdates(boolean fullUpdate, List<GridInventoryEntry> changes, CallbackInfo ci) {
        Repo repo = (Repo) (Object) this;
        if (fullUpdate || !(sortSrc instanceof WirelessComprehensiveWorkTerminalScreen)
                || repo.isPaused() || !repo.isEnabled() || repo.getRowSize() != wcwt$viewRowSize
                || !wcwt$viewPins.equals(wcwt$currentPins())) {
            return;
        }
        for (var change : changes) {
            var previous = entries.get(change.getSerial());
            if (previous == null || change.getWhat() != null || !change.isMeaningful()
                    || change.isCraftable() != previous.isCraftable()
                    || (change.getStoredAmount() == 0) != (previous.getStoredAmount() == 0)) {
                return;
            }
        }

        if (wcwt$positions == null) {
            var positions = new Long2IntOpenHashMap(view.size() + pinnedRow.size());
            positions.defaultReturnValue(WCWT_HIDDEN);
            for (int i = 0; i < view.size(); i++) {
                positions.put(view.get(i).getSerial(), i);
            }
            for (int i = 0; i < pinnedRow.size(); i++) {
                positions.put(pinnedRow.get(i).getSerial(), -i - 2);
            }
            wcwt$positions = positions;
        }

        // Keep AE2's canonical entries and ingredient lookup in sync with the displayed rows.
        for (var change : changes) {
            handleUpdate(change);
        }
        Comparator<GridInventoryEntry> amountOrder = null;
        boolean resort = false;
        if (sortSrc.getSortBy() == SortOrder.AMOUNT) {
            amountOrder = wcwt$visibleAmountOrder();
            resort = !wcwt$keepsAmountOrder(changes, amountOrder);
        }
        for (var change : changes) {
            int index = wcwt$positions.get(change.getSerial());
            if (index >= 0) {
                view.set(index, entries.get(change.getSerial()));
            } else if (index < WCWT_HIDDEN) {
                pinnedRow.set(-index - 2, entries.get(change.getSerial()));
            }
        }
        if (resort) {
            // TimSort can reuse the already ordered runs; filters and the pinned row are still valid.
            view.sort(amountOrder);
            if (wcwt$hasAmountTies(changes, amountOrder)) {
                // AE2 breaks ties in canonical entry order, which can differ from the old amount order.
                repo.updateView();
            }
            wcwt$positions = null;
        }
        ci.cancel();
    }

    @Unique
    private Comparator<GridInventoryEntry> wcwt$visibleAmountOrder() {
        // This is also the comparator overridden by ECO for counts larger than a long.
        var direction = sortSrc.getSortDir();
        var comparator = wcwt$amountComparator(SortOrder.AMOUNT, direction,
                getComparator(SortOrder.AMOUNT, direction));
        if (WcwtFavorites.isEnabled() && !WcwtFavorites.isEmpty()) {
            return Comparator.<GridInventoryEntry, Boolean>comparing(entry -> !WcwtFavorites.isFavorited(entry.getWhat()))
                    .thenComparing(comparator);
        }
        return comparator::compare;
    }

    @Unique
    private boolean wcwt$keepsAmountOrder(List<GridInventoryEntry> changes,
            Comparator<GridInventoryEntry> comparator) {
        for (var change : changes) {
            int index = wcwt$positions.get(change.getSerial());
            if (index < 0) {
                continue;
            }
            var updated = entries.get(change.getSerial());
            if (comparator.compare(view.get(index), updated) == 0) {
                continue;
            }
            // Ties may require AE2's original stable order, so rebuild when a quantity enters one.
            if (index > 0 && comparator.compare(entries.get(view.get(index - 1).getSerial()), updated) >= 0) {
                return false;
            }
            if (index + 1 < view.size()
                    && comparator.compare(updated, entries.get(view.get(index + 1).getSerial())) >= 0) {
                return false;
            }
        }
        return true;
    }

    @Unique
    private boolean wcwt$hasAmountTies(List<GridInventoryEntry> changes, Comparator<GridInventoryEntry> comparator) {
        for (var change : changes) {
            if (wcwt$positions.get(change.getSerial()) < 0) {
                continue;
            }
            var entry = entries.get(change.getSerial());
            int index = Collections.binarySearch(view, entry, comparator);
            if ((index > 0 && comparator.compare(view.get(index - 1), entry) == 0)
                    || (index + 1 < view.size() && comparator.compare(view.get(index + 1), entry) == 0)) {
                return true;
            }
        }
        return false;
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
