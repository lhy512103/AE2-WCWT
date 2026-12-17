package com.lhy.wcwt.client.gui.panels;

import appeng.client.Point;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.AETextField;
import appeng.core.localization.GuiText;
import appeng.core.localization.Tooltips;
import appeng.items.storage.StorageCellTooltipComponent;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.drive.DriveHost.CellStats;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveActionPacket.Action;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveListPacket;
import com.lhy.wcwt.network.DriveVisibleOrderPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The drives of the network with their cells. A right click on a cell opens a cell workbench for it. */
public final class DrivePanel extends ExtendedUIPanel {
    static final int SELECTION_COLOR = 0xFFFFC34D;

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_drive_panel.png");
    private static final Component TITLE = Component.translatable("gui.wcwt.extended_ui.drive");
    private static final int LIST_LEFT = 4;
    private static final int LIST_TOP = 16;
    private static final int LIST_HEIGHT = 160;
    private static final int PIXELS_PER_STEP = 18;
    private static final int MAX_SEARCH_LENGTH = 48;

    @FunctionalInterface
    public interface PriorityEditor {
        void open(long pos, int priority);
    }

    /** @param cell null in the drawer, where the stack has its real contents */
    private record HoveredCell(ItemStack stack, @Nullable DriveListPacket.Cell cell, @Nullable String coords) {
    }

    /** What the order of the drives depends on. */
    private record Viewport(Object contents, int scroll, int height) {
        private boolean isSame(Viewport other) {
            return contents == other.contents && scroll == other.scroll && height == other.height;
        }
    }

    private final Supplier<ItemStack> carried;
    private final PriorityEditor priorityEditor;
    private final DriveCardList list = new DriveCardList(TEXTURE);
    private final DriveCellDrawer drawer;
    private final PanelScrollbar scrollbar = new PanelScrollbar(LIST_HEIGHT);
    private final AETextField searchField;
    private @Nullable HoveredCell hoveredCell;
    /** The order of the drives that the server knows, and what was visible then. */
    private @Nullable List<Long> sentOrder;
    private @Nullable Viewport sentViewport;

    public DrivePanel(Supplier<ItemStack> carried, ScreenStyle style, PriorityEditor priorityEditor) {
        super(TEXTURE, 134, 186, new Rect(111, -8, 20, 20));
        this.carried = carried;
        this.priorityEditor = priorityEditor;
        drawer = new DriveCellDrawer(this, carried);
        searchField = new AETextField(style, Minecraft.getInstance().font, 0, 0, 64, 12);
        // AE2 draws its own background.
        searchField.setBordered(false);
        searchField.setPlaceholder(Component.translatable("gui.wcwt.drive.search"));
        searchField.setMaxLength(MAX_SEARCH_LENGTH);
        searchField.setResponder(list::setFilter);
    }

    @Override
    protected void moved() {
        searchField.move(new Point(getX() + 44, getY() + 2));
        scrollbar.place(getX() + 118, getY() + 15);
        drawer.moved();
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (!visible) {
            hoveredCell = null;
            sentOrder = null;
            sentViewport = null;
        }
    }

    // Data

    public void setDrives(List<DriveListPacket.Drive> drives) {
        list.setDrives(drives, searchField.getValue());
        var selection = drawer.selection();
        if (selection != null && list.findCell(selection.pos(), selection.slot()) == null) {
            drawer.close();
        }
    }

    public void setDetail(DriveCellDetailPacket detail) {
        drawer.setDetail(detail);
    }

    @Nullable
    DriveCardList.Card card(long pos) {
        return list.find(pos);
    }

    public List<GhostTarget> ghostTargets() {
        return drawer.ghostTargets();
    }

    private static void send(Action action, long pos, int slot, int value) {
        PacketDistributor.sendToServer(new DriveActionPacket(action, pos, slot, value, null));
    }

    // Layout

    /** The drawer covers the lower part of the list. */
    private int listHeight() {
        return Math.clamp(drawer.top() - LIST_TOP, 0, LIST_HEIGHT);
    }

    private int hiddenHeight() {
        return Math.max(0, list.height() - Math.max(1, listHeight()));
    }

    private int scrolledPixels() {
        return Math.min(hiddenHeight(), scrollbar.getCurrentScroll() * PIXELS_PER_STEP);
    }

