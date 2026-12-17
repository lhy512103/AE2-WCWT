package com.lhy.wcwt.client.gui.panels;

import appeng.client.gui.Icon;
import appeng.core.definitions.AEBlocks;
import com.lhy.wcwt.client.gui.WcwtItemTints;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.WcwtTextureBatch;
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.compat.neoeco.NeoEcoDriveCompat;
import com.lhy.wcwt.drive.DriveHost.CellStats;
import com.lhy.wcwt.network.DriveListPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;

/** The scrolling list of the drive panel: one card per drive with its cells and usage bars. */
final class DriveCardList {
    static final ResourceLocation ECO_STORAGE_WIDGET =
            ResourceLocation.fromNamespaceAndPath("neoecoae", "textures/guis/storage/storage_widget.png");
    static final int WIDTH = 111;

    private static final int HEADER_U = 136;
    private static final int HEADER_HEIGHT = 14;
    private static final int BOTTOM_PADDING = 3;
    private static final int COLUMNS = 5;
    private static final int SLOT_PITCH = 18;
    private static final int NAME_WIDTH = 84;
    private static final int BYTES_BAR_X = 96;
    private static final int TYPES_BAR_X = 103;
    private static final int BAR_WIDTH = 5;

    private static final int GREEN = 0xFF3CE85A;
    private static final int BLUE = 0xFF33C4FF;
    private static final int RED = 0xFFFF4545;
    private static final int ORANGE = 0xFFFFB830;

    enum Part { HEADER, PRIORITY, BYTES, TYPES, SLOT }

    /** What the mouse points at. {@code cardTop} is relative to the viewport, the area is relative to the card. */
    record Hit(Card card, Part part, int slot, int cardTop, int x, int y, int width, int height) {
    }

    record Card(DriveListPacket.Drive drive, ItemStack[] stacks, ItemStack icon, Component name, String title,
                String coords, String search, int rows, long usedBytes, long totalBytes, long usedTypes,
                long totalTypes, boolean infinite) {
        int height() {
            return HEADER_HEIGHT + gridHeight() + BOTTOM_PADDING;
        }

        int gridHeight() {
            return rows * SLOT_PITCH;
        }

        long pos() {
            return drive.pos();
        }

        DriveListPacket.Cell cell(int slot) {
            return slot >= 0 && slot < drive.cells().size() ? drive.cells().get(slot) : DriveListPacket.Cell.EMPTY;
        }

        String bytesText() {
            return totalBytes > 0 ? usedBytes + " / " + totalBytes : infinite ? "∞" : "0 / 0";
        }

        String typesText() {
            return totalTypes > 0 ? usedTypes + " / " + totalTypes : infinite ? "∞" : "0 / 0";
        }
    }

    private record PlacedCard(Card card, int y) {
    }

    private final ResourceLocation texture;
    private final WcwtItemTints tints = new WcwtItemTints();
    private final List<PlacedCard> placed = new ArrayList<>();
    private List<Card> all = List.of();
    private List<Card> shown = List.of();
    private int height;
    @Nullable
    private ItemStack defaultIcon;

    DriveCardList(ResourceLocation texture) {
        this.texture = texture;
    }

    // ───────────────────────────── data ─────────────────────────────

    void setDrives(List<DriveListPacket.Drive> drives, String filter) {
        // Most drives are the same as before.
        var known = new IdentityHashMap<DriveListPacket.Drive, Card>();
        all.forEach(card -> known.put(card.drive(), card));
        var cards = new ArrayList<Card>(drives.size());
        for (var drive : drives) {
            var card = known.get(drive);
            cards.add(card != null ? card : createCard(drive));
        }
        cards.sort(Comparator.<Card>comparingInt(card -> card.drive().priority()).reversed()
                .thenComparingLong(Card::pos));
        all = cards;
        setFilter(filter);
    }

    void setFilter(String filter) {
        var needle = filter.trim();
        shown = needle.isEmpty() ? all
                : all.stream().filter(card -> JecSearchCompat.contains(card.search(), needle)).toList();
        height = shown.stream().mapToInt(Card::height).sum();
    }

