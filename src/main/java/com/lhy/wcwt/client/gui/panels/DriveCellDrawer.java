package com.lhy.wcwt.client.gui.panels;

import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.client.gui.Icon;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
import com.lhy.wcwt.compat.neoeco.NeoEcoDriveCompat;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveActionPacket.Action;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveImportBookmarksPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The cell workbench for a cell in a drive. It slides up from the lower edge of the drive panel. */
final class DriveCellDrawer {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_cell_drawer.png");
    private static final ResourceLocation IMPORT_ICON =
            ResourceLocation.fromNamespaceAndPath("neoecoae", "textures/gui/widget/upload.png");
    private static final Component TITLE = Component.translatable("gui.wcwt.drive.workbench");
    private static final int HEIGHT = 94;
    private static final float ANIMATION_MILLIS = 160.0F;
    /** It can be used a little before it is completely open. */
    private static final float USABLE = 0.6F;

    private static final int SLOT_SIZE = 16;
    private static final int CELL_LEFT = 4;
    private static final int UPGRADES_LEFT = 25;
    private static final int MAX_UPGRADES = 4;
    private static final int ROW_TOP = 17;
    private static final int GRID_LEFT = 4;
    private static final int GRID_TOP = 37;
    private static final int SCROLLBAR_LEFT = 118;
    private static final int BAR_WIDTH = 19;
    private static final int DISABLED_SLOT_COLOR = 0x7A3A3E4C;
    private static final int BUTTON_SIZE = 12;

    private enum Button {
        PARTITION, CLEAR, COPY_MODE, FUZZY, IMPORT_BOOKMARKS, COMPRESSION
    }

    private static final Button[] BUTTONS = Button.values();
    private static final int[] BUTTONS_LEFT = {65, 78, 91, 104, 117};
    /** With the button for bulk cells of MEGA Cells, the others have to move together. */
    private static final int[] ALL_BUTTONS_LEFT = {59, 71, 83, 95, 107, 119};

    record Selection(long pos, int slot) {
    }

    private final DrivePanel panel;
    private final Supplier<ItemStack> carried;
    private final FilterGrid grid = new FilterGrid(54);
    private @Nullable Selection selection;
    /** Null until the server has sent it. */
    private @Nullable DriveCellDetailPacket detail;
    private final List<@Nullable AEKey> filter = new ArrayList<>();
    /** The slot that the mouse has last put an item into while it is being dragged. */
    private int draggedSlot = -1;
    private float progress;
    private long lastFrame = Util.getMillis();

    DriveCellDrawer(DrivePanel panel, Supplier<ItemStack> carried) {
        this.panel = panel;
        this.carried = carried;
    }

    // The cell

    @Nullable
    Selection selection() {
        return selection;
    }

    void open(Selection cell) {
        selection = cell;
        show(null);
        send(Action.SELECT, cell.pos, cell.slot, 0, null);
    }

    void close() {
        if (selection != null) {
            send(Action.DESELECT, 0, 0);
            selection = null;
            show(null);
        }
    }

    void setDetail(DriveCellDetailPacket detail) {
        var cell = detail.isClosed() ? null : new Selection(detail.pos(), detail.slot());
        boolean changed = cell != null && !cell.equals(selection);
        selection = cell;
        show(cell == null ? null : detail);
        if (changed) {
            grid.scrollbar().setCurrentScroll(0);
        }
    }

    private void show(@Nullable DriveCellDetailPacket detail) {
        this.detail = detail;
        filter.clear();
        if (detail != null) {
            filter.addAll(detail.config());
        }
        grid.setSize(filter.size());
    }

    private void setFilter(int slot, @Nullable AEKey key) {
        if (grid.has(slot)) {
            filter.set(slot, key);
            send(Action.CONFIG_SET, slot, 0, key);
        }
    }

    private static void send(Action action, int slot, int value) {
        send(action, slot, value, null);
    }

