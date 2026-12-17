package com.lhy.wcwt.client.gui.panels;

import appeng.api.config.CopyMode;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.client.gui.Icon;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.WcwtTextureBatch;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.widgets.BulkCompressionCutoffButton;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.CellConfigSetPacket;
import com.lhy.wcwt.network.CellWorkbenchActionPacket;
import com.lhy.wcwt.network.CellWorkbenchActionPacket.Action;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Edits the filter of the storage cell in the advanced coding panel. */
final class CellWorkbenchView {
    private static final int GRID_LEFT = 4;
    private static final int GRID_TOP = 126;
    private static final int GRID_HEIGHT = FilterGrid.ROWS * FilterGrid.SLOT_SIZE;
    private static final int SCROLLBAR_LEFT = 118;
    private static final int SCROLLBAR_HEIGHT = 52;
    private static final int BUTTON_TOP = 112;
    private static final int BUTTON_SIZE = 12;
    private static final int PARTITION_LEFT = 58;
    private static final int CLEAR_LEFT = 71;
    private static final int COPY_MODE_LEFT = 84;
    private static final int COMPRESSION_LEFT = 98;
    private static final int HOVERED_SLOT_COLOR = 0x66FFFFFF;

    private final ExtendedUIPanel panel;
    private final WirelessComprehensiveWorkTerminalMenu menu;
    private final Rect cellSlot;
    private final FilterGrid grid = new FilterGrid(SCROLLBAR_HEIGHT);
    private final BulkCompressionCutoffButton compressionButton;
    private ItemStack cell = ItemStack.EMPTY;
    /** What the player has put into the filter since the cell has last changed, with null for emptied slots. */
    private final Map<Integer, @Nullable AEKey> changes = new HashMap<>();

    CellWorkbenchView(ExtendedUIPanel panel, WirelessComprehensiveWorkTerminalMenu menu, ExtendedPanelLayout layout) {
        this.panel = panel;
        this.menu = menu;
        cellSlot = layout.slot("STORAGE_CELL", new Rect(112, 107, 16, 16));
        addButton(PARTITION_LEFT, "partitioned_storage", () -> Icon.COG, () -> {
            changes.clear();
            send(Action.PARTITION);
        });
        addButton(CLEAR_LEFT, "cell_clear", () -> Icon.CLEAR, () -> {
            for (int slot = 0; slot < menu.getCellConfigInventorySize(); slot++) {
                changes.put(slot, null);
            }
            send(Action.CLEAR);
        });
        addButton(COPY_MODE_LEFT, "cell_copy_mode", () -> menu.getCellCopyMode() == CopyMode.KEEP_ON_REMOVE
                ? Icon.COPY_MODE_ON : Icon.COPY_MODE_OFF, () -> send(Action.COPY_MODE));
        compressionButton = new BulkCompressionCutoffButton(moreCompressed -> send(
                moreCompressed ? Action.COMPRESSION_CUTOFF_NEXT : Action.COMPRESSION_CUTOFF_PREVIOUS));
        panel.addChild(compressionButton, COMPRESSION_LEFT, BUTTON_TOP);
    }

    private void addButton(int left, String name, Supplier<Icon> icon, Runnable onPress) {
        var key = "gui.wcwt.advanced_coding." + name;
        var title = Component.translatable(key);
        panel.addChild(IconButton.onToolbarButton(BUTTON_SIZE, icon, title, onPress)
                .setIconOffsetY(-1)
                .setTooltipLines(List.of(title, Component.translatable(key + ".desc").withStyle(ChatFormatting.GRAY))),
                left, BUTTON_TOP);
    }

    private static void send(Action action) {
        PacketDistributor.sendToServer(new CellWorkbenchActionPacket(action));
    }

    void moved() {
        grid.place(panel.getX() + GRID_LEFT, panel.getY() + GRID_TOP);
        grid.scrollbar().place(panel.getX() + SCROLLBAR_LEFT, panel.getY() + GRID_TOP);
    }

    // The filter

    private void update() {
        var current = menu.getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL).getFirst().getItem();
        if (!ItemStack.matches(current, cell)) {
            cell = current.copy();
            changes.clear();
            // Builds the inventory of the cell.
            compressionButton.setItem(WcwtMegaCellsCompat.getCompressionCutoffItem(cell));
        }
        grid.setSize(menu.getCellConfigInventorySize());
    }

    private @Nullable AEKey filter(int slot) {
        if (changes.containsKey(slot)) {
            return changes.get(slot);
        }
        var stack = grid.has(slot) ? menu.getCellConfigStack(slot) : null;
        return stack == null ? null : stack.what();
    }

    private void setFilter(int slot, @Nullable AEKey key) {
        if (grid.has(slot) && menu.isCellConfigKeyAllowed(slot, key)) {
            changes.put(slot, key);
            PacketDistributor.sendToServer(new CellConfigSetPacket(slot, key));
        }
    }

    List<GhostTarget> ghostTargets(AEKey key) {
        var targets = new ArrayList<GhostTarget>();
        grid.forEachVisible((slot, x, y) -> {
            if (grid.has(slot) && menu.isCellConfigKeyAllowed(slot, key)) {
                targets.add(new GhostTarget(new Rect2i(x, y, 16, 16), dropped -> setFilter(slot, dropped)));
            }
        });
        return targets;
    }

    // Drawing

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        update();
        var cellArea = panel.area(cellSlot);
        ExtendedUIPanel.renderHovered(graphics, cellArea, mouseX, mouseY);
        ExtendedUIPanel.renderItem(graphics, cell, cellArea);

        try (var slots = new WcwtTextureBatch(graphics, Icon.TEXTURE)) {
            grid.forEachVisible((slot, x, y) -> {
                if (grid.has(slot)) {
                    slots.add(Icon.SLOT_BACKGROUND, x, y);
                }
            });
        }
        int hovered = grid.slotAt(mouseX, mouseY);
        var items = WcwtSlotBatch.get();
        items.collect(graphics, () -> grid.forEachVisible((slot, x, y) -> {
            if (slot == hovered && grid.has(slot)) {
                graphics.fill(x + 1, y + 1, x + 17, y + 17, HOVERED_SLOT_COLOR);
            }
            var key = filter(slot);
            if (key != null) {
                items.renderItem(key.wrapForDisplayOrFilter(), x + 1, y + 1);
                if (slot == hovered) {
                    panel.setTooltip(ExtendedUIPanel.describe(key), new Rect2i(x, y, 18, 18));
                }
            }
        }));
        items.draw();
        grid.scrollbar().render(graphics, mouseX, mouseY);
    }

    // Input

    boolean clicked(double mouseX, double mouseY, int button) {
        return grid.scrollbar().clicked(mouseX, mouseY, button) || setFilterAt(mouseX, mouseY, button);
    }

    /** Takes the item on the cursor, or empties the slot. Returns whether the mouse is on the grid. */
    boolean setFilterAt(double mouseX, double mouseY, int button) {
        int slot = grid.slotAt(mouseX, mouseY);
        if (slot < 0) {
            return false;
        }
        setFilter(slot, button == 0 ? AEItemKey.of(menu.getCarried()) : null);
        return true;
    }

    void released(double mouseX, double mouseY, int button) {
        grid.scrollbar().released(mouseX, mouseY, button);
    }

    boolean dragged(double mouseX, double mouseY, int button) {
        return grid.scrollbar().dragged(mouseX, mouseY, button);
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        if (!panel.area(0, GRID_TOP - 4, panel.getWidth(), GRID_HEIGHT + 8).contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        grid.scrollbar().scrolled(mouseX, mouseY, wheel);
        return true;
    }
}
