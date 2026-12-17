package com.lhy.wcwt.client;

import appeng.api.stacks.AEItemKey;
import appeng.menu.me.common.GridInventoryEntry;
import com.google.common.collect.HashBiMap;
import com.lhy.wcwt.TestBootstrap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IncrementalRepoViewTest {
    private static final Comparator<GridInventoryEntry> BY_NAME =
            Comparator.comparing(entry -> entry.getWhat().getDisplayName().getString());
    private static final Comparator<GridInventoryEntry> BY_AMOUNT =
            Comparator.comparingLong(GridInventoryEntry::getStoredAmount).reversed();

    /** The entries as AE2 keeps them, with a list that shows what is stored. */
    private static final class Fixture {
        private final HashBiMap<Long, GridInventoryEntry> entries = HashBiMap.create();
        private final List<GridInventoryEntry> view = new ArrayList<>();
        private final Comparator<GridInventoryEntry> order;
        private IncrementalRepoView incremental;
        private long nextSerial;

        private Fixture(Comparator<GridInventoryEntry> order) {
            this.order = order;
        }

        private List<GridInventoryEntry> sortedFromScratch() {
            var sorted = new ArrayList<>(entries.values().stream().filter(Fixture::isShown).toList());
            sorted.sort(order);
            return sorted;
        }

        private static boolean isShown(GridInventoryEntry entry) {
            return entry.getStoredAmount() > 0;
        }

        private void rebuild() {
            view.clear();
            view.addAll(sortedFromScratch());
            incremental = new IncrementalRepoView(view, entries.keySet());
        }

        private GridInventoryEntry entry(Random random, long serial, AEItemKey what) {
            // Few different names and amounts, so that many entries compare as equal.
            return new GridInventoryEntry(serial, what, random.nextInt(8), 0, true);
        }

        private AEItemKey key(Random random) {
            var stack = new ItemStack(Items.STONE);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Name " + random.nextInt(40)));
            stack.set(DataComponents.REPAIR_COST, (int) nextSerial);
            return AEItemKey.of(stack);
        }

        private void change(Random random, int count) {
            var changed = new LinkedHashSet<Long>();
            for (int i = 0; i < count; i++) {
                int action = random.nextInt(10);
                if (action < 2 || entries.isEmpty()) {
                    long serial = ++nextSerial;
                    entries.put(serial, entry(random, serial, key(random)));
                    changed.add(serial);
                    continue;
                }
                var serials = new ArrayList<>(entries.keySet());
                long serial = serials.get(random.nextInt(serials.size()));
                if (changed.contains(serial)) {
                    continue;
                }
                changed.add(serial);
                if (action == 2) {
                    entries.remove(serial);
                } else {
                    entries.put(serial, entry(random, serial, (AEItemKey) entries.get(serial).getWhat()));
                }
            }
            var visible = new ArrayList<GridInventoryEntry>();
            for (long serial : changed) {
                var entry = entries.get(serial);
                if (entry != null && isShown(entry)) {
                    visible.add(entry);
                }
            }
            incremental.update(changed, visible, order, order == BY_NAME);
        }
    }

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void staysEqualToAFreshlySortedList(boolean byName) {
        for (int seed = 0; seed < 20; seed++) {
            var random = new Random(seed);
            var fixture = new Fixture(byName ? BY_NAME : BY_AMOUNT);
            fixture.rebuild();
            fixture.change(random, 60);
            for (int step = 0; step < 200; step++) {
                fixture.change(random, random.nextInt(12));
                assertEquals(fixture.sortedFromScratch(), fixture.view, "seed " + seed + ", step " + step);
                for (var entry : fixture.entries.values()) {
                    assertEquals(Fixture.isShown(entry), fixture.incremental.isShown(entry.getSerial()));
                }
            }
        }
    }
}