    private Card createCard(DriveListPacket.Drive drive) {
        if (defaultIcon == null) {
            defaultIcon = AEBlocks.DRIVE.stack();
        }
        boolean hasIcon = !drive.blockIcon().isEmpty();
        Component name = !drive.name().isEmpty() ? Component.literal(drive.name())
                : hasIcon ? drive.blockIcon().getHoverName() : Component.translatable("block.ae2.drive");
        var pos = BlockPos.of(drive.pos());
        var coords = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        var search = new StringBuilder(name.getString()).append(' ').append(coords);

        var cells = drive.cells();
        var stacks = new ItemStack[cells.size()];
        long usedBytes = 0, totalBytes = 0, usedTypes = 0, totalTypes = 0;
        boolean infinite = false;
        for (int slot = 0; slot < stacks.length; slot++) {
            var cell = cells.get(slot);
            stacks[slot] = cell.stack();
            if (!cell.isEmpty()) {
                var stats = cell.stats();
                search.append(' ').append(cell.stack().getHoverName().getString());
                usedBytes += stats.usedBytes();
                totalBytes += stats.totalBytes();
                usedTypes += stats.usedTypes();
                totalTypes += stats.totalTypes();
                infinite |= stats.infiniteFull();
            }
        }
        int rows = Math.max(1, (stacks.length + COLUMNS - 1) / COLUMNS);
        return new Card(drive, stacks, hasIcon ? drive.blockIcon() : defaultIcon, name, fitTitle(name.getString()),
                coords, search.toString(), rows, usedBytes, totalBytes, usedTypes, totalTypes, infinite);
    }

    private static String fitTitle(String name) {
        var font = Minecraft.getInstance().font;
        float scale = WcwtTextRendering.scale(1.0F);
        if (font.width(name) * scale <= NAME_WIDTH) {
            return name;
        }
        return font.plainSubstrByWidth(name, Math.max(1, (int) (NAME_WIDTH / scale) - font.width("…"))) + "…";
    }

    int height() {
        return height;
    }

    /** Changes whenever other cards are shown. */
    Object contents() {
        return shown;
    }

    @Nullable
    Card find(long pos) {
        for (var card : all) {
            if (card.pos() == pos) {
                return card;
            }
        }
        return null;
    }

    @Nullable
    DriveListPacket.Cell findCell(long pos, int slot) {
        var card = find(pos);
        return card == null || card.cell(slot).isEmpty() ? null : card.cell(slot);
    }

    /** Positions of all shown drives, the ones inside the viewport first. */
    List<Long> orderByVisibility(int scroll, int viewHeight) {
        var order = new ArrayList<Long>(shown.size());
        var hidden = new ArrayList<Long>(shown.size());
        int top = -scroll;
        for (var card : shown) {
            int bottom = top + card.height();
            (bottom > 0 && top < viewHeight ? order : hidden).add(card.pos());
            top = bottom;
        }
        order.addAll(hidden);
        return order;
    }

    /** Coordinates are relative to the visible part of the list. */
    @Nullable
    Hit hitTest(int x, int y, int scroll) {
        int top = -scroll;
        for (var card : shown) {
            int relY = y - top;
            if (relY < 0) {
                return null;
            }
            if (relY < card.height()) {
                return hitTest(card, top, x, relY);
            }
            top += card.height();
        }
        return null;
    }