    private static void send(Action action, int slot, int value, @Nullable AEKey key) {
        send(action, 0, slot, value, key);
    }

    private static void send(Action action, long pos, int slot, int value, @Nullable AEKey key) {
        PacketDistributor.sendToServer(new DriveActionPacket(action, pos, slot, value, key));
    }

    // Layout

    /** Has to be called once per frame. */
    void update() {
        long now = Util.getMillis();
        float step = (now - lastFrame) / ANIMATION_MILLIS;
        lastFrame = now;
        progress = Math.clamp(progress + (selection != null ? step : -step), 0.0F, 1.0F);
        moved();
    }

    void moved() {
        grid.place(panel.getX() + GRID_LEFT, panel.getY() + top() + GRID_TOP);
        grid.scrollbar().place(panel.getX() + SCROLLBAR_LEFT, panel.getY() + top() + GRID_TOP - 1);
    }

    /** The upper edge, seen from that of the panel. */
    int top() {
        float closed = 1.0F - progress;
        return panel.getHeight() - Math.round(HEIGHT * (1.0F - closed * closed * closed));
    }

    boolean isVisible() {
        return progress > 0.0F;
    }

    private boolean isUsable() {
        return selection != null && progress > USABLE;
    }

    boolean contains(double mouseX, double mouseY) {
        return isVisible() && area(0, 0, panel.getWidth(), HEIGHT).contains((int) mouseX, (int) mouseY)
                && panel.getBounds().contains((int) mouseX, (int) mouseY);
    }

    private Rect2i area(int left, int top, int width, int height) {
        return panel.area(left, top() + top, width, height);
    }

    private Rect2i slotArea(int left) {
        return area(left, ROW_TOP, SLOT_SIZE, SLOT_SIZE);
    }

    private Rect2i upgradeArea(int index) {
        return slotArea(UPGRADES_LEFT + index * FilterGrid.SLOT_SIZE);
    }

    private int upgradeSlots() {
        return detail == null ? 0 : Math.min(MAX_UPGRADES, detail.upgrades().size());
    }

    private ItemStack compressionItem() {
        return detail == null ? ItemStack.EMPTY : detail.compressionCutoffItem();
    }

    private int[] buttonsLeft() {
        return compressionItem().isEmpty() ? BUTTONS_LEFT : ALL_BUTTONS_LEFT;
    }

    private Rect2i buttonArea(int left) {
        return area(left, 2, BUTTON_SIZE, BUTTON_SIZE);
    }

    List<GhostTarget> ghostTargets() {
        if (!isUsable()) {
            return List.of();
        }
        var targets = new ArrayList<GhostTarget>();
        grid.forEachVisible((slot, x, y) -> {
            if (grid.has(slot)) {
                targets.add(new GhostTarget(new Rect2i(x, y, SLOT_SIZE, SLOT_SIZE), key -> setFilter(slot, key)));
            }
        });
        return targets;
    }

    // Drawing