    private @Nullable DriveCardList.Hit hit(double mouseX, double mouseY) {
        return area(LIST_LEFT, LIST_TOP, DriveCardList.WIDTH, listHeight()).contains((int) mouseX, (int) mouseY)
                ? list.hitTest((int) mouseX - getX() - LIST_LEFT, (int) mouseY - getY() - LIST_TOP, scrolledPixels())
                : null;
    }

    /** The server updates the visible drives first. */
    private void sendVisibleOrder() {
        var viewport = new Viewport(list.contents(), scrolledPixels(), listHeight());
        if (sentViewport != null && sentViewport.isSame(viewport)) {
            return;
        }
        sentViewport = viewport;
        var order = list.orderByVisibility(viewport.scroll, viewport.height);
        if (!order.equals(sentOrder)) {
            sentOrder = order;
            PacketDistributor.sendToServer(new DriveVisibleOrderPacket(order));
        }
    }

    // Drawing

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        drawer.update();
        scrollbar.setRange(0, Math.ceilDiv(hiddenHeight(), PIXELS_PER_STEP), 1);
        sendVisibleOrder();
        hoveredCell = null;

        renderText(graphics, TITLE, 4, 4);
        searchField.render(graphics, mouseX, mouseY, partialTick);
        if (listHeight() > 0) {
            renderList(graphics, hit(mouseX, mouseY));
        }
        scrollbar.render(graphics, mouseX, mouseY);
        if (drawer.isVisible()) {
            graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
            drawer.render(graphics, mouseX, mouseY);
            graphics.disableScissor();
        }
    }

    private void renderList(GuiGraphics graphics, @Nullable DriveCardList.Hit hit) {
        int left = getX() + LIST_LEFT;
        int top = getY() + LIST_TOP;
        int bottom = top + listHeight();
        var selection = drawer.selection();
        graphics.enableScissor(left, top, left + DriveCardList.WIDTH, bottom);
        list.render(graphics, left, top, bottom, scrolledPixels(), hit, WcwtTextRendering.defaultTextColor());
        list.renderMarkers(graphics, left, hit, selection, SELECTION_COLOR);
        graphics.disableScissor();
        if (hit != null) {
            describe(hit);
        }
    }

    private void describe(DriveCardList.Hit hit) {
        var card = hit.card();
        if (hit.part() == DriveCardList.Part.SLOT) {
            var stack = card.stacks()[hit.slot()];
            if (!stack.isEmpty()) {
                setHoveredCell(stack, card.cell(hit.slot()), null);
            }
            return;
        }
        var lines = new ArrayList<Component>();
        switch (hit.part()) {
            case HEADER -> {
                lines.add(card.name());
                lines.add(Component.literal(card.coords()).withStyle(ChatFormatting.AQUA));
                if (!card.drive().dimension().isEmpty()) {
                    lines.add(Component.literal(card.drive().dimension()).withStyle(ChatFormatting.GRAY));
                }
                lines.add(Component.translatable("gui.wcwt.drive.click_coords_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            case PRIORITY -> {
                lines.add(Component.translatable("gui.ae2.Priority"));
                lines.add(Component.literal(String.valueOf(card.drive().priority())).withStyle(ChatFormatting.GRAY));
            }
            case BYTES -> lines.add(Component.translatable("gui.ae2.BytesUsed", card.bytesText()));
            case TYPES -> lines.add(Component.translatable("gui.ae2.Types").append(": " + card.typesText()));
            case SLOT -> {
            }
        }
        setTooltip(lines, area(LIST_LEFT + hit.x(), LIST_TOP + hit.cardTop() + hit.y(), hit.width(), hit.height()));
    }

    void setHoveredCell(ItemStack stack, @Nullable DriveListPacket.Cell cell, @Nullable String coords) {
        hoveredCell = new HoveredCell(stack, cell, coords);
    }

    /** Draws the tooltip of a cell, which can have more than text. */
    public boolean renderCellTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!isVisible() || hoveredCell == null) {
            return false;
        }
        var stack = hoveredCell.stack;
        var cell = hoveredCell.cell;
        var lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
        var image = stack.getTooltipImage();
        if (hoveredCell.coords != null) {
            lines.add(Component.literal(hoveredCell.coords).withStyle(ChatFormatting.GRAY));
        }
        if (cell != null) {
            var summary = cell.summary();
            if (summary != null) {
                addCellStats(lines, cell.stats(), summary);
                if (!summary.upgrades().isEmpty() || !summary.contents().isEmpty()) {
                    image = Optional.of(new StorageCellTooltipComponent(summary.upgrades(), summary.contents(),
                            summary.hasMoreContent(), true));
                }
            }
            if (cell.editable()) {
                lines.add(Component.translatable("gui.wcwt.drive.cell_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        graphics.renderTooltip(Minecraft.getInstance().font, lines, image, stack, mouseX, mouseY);
        return true;
    }

    /** The stack of a summarized cell looks empty, so its own usage lines are replaced. */
    private static void addCellStats(List<Component> lines, CellStats stats, DriveListPacket.CellSummary summary) {
        var usage = new ArrayList<Component>();
        int at = Math.min(1, lines.size());
        if (stats.totalBytes() > 0) {
            var emptyBytes = Tooltips.bytesUsed(0, stats.totalBytes()).getString();
            var emptyTypes = Tooltips.typesUsed(0, stats.totalTypes()).getString();
            for (int i = lines.size() - 1; i >= 0; i--) {
                var line = lines.get(i).getString();
                if (line.equals(emptyBytes) || line.equals(emptyTypes)) {
                    lines.remove(i);
                    at = i;
                }
            }
            usage.add(Tooltips.bytesUsed(stats.usedBytes(), stats.totalBytes()));
            usage.add(Tooltips.typesUsed(stats.usedTypes(), stats.totalTypes()));
        }
        if (summary.preformatted()) {
            var mode = (summary.whitelist() ? GuiText.Included : GuiText.Excluded).text();
            var match = (summary.fuzzy() ? GuiText.Fuzzy : GuiText.Precise).text();
            usage.add(GuiText.Partitioned.withSuffix(" - ").append(mode).append(" ").append(match));
        }
        lines.addAll(at, usage);
    }

    // Keyboard

    public boolean isSearchFocused() {
        return isVisible() && searchField.isFocused();
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return isSearchFocused() && searchField.charTyped(character, modifiers);
    }

    /** While the player is typing, no key does anything else. */
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!isSearchFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            searchField.setFocused(false);
        } else {
            searchField.keyPressed(key, scanCode, modifiers);
        }
        return true;
    }

    // Mouse

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (!isVisible()) {
            return false;
        }
        boolean onSearchField = searchField.isMouseOver(mouseX, mouseY);
        searchField.setFocused(onSearchField);
        if (!getBounds().contains((int) mouseX, (int) mouseY)) {
            // The drawer stays open, because the player may want to get an item for it.
            return false;
        }
        if (drawer.contains(mouseX, mouseY)) {
            drawer.clicked(mouseX, mouseY, button);
            return true;
        }
        var selected = drawer.selection();
        drawer.close();
        if (onSearchField) {
            if (button == 1) {
                searchField.setValue("");
            } else {
                searchField.mouseClicked(mouseX, mouseY, button);
            }
            return true;
        }
        var hit = scrollbar.clicked(mouseX, mouseY, button) ? null : hit(mouseX, mouseY);
        if (hit != null) {
            clickCard(hit, button, selected);
        }
        return true;
    }

    private void clickCard(DriveCardList.Hit hit, int button, @Nullable DriveCellDrawer.Selection selected) {
        long pos = hit.card().pos();
        switch (hit.part()) {
            case PRIORITY -> {
                if (button == 0) {
                    priorityEditor.open(pos, hit.card().drive().priority());
                }
            }
            case HEADER -> {
                if (button == 0) {
                    send(Action.CHAT_COORDS, pos, 0, 0);
                    playClick();
                }
            }
            case SLOT -> {
                var cell = hit.card().cell(hit.slot());
                if (button == 1 && !cell.isEmpty() && carried.get().isEmpty()) {
                    var clicked = new DriveCellDrawer.Selection(pos, hit.slot());
                    // A right click on the cell in the drawer only closes it, which has already happened.
                    if (!clicked.equals(selected) && cell.editable()) {
                        drawer.open(clicked);
                    }
                } else if (button == 0 || button == 1) {
                    send(Action.CELL_CLICK, pos, hit.slot(), Screen.hasShiftDown() ? 1 : 0);
                }
            }
            case BYTES, TYPES -> {
            }
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        scrollbar.released(mouseX, mouseY, button);
        drawer.released(mouseX, mouseY, button);
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return scrollbar.dragged(mouseX, mouseY, button) || drawer.dragged(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!getBounds().contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        if (drawer.contains(mouseX, mouseY)) {
            drawer.scrolled(mouseX, mouseY, scrollY);
        } else {
            scrollbar.scrolled(mouseX, mouseY, scrollY);
        }
        return true;
    }
}