    @Nullable
    private static Hit hitTest(Card card, int top, int x, int y) {
        if (contains(x, y, 99, 1, 10, 10)) {
            return new Hit(card, Part.PRIORITY, -1, top, 99, 1, 10, 10);
        }
        if (contains(x, y, 2, 1, 96, 12)) {
            return new Hit(card, Part.HEADER, -1, top, 2, 1, 96, 12);
        }
        if (contains(x, y, BYTES_BAR_X, HEADER_HEIGHT, BAR_WIDTH, card.gridHeight())) {
            return new Hit(card, Part.BYTES, -1, top, BYTES_BAR_X, HEADER_HEIGHT, BAR_WIDTH, card.gridHeight());
        }
        if (contains(x, y, TYPES_BAR_X, HEADER_HEIGHT, BAR_WIDTH, card.gridHeight())) {
            return new Hit(card, Part.TYPES, -1, top, TYPES_BAR_X, HEADER_HEIGHT, BAR_WIDTH, card.gridHeight());
        }
        for (int slot = 0; slot < card.stacks().length; slot++) {
            if (contains(x, y, slotX(slot), slotY(slot), 16, 16)) {
                return new Hit(card, Part.SLOT, slot, top, slotX(slot), slotY(slot), 16, 16);
            }
        }
        return null;
    }

    private static boolean contains(int px, int py, int x, int y, int width, int height) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    private static int slotX(int slot) {
        return 3 + SLOT_PITCH * (slot % COLUMNS);
    }

    private static int slotY(int slot) {
        return 15 + SLOT_PITCH * (slot / COLUMNS);
    }

    // ───────────────────────────── rendering ─────────────────────────────

    /**
     * Draws the cards between {@code viewTop} and {@code viewBottom} layer by layer, so that everything of the same
     * kind shares a draw call.
     */
    void render(GuiGraphics g, int x, int viewTop, int viewBottom, int scroll, @Nullable Hit hit, int textColor) {
        placed.clear();
        int cardTop = viewTop - scroll;
        for (var card : shown) {
            if (cardTop >= viewBottom) {
                break;
            }
            if (cardTop + card.height() > viewTop) {
                placed.add(new PlacedCard(card, cardTop));
            }
            cardTop += card.height();
        }
        if (placed.isEmpty()) {
            return;
        }

        try (var headers = new WcwtTextureBatch(g, texture)) {
            for (var entry : placed) {
                headers.add(x, entry.y, WIDTH, HEADER_HEIGHT, HEADER_U, 0, 1.0F);
            }
        }
        renderShapes(g, x, isLight(textColor));
        renderEmptySlots(g, x);
        renderItems(g, x);
        // Above the items, which are drawn at a depth of 150.
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.drawManaged(() -> forEachCell(x, (card, slot, cellX, cellY) -> renderCellUsage(g, cellX, cellY,
                card.cell(slot).stats())));
        g.pose().popPose();
        renderHeaders(g, x, hit, isLight(textColor) ? 0xFFE0E0E6 : 0xFF303038);
    }

    /** Draws the frame of the selected cell and the highlight of the hovered one. Call after {@link #render}. */
    void renderMarkers(GuiGraphics g, int x, @Nullable Hit hit, boolean hasSelection, long selectedPos,
                       int selectedSlot, int selectionColor) {
        for (var entry : placed) {
            int slots = entry.card.stacks().length;
            if (hasSelection && entry.card.pos() == selectedPos && selectedSlot >= 0 && selectedSlot < slots) {
                var pose = g.pose();
                pose.pushPose();
                pose.translate(0, 0, 210);
                g.renderOutline(x + slotX(selectedSlot) - 1, entry.y + slotY(selectedSlot) - 1, 18, 18,
                        selectionColor);
                pose.popPose();
            }
            if (hit != null && hit.part() == Part.SLOT && hit.card() == entry.card) {
                DrivePanel.renderAeSlotHighlight(g, x + hit.x(), entry.y + hit.y());
            }
        }
    }