    /** The list of drives ends above, so nothing has to be drawn in front of its items. */
    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = panel.getX();
        int y = panel.getY() + top();
        // Nothing reacts to a mouse that is not there.
        int hoverX = isUsable() ? mouseX : Integer.MIN_VALUE;
        graphics.blit(TEXTURE, x, y, 0, 0, panel.getWidth(), HEIGHT, 256, 256);
        panel.renderText(graphics, TITLE, 4, top() + 4);
        renderButtons(graphics, hoverX, mouseY);
        renderCell(graphics, hoverX, mouseY);
        renderUpgrades(graphics, hoverX, mouseY);
        renderUsage(graphics, hoverX, mouseY);
        renderFilter(graphics, hoverX, mouseY);
        grid.scrollbar().render(graphics, mouseX, mouseY);
    }

    private void renderButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        var left = buttonsLeft();
        for (int i = 0; i < left.length; i++) {
            var area = buttonArea(left[i]);
            boolean hovered = area.contains(mouseX, mouseY);
            (hovered ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND).getBlitter()
                    .dest(area.getX(), area.getY(), BUTTON_SIZE, BUTTON_SIZE).blit(graphics);
            renderIcon(graphics, BUTTONS[i], area.getX() + 1, area.getY() + 1);
            if (hovered) {
                panel.setTooltip(describe(BUTTONS[i]), area);
            }
        }
    }

    private void renderIcon(GuiGraphics graphics, Button button, int x, int y) {
        switch (button) {
            case PARTITION -> renderIcon(graphics, Icon.COG, 1.0F, x, y);
            case CLEAR -> renderIcon(graphics, Icon.CLEAR, 1.0F, x, y);
            case COPY_MODE -> renderIcon(graphics,
                    detail != null && detail.copyKeep() ? Icon.COPY_MODE_ON : Icon.COPY_MODE_OFF, 1.0F, x, y);
            case FUZZY -> renderIcon(graphics, switch (fuzzyMode()) {
                case PERCENT_25 -> Icon.FUZZY_PERCENT_25;
                case PERCENT_50 -> Icon.FUZZY_PERCENT_50;
                case PERCENT_75 -> Icon.FUZZY_PERCENT_75;
                case PERCENT_99 -> Icon.FUZZY_PERCENT_99;
                case IGNORE_ALL -> Icon.FUZZY_IGNORE;
            }, hasFuzzyMode() ? 1.0F : 0.4F, x, y);
            case IMPORT_BOOKMARKS -> {
                if (NeoEcoDriveCompat.isLoaded()) {
                    graphics.blit(IMPORT_ICON, x, y, 10, 10, 0, 0, 16, 16, 16, 16);
                } else {
                    renderIcon(graphics, Icon.ARROW_UP, 1.0F, x, y);
                }
            }
            case COMPRESSION -> {
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(x, y, 0);
                pose.scale(10.0F / 16.0F, 10.0F / 16.0F, 1.0F);
                graphics.renderItem(compressionItem(), 0, 0);
                pose.popPose();
            }
        }
    }

    private static void renderIcon(GuiGraphics graphics, Icon icon, float opacity, int x, int y) {
        icon.getBlitter().dest(x, y, 10, 10).opacity(opacity).blit(graphics);
    }

    private boolean hasFuzzyMode() {
        return detail != null && detail.fuzzyAvailable();
    }

    private FuzzyMode fuzzyMode() {
        var values = FuzzyMode.values();
        return detail != null && detail.fuzzyMode() >= 0 && detail.fuzzyMode() < values.length
                ? values[detail.fuzzyMode()] : FuzzyMode.IGNORE_ALL;
    }

    private List<Component> describe(Button button) {
        return switch (button) {
            case PARTITION -> List.of(Component.translatable("gui.tooltips.ae2.PartitionStorage"),
                    gray(Component.translatable("gui.tooltips.ae2.PartitionStorageHint")));
            case CLEAR -> List.of(Component.translatable("gui.tooltips.ae2.Clear"));
            case COPY_MODE -> List.of(Component.translatable("gui.ae2.CopyMode"),
                    gray(Component.translatable("gui.ae2.CopyModeDesc")));
            case FUZZY -> List.of(Component.translatable("gui.tooltips.ae2.FuzzyMode"),
                    gray(Component.translatable(switch (fuzzyMode()) {
                        case PERCENT_25 -> "gui.tooltips.ae2.FZPercent_25";
                        case PERCENT_50 -> "gui.tooltips.ae2.FZPercent_50";
                        case PERCENT_75 -> "gui.tooltips.ae2.FZPercent_75";
                        case PERCENT_99 -> "gui.tooltips.ae2.FZPercent_99";
                        case IGNORE_ALL -> "gui.tooltips.ae2.FZIgnoreAll";
                    })));
            case IMPORT_BOOKMARKS -> List.of(Component.translatable("gui.wcwt.drive.import_bookmarks"),
                    gray(Component.translatable("gui.wcwt.drive.import_bookmarks_hint")));
            case COMPRESSION -> List.of(Component.translatable("gui.tooltips.megacells.CompressionCutoff"),
                    gray(compressionItem().getHoverName().copy()));
        };
    }

    private static Component gray(MutableComponent text) {
        return text.withStyle(ChatFormatting.GRAY);
    }

    private void renderCell(GuiGraphics graphics, int mouseX, int mouseY) {
        var area = slotArea(CELL_LEFT);
        var card = selection == null ? null : panel.card(selection.pos);
        var stack = detail != null && !detail.cellStack().isEmpty() ? detail.cellStack()
                : card != null ? card.cell(selection.slot).stack() : ItemStack.EMPTY;
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, area.getX(), area.getY());
            if (area.contains(mouseX, mouseY)) {
                ExtendedUIPanel.renderSlotHighlight(graphics, area.getX(), area.getY());
                panel.setHoveredCell(stack, null,
                        card != null ? card.coords() : BlockPos.of(selection.pos).toShortString());
            }
        } else if (card != null && card.drive().ecoDrive() && NeoEcoDriveCompat.isLoaded()) {
            graphics.blit(DriveCardList.ECO_STORAGE_WIDGET, area.getX(), area.getY(), 0, 52, SLOT_SIZE, SLOT_SIZE,
                    256, 256);
        } else {
            Icon.BACKGROUND_STORAGE_CELL.getBlitter().dest(area.getX(), area.getY()).opacity(0.4F).blit(graphics);
        }
    }

    private void renderUpgrades(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < MAX_UPGRADES; i++) {
            var area = upgradeArea(i);
            if (i >= upgradeSlots()) {
                renderDisabledSlot(graphics, area.getX(), area.getY());
                continue;
            }
            var upgrade = detail.upgrades().get(i);
            if (upgrade.isEmpty()) {
                Icon.BACKGROUND_UPGRADE.getBlitter().dest(area.getX(), area.getY()).opacity(0.4F).blit(graphics);
            } else {
                graphics.renderItem(upgrade, area.getX(), area.getY());
            }
            if (area.contains(mouseX, mouseY)) {
                ExtendedUIPanel.renderSlotHighlight(graphics, area.getX(), area.getY());
                panel.setTooltip(ExtendedUIPanel.describe(upgrade), area);
            }
        }
    }

    private static void renderDisabledSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, DISABLED_SLOT_COLOR);
    }

    private void renderUsage(GuiGraphics graphics, int mouseX, int mouseY) {
        if (detail == null) {
            return;
        }
        boolean limited = detail.totalBytes() > 0;
        double ratio = limited ? Math.min(1.0, (double) detail.usedBytes() / detail.totalBytes()) : 1.0;
        boolean noMoreTypes = detail.totalTypes() > 0 && detail.usedTypes() >= detail.totalTypes();
        // Green, orange and red.
        int level = !limited ? 0 : ratio >= 0.95 || noMoreTypes ? 2 : ratio >= 0.75 ? 1 : 0;
        if (limited ? detail.usedBytes() > 0 : detail.infiniteFull()) {
            var bar = area(104, 21, (int) Math.max(1, Math.round(BAR_WIDTH * ratio)), 8);
            graphics.blit(TEXTURE, bar.getX(), bar.getY(), 0, 100 + 10 * level, bar.getWidth(), bar.getHeight(),
                    256, 256);
        }
        var area = area(102, 19, 26, 12);
        if (area.contains(mouseX, mouseY)) {
            var bytes = limited ? detail.usedBytes() + " / " + detail.totalBytes()
                    : detail.infiniteFull() ? "∞" : "0 / 0";
            var types = limited ? detail.usedTypes() + " / " + detail.totalTypes()
                    : detail.infiniteFull() ? "∞" : "0 / 0";
            panel.setTooltip(List.of(Component.translatable("gui.ae2.BytesUsed", bytes),
                    Component.translatable("gui.ae2.Types").append(": " + types)), area);
        }
    }

    private void renderFilter(GuiGraphics graphics, int mouseX, int mouseY) {
        grid.forEachVisible((slot, x, y) -> {
            if (!grid.has(slot)) {
                renderDisabledSlot(graphics, x, y);
                return;
            }
            var key = filter.get(slot);
            if (key != null) {
                graphics.renderItem(key.wrapForDisplayOrFilter(), x, y);
            }
            if (slot == draggedSlot && isUsable()) {
                graphics.renderOutline(x, y, SLOT_SIZE, SLOT_SIZE, DrivePanel.SELECTION_COLOR);
            }
            var area = new Rect2i(x, y, SLOT_SIZE, SLOT_SIZE);
            if (area.contains(mouseX, mouseY)) {
                ExtendedUIPanel.renderSlotHighlight(graphics, x, y);
                if (key != null) {
                    panel.setTooltip(ExtendedUIPanel.describe(key), area);
                }
            }
        });
    }

    // Input. All of these are only called if the mouse is on the drawer, except for the end of a drag.

    void clicked(double mouseX, double mouseY, int button) {
        if (!isUsable() || grid.scrollbar().clicked(mouseX, mouseY, button)) {
            return;
        }
        var left = buttonsLeft();
        for (int i = 0; i < left.length; i++) {
            if (buttonArea(left[i]).contains((int) mouseX, (int) mouseY)) {
                press(BUTTONS[i], button == 1);
                ExtendedUIPanel.playClick();
                return;
            }
        }
        for (int i = 0; i < upgradeSlots(); i++) {
            if (upgradeArea(i).contains((int) mouseX, (int) mouseY)) {
                send(Action.UPGRADE_CLICK, i, 0);
                return;
            }
        }
        int slot = grid.slotAt(mouseX, mouseY);
        if (grid.has(slot)) {
            draggedSlot = slot;
            setFilter(slot, button == 0 ? AEItemKey.of(carried.get()) : null);
        }
    }

    private void press(Button button, boolean backwards) {
        int step = backwards ? -1 : 1;
        switch (button) {
            case PARTITION -> send(Action.PARTITION, 0, 0);
            case CLEAR -> send(Action.CLEAR, 0, 0);
            case COPY_MODE -> send(Action.COPY_MODE, 0, 0);
            case FUZZY -> {
                if (hasFuzzyMode()) {
                    send(Action.FUZZY, 0, step);
                }
            }
            case IMPORT_BOOKMARKS -> {
                var bookmarks = WcwtJeiBookmarkKeys.getBookmarkKeys();
                if (!bookmarks.isEmpty()) {
                    PacketDistributor.sendToServer(new DriveImportBookmarksPacket(bookmarks));
                }
            }
            case COMPRESSION -> send(Action.COMPRESSION_CUTOFF, 0, step);
        }
    }

    /** Puts the item on the cursor into all slots that the mouse is dragged over. */
    boolean dragged(double mouseX, double mouseY, int button) {
        var item = AEItemKey.of(carried.get());
        int slot = isUsable() && button == 0 && item != null ? grid.slotAt(mouseX, mouseY) : -1;
        if (slot < 0) {
            return grid.scrollbar().dragged(mouseX, mouseY, button);
        }
        if (slot != draggedSlot && grid.has(slot)) {
            draggedSlot = slot;
            setFilter(slot, item);
        }
        return true;
    }

    void released(double mouseX, double mouseY, int button) {
        grid.scrollbar().released(mouseX, mouseY, button);
        draggedSlot = -1;
    }

    void scrolled(double mouseX, double mouseY, double wheel) {
        if (isUsable()) {
            grid.scrollbar().scrolled(mouseX, mouseY, wheel);
        }
    }
}
