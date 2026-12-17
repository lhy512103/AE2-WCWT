package com.lhy.wcwt.client;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import com.lhy.wcwt.TestBootstrap;
import com.lhy.wcwt.client.ProviderListSettings.DisplayMode;
import com.lhy.wcwt.client.ProviderListSettings.SearchMode;
import com.lhy.wcwt.client.ProviderRows.GroupRow;
import com.lhy.wcwt.client.ProviderRows.SlotsRow;
import com.lhy.wcwt.network.PatternProviderListPacket.Entry;
import com.lhy.wcwt.network.PatternProviderListPacket.Location;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderRowsTest {
    /** Four rows, as in the terminal. */
    private static final int HEIGHT = 4 * ProviderRows.ROW_HEIGHT;

    /** Sticks stand for patterns that make sticks, and so on. */
    private final ProviderRows rows = new ProviderRows((pattern, query, mode) ->
            mode.searchesOutputs() && pattern.getItem().toString().contains(query));

    @BeforeAll
    static void setUp() {
        TestBootstrap.ensure();
    }

    private static Entry provider(long id, String name, int size, Item... patterns) {
        var slots = new Int2ObjectArrayMap<ItemStack>();
        for (int i = 0; i < patterns.length; i++) {
            if (patterns[i] != Items.AIR) {
                slots.put(i, new ItemStack(patterns[i]));
            }
        }
        return new Entry(id, new PatternContainerGroup(null, Component.literal(name), List.of()), size, slots,
                Location.UNKNOWN);
    }

    private void build(String search, DisplayMode mode, boolean showSlots, boolean compact) {
        rows.rebuild(search, mode, SearchMode.IN_OUT, showSlots, compact);
    }

    private List<String> names() {
        return rows.rows().stream().filter(GroupRow.class::isInstance)
                .map(row -> ProviderRows.nameOf(row.provider())).toList();
    }

    @Test
    void groupsProvidersOfTheSameNameAndSortsThem() {
        rows.setProviders(List.of(provider(1, "press", 9), provider(2, "Furnace", 9), provider(3, "press", 9)));
        build("", DisplayMode.ALL, false, false);

        assertEquals(List.of("Furnace", "press"), names());
        assertTrue(rows.rows().get(1).belongsTo(1));
        assertTrue(rows.rows().get(1).belongsTo(3));
    }

    @Test
    void splitsSlotsIntoRows() {
        rows.setProviders(List.of(provider(1, "big", 20, Items.STICK)));
        build("", DisplayMode.ALL, true, false);

        assertEquals(4, rows.rows().size());
        var last = (SlotsRow) rows.rows().get(3);
        assertEquals(List.of(18, 19), last.slots());
        assertFalse(last.isFirst());
        assertTrue(((SlotsRow) rows.rows().get(1)).isFirst());
    }

    @Test
    void oneSlotStandsForAllEmptyOnes() {
        rows.setProviders(List.of(provider(1, "a", 20, Items.STICK, Items.AIR, Items.STONE),
                provider(2, "b", 1, Items.STICK)));
        build("", DisplayMode.ALL, true, true);

        assertEquals(List.of(0, 2, ProviderRows.EMPTY_SLOTS), ((SlotsRow) rows.rows().get(1)).slots());
        assertEquals(List.of(0), ((SlotsRow) rows.rows().get(3)).slots());
    }

    @Test
    void displayModesLeaveProvidersOut() {
        rows.setProviders(List.of(provider(1, "empty", 1), provider(2, "full", 1, Items.STICK),
                provider(3, "half", 2, Items.STICK)));
        build("", DisplayMode.NOT_FULL, true, false);
        assertEquals(List.of("empty", "half"), names());
        build("", DisplayMode.WITH_PATTERNS, true, false);
        assertEquals(List.of("full", "half"), names());
    }

    @Test
    void searchFindsNamesAndPatterns() {
        rows.setProviders(List.of(provider(1, "Stick maker", 9, Items.STONE), provider(2, "press", 9, Items.STONE, Items.STICK),
                provider(3, "furnace", 9, Items.STONE)));
        build(" STICK ", DisplayMode.ALL, true, false);

        assertEquals(List.of("press", "Stick maker"), names());
        assertTrue(rows.isMatch(2, 1));
        assertFalse(rows.isMatch(2, 0));
        assertFalse(rows.isMatch(1, 0));

        rows.rebuild("stick", DisplayMode.ALL, SearchMode.IN, true, false);
        assertEquals(List.of("Stick maker"), names());
        assertFalse(rows.isMatch(2, 1));
    }

    @Test
    void everyRowCanBeScrolledTo() {
        rows.setProviders(IntStream.range(1, 8).mapToObj(id -> provider(id, "provider " + id, 9)).toList());
        build("", DisplayMode.ALL, false, false);

        assertEquals(3, rows.maxScroll(HEIGHT));
        assertEquals(4, rows.visible(0, HEIGHT).size());
        assertEquals(rows.rows().getLast(), rows.visible(3, HEIGHT).getLast());
        assertEquals(1, rows.visible(6, HEIGHT).size());
        assertEquals(List.of(), rows.visible(9, HEIGHT));

        rows.setProviders(List.of(provider(1, "only", 9)));
        build("", DisplayMode.ALL, false, false);
        assertEquals(0, rows.maxScroll(HEIGHT));
    }

    @Test
    void aRowOfSlotsMayLoseItsLowestLine() {
        rows.setProviders(List.of(provider(1, "a", 27), provider(2, "b", 9)));
        build("", DisplayMode.ALL, true, false);

        // Name, slots, slots, slots, name, slots
        assertEquals(4, rows.visible(0, HEIGHT - 1).size());
        assertEquals(3, rows.visible(1, HEIGHT - 1).size());
    }

    @Test
    void findsTheRowOfASlot() {
        rows.setProviders(List.of(provider(1, "a", 9), provider(2, "b", 18, Items.STICK)));
        build("", DisplayMode.ALL, true, false);

        assertEquals(4, rows.indexOf(2, 10));
        assertEquals(2, rows.indexOf(2, -1));
        assertEquals(-1, rows.indexOf(3, 0));

        build("", DisplayMode.ALL, true, true);
        assertEquals(2, rows.indexOf(2, 10));
    }
}