    private void renderShapes(GuiGraphics g, int x, boolean darkTheme) {
        int borderColor = darkTheme ? 0xFF9EA4B8 : 0xFFF2F2F2;
        int bodyColor = darkTheme ? 0xFF3E4250 : 0xFF8C92A8;
        int slotColor = darkTheme ? 0xFF565B6C : 0xFFADB0C4;
        int dividerColor = darkTheme ? 0xFF282B36 : 0xFF696D88;
        g.drawManaged(() -> {
            for (var entry : placed) {
                var card = entry.card;
                int y = entry.y;
                int bottom = y + card.height() - 1;
                g.fill(x, y + HEADER_HEIGHT, x + WIDTH, bottom, bodyColor);
                g.hLine(x, x + WIDTH - 1, bottom, dividerColor);
                int slots = card.stacks().length;
                for (int slot = 0; slot < slots; slot++) {
                    int slotX = x + slotX(slot);
                    int slotY = y + slotY(slot);
                    g.fill(slotX, slotY, slotX + 16, slotY + 16, slotColor);
                }
                renderGridBorder(g, x + 2, y + HEADER_HEIGHT, slots, borderColor);
                renderBar(g, x + BYTES_BAR_X, y + HEADER_HEIGHT, card.gridHeight(), borderColor,
                        ratio(card.usedBytes(), card.totalBytes(), card.infinite()),
                        bytesColor(card.usedBytes(), card.totalBytes()));
                renderBar(g, x + TYPES_BAR_X, y + HEADER_HEIGHT, card.gridHeight(), borderColor,
                        ratio(card.usedTypes(), card.totalTypes(), card.infinite()),
                        typesColor(card.usedTypes(), card.totalTypes()));
            }
        });
    }

    private void renderEmptySlots(GuiGraphics g, int x) {
        boolean ecoLoaded = NeoEcoDriveCompat.isLoaded();
        renderEmptySlots(g, x, ecoLoaded, false, Icon.TEXTURE, Icon.BACKGROUND_STORAGE_CELL.x,
                Icon.BACKGROUND_STORAGE_CELL.y, 0.4F);
        if (ecoLoaded) {
            renderEmptySlots(g, x, true, true, ECO_STORAGE_WIDGET, 0, 52, 1.0F);
        }
    }

    private void renderEmptySlots(GuiGraphics g, int x, boolean ecoLoaded, boolean eco, ResourceLocation texture,
                                  int u, int v, float opacity) {
        try (var icons = new WcwtTextureBatch(g, texture)) {
            for (var entry : placed) {
                if ((entry.card.drive().ecoDrive() && ecoLoaded) != eco) {
                    continue;
                }
                var stacks = entry.card.stacks();
                for (int slot = 0; slot < stacks.length; slot++) {
                    if (stacks[slot].isEmpty()) {
                        icons.add(x + slotX(slot), entry.y + slotY(slot), 16, 16, u, v, opacity);
                    }
                }
            }
        }
    }

    private void renderItems(GuiGraphics g, int x) {
        var batch = WcwtSlotBatch.get();
        batch.collect(g, () -> {
            for (var entry : placed) {
                var pose = batch.pose();
                pose.pushPose();
                pose.translate(x + 2, entry.y + 2, 0);
                pose.scale(10.0F / 16.0F, 10.0F / 16.0F, 1.0F);
                batch.renderItem(entry.card.icon(), 0, 0);
                pose.popPose();
            }
            forEachCell(x, (card, slot, cellX, cellY) ->
                    batch.renderItem(card.stacks()[slot], cellX, cellY, tints));
        });
        batch.draw();
    }

    private void renderHeaders(GuiGraphics g, int x, @Nullable Hit hit, int nameColor) {
        var font = Minecraft.getInstance().font;
        g.drawManaged(() -> {
            for (var entry : placed) {
                WcwtTextRendering.drawString(g, font, entry.card.title(), x + 13, entry.y + 3, nameColor, false);
            }
        });
        for (var entry : placed) {
            boolean hovered = hit != null && hit.part() == Part.PRIORITY && hit.card() == entry.card;
            (hovered ? Icon.TAB_BUTTON_BACKGROUND_FOCUS : Icon.TAB_BUTTON_BACKGROUND)
                    .getBlitter().dest(x + 99, entry.y + 1, 10, 10).blit(g);
            Icon.PRIORITY.getBlitter().dest(x + 100, entry.y + 2, 8, 8).blit(g);
        }
    }

    @FunctionalInterface
    private interface CellRenderer {
        void render(Card card, int slot, int x, int y);
    }

