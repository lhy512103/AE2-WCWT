package com.lhy.wcwt.client.gui.panels;

import net.minecraft.client.renderer.Rect2i;

/** Three rows of the filter of a storage cell, with a scrollbar for the others. */
final class FilterGrid {
    static final int COLUMNS = 6;
    static final int ROWS = 3;
    static final int SLOT_SIZE = 18;

    @FunctionalInterface
    interface SlotConsumer {
        void accept(int slot, int x, int y);
    }

    private final PanelScrollbar scrollbar;
    private int x;
    private int y;
    private int size;

    FilterGrid(int scrollbarHeight) {
        scrollbar = new PanelScrollbar(scrollbarHeight);
    }

    PanelScrollbar scrollbar() {
        return scrollbar;
    }

    /** The first slot is at this position of the window. */
    void place(int x, int y) {
        this.x = x;
        this.y = y;
    }

    void setSize(int size) {
        this.size = size;
        scrollbar.setRange(0, Math.max(0, Math.ceilDiv(size, COLUMNS) - ROWS), 1);
    }

    /** Whether the cell has this slot. */
    boolean has(int slot) {
        return slot >= 0 && slot < size;
    }

    /** Visits all visible slots, also those that the cell does not have. */
    void forEachVisible(SlotConsumer consumer) {
        int first = scrollbar.getCurrentScroll() * COLUMNS;
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            consumer.accept(first + i, x + i % COLUMNS * SLOT_SIZE, y + i / COLUMNS * SLOT_SIZE);
        }
    }

    /** Returns -1 outside of the grid. The cell may not have the slot. */
    int slotAt(double mouseX, double mouseY) {
        if (!new Rect2i(x, y, COLUMNS * SLOT_SIZE, ROWS * SLOT_SIZE).contains((int) mouseX, (int) mouseY)) {
            return -1;
        }
        int column = ((int) mouseX - x) / SLOT_SIZE;
        int row = ((int) mouseY - y) / SLOT_SIZE;
        return (scrollbar.getCurrentScroll() + row) * COLUMNS + column;
    }
}
