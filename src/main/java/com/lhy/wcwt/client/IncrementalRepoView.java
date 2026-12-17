package com.lhy.wcwt.client;

import appeng.menu.me.common.GridInventoryEntry;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Keeps the sorted item list of a terminal up to date by moving only the entries that changed.
 * The result is the same as sorting everything again: entries that compare as equal stay in the order in which the
 * server introduced them.
 */
public final class IncrementalRepoView {
    private static final int NONE = -1;

    private final List<GridInventoryEntry> view;
    /** Where an entry is in the view, by serial. */
    private final Long2IntOpenHashMap positions;
    /** The order in which the server introduced the entries, by serial. */
    private final Long2IntOpenHashMap ranks;
    private int nextRank;

    /**
     * @param view           the sorted list, which nobody else may change as long as this is used
     * @param serialsInOrder all entries of the repository, in the order of their introduction
     */
    public IncrementalRepoView(List<GridInventoryEntry> view, Collection<Long> serialsInOrder) {
        this.view = view;
        positions = new Long2IntOpenHashMap(view.size());
        positions.defaultReturnValue(NONE);
        for (int i = 0; i < view.size(); i++) {
            positions.put(view.get(i).getSerial(), i);
        }
        ranks = new Long2IntOpenHashMap(serialsInOrder.size());
        for (long serial : serialsInOrder) {
            addRank(serial);
        }
    }

    private void addRank(long serial) {
        ranks.putIfAbsent(serial, nextRank);
        nextRank++;
    }

    public boolean isShown(long serial) {
        return positions.get(serial) != NONE;
    }

    /**
     * @param changed      serials of all entries that were added, removed or changed, new ones in the order of their
     *                     introduction
     * @param visible      the changed entries that belong in the view now
     * @param order        the order of the view
     * @param staysInPlace whether the order ignores everything that can change about an entry that is already shown
     */
    public void update(Collection<Long> changed, List<GridInventoryEntry> visible,
                       Comparator<? super GridInventoryEntry> order, boolean staysInPlace) {
        for (long serial : changed) {
            addRank(serial);
        }
        var gone = new LongOpenHashSet(changed);
        var removed = new IntArrayList();
        var inserted = new ArrayList<GridInventoryEntry>();
        for (var entry : visible) {
            gone.remove(entry.getSerial());
            int position = positions.get(entry.getSerial());
            if (position != NONE && staysInPlace) {
                view.set(position, entry);
                continue;
            }
            if (position != NONE) {
                removed.add(position);
            }
            inserted.add(entry);
        }
        for (long serial : gone) {
            int position = positions.remove(serial);
            if (position != NONE) {
                removed.add(position);
            }
        }
        if (removed.isEmpty() && inserted.isEmpty()) {
            return;
        }
        removed.sort(null);
        Comparator<GridInventoryEntry> total = order::compare;
        total = total.thenComparingInt(entry -> ranks.get(entry.getSerial()));
        inserted.sort(total);
        merge(removed, inserted, total);
    }

    private void merge(IntArrayList removed, List<GridInventoryEntry> inserted, Comparator<GridInventoryEntry> order) {
        int oldSize = view.size();
        var kept = new ArrayList<GridInventoryEntry>(oldSize);
        int from = 0;
        for (int i = 0; i < removed.size(); i++) {
            kept.addAll(view.subList(from, removed.getInt(i)));
            from = removed.getInt(i) + 1;
        }
        kept.addAll(view.subList(from, oldSize));

        var result = new ArrayList<GridInventoryEntry>(kept.size() + inserted.size());
        int firstMoved = removed.isEmpty() ? Integer.MAX_VALUE : removed.getInt(0);
        int lastMoved = removed.isEmpty() ? -1 : removed.getInt(removed.size() - 1);
        from = 0;
        for (var entry : inserted) {
            int index = insertionIndex(kept, from, entry, order);
            result.addAll(kept.subList(from, index));
            firstMoved = Math.min(firstMoved, result.size());
            lastMoved = Math.max(lastMoved, result.size());
            result.add(entry);
            from = index;
        }
        result.addAll(kept.subList(from, kept.size()));

        if (result.size() != oldSize) {
            lastMoved = result.size() - 1;
        }
        for (int i = firstMoved; i <= lastMoved; i++) {
            positions.put(result.get(i).getSerial(), i);
        }
        view.clear();
        view.addAll(result);
    }

    private static int insertionIndex(List<GridInventoryEntry> sorted, int from, GridInventoryEntry entry,
                                      Comparator<GridInventoryEntry> order) {
        int low = from;
        int high = sorted.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (order.compare(sorted.get(middle), entry) <= 0) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }
}