    private void forEachCell(int x, CellRenderer renderer) {
        for (var entry : placed) {
            var stacks = entry.card.stacks();
            for (int slot = 0; slot < stacks.length; slot++) {
                if (!stacks[slot].isEmpty()) {
                    renderer.render(entry.card, slot, x + slotX(slot), entry.y + slotY(slot));
                }
            }
        }
    }

    /**
     * Draws a 1px outline around exactly {@code slots} slots in rows of five. If the last row is shorter, the outline
     * follows its edge, for example for 13 slots: 5 + 5 + 3.
     */
    private static void renderGridBorder(GuiGraphics g, int left, int top, int slots, int color) {
        if (slots <= 0) {
            return;
        }
        int rows = (slots + COLUMNS - 1) / COLUMNS;
        int lastColumns = slots - (rows - 1) * COLUMNS;
        if (rows == 1 || lastColumns == COLUMNS) {
            g.renderOutline(left, top, lastColumns * SLOT_PITCH, rows * SLOT_PITCH, color);
            return;
        }
        int right = left + COLUMNS * SLOT_PITCH - 1;
        int lastRight = left + lastColumns * SLOT_PITCH - 1;
        int bottom = top + rows * SLOT_PITCH - 1;
        int lastTop = top + (rows - 1) * SLOT_PITCH - 1;
        g.hLine(left, right, top, color);
        g.vLine(left, top, bottom, color);
        g.vLine(right, top, lastTop, color);
        g.hLine(lastRight, right, lastTop, color);
        g.vLine(lastRight, lastTop, bottom, color);
        g.hLine(left, lastRight, bottom, color);
    }

    private static void renderBar(GuiGraphics g, int x, int y, int height, int borderColor, double ratio, int color) {
        g.renderOutline(x, y, BAR_WIDTH, height, borderColor);
        int innerBottom = y + height - 1;
        g.fill(x + 1, y + 1, x + BAR_WIDTH - 1, innerBottom, 0xFF4F556B);
        int filled = filledPixels(ratio, height - 2);
        if (filled > 0) {
            g.fill(x + 1, innerBottom - filled, x + BAR_WIDTH - 1, innerBottom, color);
        }
    }

    /** Two thin usage bars inside the bottom edge of the slot. */
    private static void renderCellUsage(GuiGraphics g, int slotX, int slotY, CellStats cell) {
        int width = 14;
        int x = slotX + 1;
        int y = slotY + 14;
        boolean infinite = cell.infiniteFull() && cell.totalBytes() <= 0;
        int bytes = filledPixels(infinite ? 1.0 : ratio(cell.usedBytes(), cell.totalBytes(), false), width);
        int types = filledPixels(infinite ? 1.0 : ratio(cell.usedTypes(), cell.totalTypes(), false), width);
        g.fill(x, y, x + width, y + 2, 0xE0141822);
        if (bytes > 0) {
            g.fill(x, y, x + bytes, y + 1, infinite ? GREEN : bytesColor(cell.usedBytes(), cell.totalBytes()));
        }
        if (types > 0) {
            g.fill(x, y + 1, x + types, y + 2, infinite ? BLUE : typesColor(cell.usedTypes(), cell.totalTypes()));
        }
    }

    private static double ratio(long used, long total, boolean infinite) {
        return total > 0 ? Math.clamp((double) used / total, 0.0, 1.0) : infinite ? 1.0 : 0.0;
    }

    private static int filledPixels(double ratio, int length) {
        return ratio <= 0.0 ? 0 : Math.clamp(Math.round(length * ratio), 1, length);
    }

    private static int bytesColor(long used, long total) {
        double ratio = ratio(used, total, false);
        return ratio >= 0.95 ? RED : ratio >= 0.75 ? ORANGE : GREEN;
    }

    private static int typesColor(long used, long total) {
        return ratio(used, total, false) >= 1.0 ? RED : BLUE;
    }

    private static boolean isLight(int argb) {
        return (argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF) > 3 * 0x90;
    }
}
