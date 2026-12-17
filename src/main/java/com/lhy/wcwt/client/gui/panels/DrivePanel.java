package com.lhy.wcwt.client.gui.panels;

import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.client.Point;
import appeng.client.gui.Icon;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.ITooltip;
import appeng.client.gui.widgets.Scrollbar;
import appeng.core.localization.GuiText;
import appeng.core.localization.Tooltips;
import appeng.items.storage.StorageCellTooltipComponent;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
import com.lhy.wcwt.compat.neoeco.NeoEcoDriveCompat;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveImportBookmarksPacket;
import com.lhy.wcwt.network.DriveListPacket;
import com.lhy.wcwt.network.DriveVisibleOrderPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Drive extension panel: lists every storage drive host (AE2 ME Drives, Extended Drives, optional Neo ECO AE
 * storage subsystems) as a single variable-height group matching its real slot count, and slides up a cell
 * workbench drawer for the right-clicked editable cell.
 */
public class DrivePanel extends ExtendedUIPanel implements ITooltip {
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_drive_panel.png");
    private static final ResourceLocation DRAWER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_cell_drawer.png");
    private static final ResourceLocation ECO_UPLOAD_ICON =
            ResourceLocation.fromNamespaceAndPath("neoecoae", "textures/gui/widget/upload.png");

    public static final int PANEL_W = 134;
    public static final int PANEL_H = 186;
    private static final int LIST_X = 4, LIST_Y = 16, LIST_W = DriveCardList.WIDTH, LIST_H = 160;
    private static final int SCROLL_STEP_PX = 18;
    private static final int DRAWER_H = 94;
    private static final int CONFIG_COLS = 6, CONFIG_ROWS = 3;
    private static final int[] BUTTON_X_5 = {65, 78, 91, 104, 117};
    private static final int[] BUTTON_X_6 = {59, 71, 83, 95, 107, 119};
    private static final long ANIM_MS = 160L;
    private static final int SELECTED = 0xFFFFC34D;
    private static final int DISABLED_SLOT_SHADE = 0x7A3A3E4C;

    @FunctionalInterface
    public interface PriorityOpener {
        void open(long pos, int priority);
    }

    private final Supplier<ItemStack> carried;
    private final Supplier<ScreenStyle> style;
    private final PriorityOpener priorityOpener;

    private final DriveCardList list = new DriveCardList(PANEL_TEXTURE);
    @Nullable
    private List<Long> lastSentVisibleOrder;
    private record Viewport(Object contents, int scroll, int height) {
    }

    /** The viewport that {@link #lastSentVisibleOrder} describes. */
    @Nullable
    private Viewport orderedViewport;
    private int lastListVisibleHeight = LIST_H;
    private String searchText = "";
    @Nullable
    private AETextField searchField;
    private Scrollbar listScrollbar;
    private Scrollbar configScrollbar;

    private boolean hasSelection;
    private long selectedPos;
    private int selectedSlot = -1;
    @Nullable
    private DriveCellDetailPacket detail;
    private final List<AEKey> localConfig = new ArrayList<>();
    private int draggedConfigIndex = -1;

    private float drawerProgress;
    private long lastAnimMs = Util.getMillis();

    private List<Component> currentTooltip = List.of();
    private Rect2i currentTooltipArea = new Rect2i(0, 0, 0, 0);
    private ItemStack hoveredCellStack = ItemStack.EMPTY;
    @Nullable
    private DriveListPacket.Cell hoveredCell;
    @Nullable
    private String hoveredDrawerCoords;

    public record ConfigDropTarget(int slotIndex, Rect2i area) {
    }

    public DrivePanel(int x, int y, Supplier<ItemStack> carried, Supplier<ScreenStyle> style,
                      PriorityOpener priorityOpener) {
        super(x, y, PANEL_W, PANEL_H);
        this.carried = carried;
        this.style = style;
        this.priorityOpener = priorityOpener;
    }

    @Override
    public void init() {
        children.clear();
        configureReturnButton(width - 111, -8, 20, 20);
        createReturnButton();

        var font = Minecraft.getInstance().font;
        searchField = new AETextField(style.get(), font, x + 44, y + 2, 64, 12);
        // AE2's screen-style factory disables vanilla's black EditBox fill under its own field texture.
        searchField.setBordered(false);
        searchField.setPlaceholder(Component.translatable("gui.wcwt.drive.search"));
        searchField.setMaxLength(48);
        searchField.setValue(searchText);
        searchField.setResponder(text -> {
            searchText = text;
            refilter();
        });

        listScrollbar = new Scrollbar(Scrollbar.SMALL);
        listScrollbar.setHeight(160);
        listScrollbar.setCaptureMouseWheel(false);
        configScrollbar = new Scrollbar(Scrollbar.SMALL);
        configScrollbar.setHeight(54);
        configScrollbar.setCaptureMouseWheel(false);
        updateListRange();
        updateConfigRange();
        reposition();
    }

    @Override
    public void setPosition(int x, int y) {
        super.setPosition(x, y);
        reposition();
    }

    private void reposition() {
        if (searchField != null) {
            searchField.move(new Point(x + 44, y + 2));
        }
        if (listScrollbar != null) {
            listScrollbar.setPosition(new Point(x + 118, y + 15));
        }
        if (configScrollbar != null) {
            configScrollbar.setPosition(new Point(x + 118, drawerTop() + 36));
        }
    }

    // ───────────────────────────── data ─────────────────────────────

    public void setDrives(List<DriveListPacket.Drive> drives) {
        list.setDrives(drives, searchText);
        updateListRange();
        syncVisibleDriveOrder();
        if (hasSelection && list.findCell(selectedPos, selectedSlot) == null) {
            closeDrawerLocal();
        }
    }

    public void setDetail(DriveCellDetailPacket packet) {
        if (packet.isClosed()) {
            detail = null;
            localConfig.clear();
            hasSelection = false;
            selectedSlot = -1;
            updateConfigRange();
            return;
        }
        boolean changedCell = !hasSelection || selectedPos != packet.pos() || selectedSlot != packet.slot();
        hasSelection = true;
        selectedPos = packet.pos();
        selectedSlot = packet.slot();
        detail = packet;
        localConfig.clear();
        localConfig.addAll(packet.config());
        updateConfigRange();
        if (changedCell && configScrollbar != null) {
            configScrollbar.setCurrentScroll(0);
        }
    }

    private void refilter() {
        list.setFilter(searchText);
        updateListRange();
        syncVisibleDriveOrder();
    }

    private void syncVisibleDriveOrder() {
        if (!visible) {
            return;
        }
        var viewport = new Viewport(list.contents(), scrollPixelOffset(), listBottom() - (y + LIST_Y));
        if (orderedViewport != null && orderedViewport.contents() == viewport.contents()
                && orderedViewport.scroll() == viewport.scroll() && orderedViewport.height() == viewport.height()) {
            return;
        }
        orderedViewport = viewport;
        var order = list.orderByVisibility(viewport.scroll(), viewport.height());
        if (!order.equals(lastSentVisibleOrder)) {
            lastSentVisibleOrder = order;
            PacketDistributor.sendToServer(new DriveVisibleOrderPacket(order));
        }
    }

    private int visibleListHeight() {
        return Math.max(1, listBottom() - (y + LIST_Y));
    }

    private void updateListRange() {
        if (listScrollbar != null) {
            int visibleH = visibleListHeight();
            lastListVisibleHeight = visibleH;
            int overflow = Math.max(0, list.height() - visibleH);
            int maxSteps = (overflow + SCROLL_STEP_PX - 1) / SCROLL_STEP_PX;
            listScrollbar.setRange(0, maxSteps, 1);
        }
    }

    private void updateConfigRange() {
        if (configScrollbar != null) {
            int rows = (localConfig.size() + CONFIG_COLS - 1) / CONFIG_COLS;
            configScrollbar.setRange(0, Math.max(0, rows - CONFIG_ROWS), 1);
        }
    }

    private void closeDrawerLocal() {
        if (hasSelection) {
            send(DriveActionPacket.Action.DESELECT, 0L, 0, 0, null);
        }
        hasSelection = false;
        selectedSlot = -1;
        detail = null;
        localConfig.clear();
        updateConfigRange();
    }

    public boolean isSearchFocused() {
        return visible && searchField != null && searchField.isFocused();
    }

    public boolean charTyped(char codePoint, int modifiers) {
        return isSearchFocused() && searchField.charTyped(codePoint, modifiers);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!isSearchFocused()) {
            return false;
        }
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER
                || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
            searchField.setFocused(false);
            return true;
        }
        searchField.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }

    // ───────────────────────────── geometry ─────────────────────────────

    private float eased() {
        float t = drawerProgress;
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    private int drawerTop() {
        return y + height - Math.round(DRAWER_H * eased());
    }

    private boolean drawerInteractive() {
        return hasSelection && drawerProgress > 0.6f;
    }

    public boolean isDrawerInteractive() {
        return visible && drawerInteractive();
    }

    public List<ConfigDropTarget> getConfigDropTargets() {
        if (!isDrawerInteractive() || localConfig.isEmpty()) {
            return List.of();
        }
        int dx = x;
        int dy = drawerTop();
        int scroll = configScroll();
        var targets = new ArrayList<ConfigDropTarget>(CONFIG_COLS * CONFIG_ROWS);
        for (int row = 0; row < CONFIG_ROWS; row++) {
            for (int col = 0; col < CONFIG_COLS; col++) {
                int idx = (scroll + row) * CONFIG_COLS + col;
                if (idx >= localConfig.size()) {
                    continue;
                }
                targets.add(new ConfigDropTarget(idx, new Rect2i(dx + 4 + 18 * col, dy + 37 + 18 * row, 16, 16)));
            }
        }
        return targets;
    }

    public void setConfigSlotFromKey(int idx, @Nullable AEKey key) {
        if (!isDrawerInteractive() || idx < 0 || idx >= localConfig.size()) {
            return;
        }
        localConfig.set(idx, key);
        send(DriveActionPacket.Action.CONFIG_SET, 0L, idx, 0, key);
    }

    private int listBottom() {
        return Math.min(y + LIST_Y + LIST_H, drawerTop());
    }

    private int scrollPixelOffset() {
        if (listScrollbar == null) {
            return 0;
        }
        int maxPx = Math.max(0, list.height() - visibleListHeight());
        return Math.min(maxPx, Math.max(0, listScrollbar.getCurrentScroll() * SCROLL_STEP_PX));
    }

    private int configScroll() {
        return configScrollbar != null ? configScrollbar.getCurrentScroll() : 0;
    }

    @Nullable
    private DriveCardList.Hit hitList(double mx, double my) {
        if (!in(mx, my, x + LIST_X, y + LIST_Y, LIST_W, listBottom() - (y + LIST_Y))) {
            return null;
        }
        return list.hitTest((int) mx - (x + LIST_X), (int) my - (y + LIST_Y), scrollPixelOffset());
    }

    private static boolean in(double mx, double my, int x0, int y0, int w, int h) {
        return mx >= x0 && mx < x0 + w && my >= y0 && my < y0 + h;
    }

    /** Matches AE2's {@code AEBaseScreen.renderSlotHighlight} cyan-bordered translucent highlight. */
    static void renderAeSlotHighlight(GuiGraphics g, int x, int y) {
        g.hLine(x, x + 16, y - 1, 0xFFDAFFFF);
        g.hLine(x - 1, x + 16, y + 16, 0xFFDAFFFF);
        g.vLine(x - 1, y - 2, y + 16, 0xFFDAFFFF);
        g.vLine(x + 16, y - 2, y + 16, 0xFFDAFFFF);
        g.fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x669CD3FF, 0x669CD3FF, 0);
    }

    // ───────────────────────────── rendering ─────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!visible) {
            currentTooltip = List.of();
            hoveredCellStack = ItemStack.EMPTY;
            hoveredCell = null;
            hoveredDrawerCoords = null;
            lastSentVisibleOrder = null;
            orderedViewport = null;
            return;
        }
        advanceAnimation();
        reposition();
        int visibleH = visibleListHeight();
        if (visibleH != lastListVisibleHeight) {
            updateListRange();
        }
        syncVisibleDriveOrder();
        currentTooltip = List.of();
        currentTooltipArea = new Rect2i(mouseX, mouseY, 1, 1);
        hoveredCellStack = ItemStack.EMPTY;
        hoveredCell = null;
        hoveredDrawerCoords = null;
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void advanceAnimation() {
        long now = Util.getMillis();
        float step = Math.min(1f, (now - lastAnimMs) / (float) ANIM_MS);
        lastAnimMs = now;
        float target = hasSelection ? 1f : 0f;
        if (drawerProgress < target) {
            drawerProgress = Math.min(target, drawerProgress + step);
        } else if (drawerProgress > target) {
            drawerProgress = Math.max(target, drawerProgress - step);
        }
    }

    @Override
    protected void renderBackground(GuiGraphics g) {
        g.blit(PANEL_TEXTURE, x, y, 0, 0, width, height, 256, 256);
    }

    @Override
    protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var font = Minecraft.getInstance().font;
        int textColor = WcwtTextRendering.defaultTextColor();
        WcwtTextRendering.drawString(g, font, Component.translatable("gui.wcwt.extended_ui.drive"),
                x + 4, y + 4, textColor, false);
        if (searchField != null) {
            searchField.render(g, mouseX, mouseY, partialTick);
        }

        int bottom = listBottom();
        if (bottom > y + LIST_Y) {
            g.enableScissor(x + LIST_X, y + LIST_Y, x + LIST_X + LIST_W, bottom);
            var hit = hitList(mouseX, mouseY);
            list.render(g, x + LIST_X, y + LIST_Y, bottom, scrollPixelOffset(), hit, textColor);
            list.renderMarkers(g, x + LIST_X, hit, hasSelection, selectedPos, selectedSlot, SELECTED);
            describe(hit);
            g.disableScissor();
        }
        if (listScrollbar != null) {
            listScrollbar.drawForegroundLayer(g, listScrollbar.getBounds(), new Point(mouseX, mouseY));
        }
        if (drawerProgress > 0f) {
            g.enableScissor(x, y, x + width, y + height);
            renderDrawer(g, mouseX, mouseY, textColor);
            g.disableScissor();
        }
    }

    private void describe(@Nullable DriveCardList.Hit hit) {
        if (hit == null) {
            return;
        }
        var card = hit.card();
        currentTooltipArea = new Rect2i(x + LIST_X + hit.x(), y + LIST_Y + hit.cardTop() + hit.y(),
                hit.width(), hit.height());
        switch (hit.part()) {
            case HEADER -> {
                var lines = new ArrayList<Component>(4);
                lines.add(card.name());
                lines.add(Component.literal(card.coords()).withStyle(ChatFormatting.AQUA));
                if (!card.drive().dimension().isEmpty()) {
                    lines.add(Component.literal(card.drive().dimension()).withStyle(ChatFormatting.GRAY));
                }
                lines.add(Component.translatable("gui.wcwt.drive.click_coords_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
                currentTooltip = lines;
            }
            case PRIORITY -> currentTooltip = List.of(Component.translatable("gui.ae2.Priority"),
                    Component.literal(String.valueOf(card.drive().priority())).withStyle(ChatFormatting.GRAY));
            case BYTES -> currentTooltip =
                    List.of(Component.translatable("gui.ae2.BytesUsed", card.bytesText()));
            case TYPES -> currentTooltip =
                    List.of(Component.translatable("gui.ae2.Types").append(": " + card.typesText()));
            case SLOT -> {
                var stack = card.stacks()[hit.slot()];
                if (!stack.isEmpty()) {
                    hoveredCellStack = stack;
                    hoveredCell = card.cell(hit.slot());
                }
            }
        }
    }

    public boolean renderRichTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (!visible || hoveredCellStack.isEmpty()) {
            return false;
        }
        var mc = Minecraft.getInstance();
        if (hoveredDrawerCoords != null) {
            var lines = new ArrayList<>(Screen.getTooltipFromItem(mc, hoveredCellStack));
            lines.add(Component.literal(hoveredDrawerCoords).withStyle(ChatFormatting.GRAY));
            g.renderTooltip(mc.font, lines, hoveredCellStack.getTooltipImage(), hoveredCellStack, mouseX, mouseY);
            return true;
        }
        if (hoveredCell == null) {
            return false;
        }
        if (hoveredCell.hasFullStack()) {
            var lines = new ArrayList<>(Screen.getTooltipFromItem(mc, hoveredCellStack));
            if (hoveredCell.editable()) {
                lines.add(Component.translatable("gui.wcwt.drive.cell_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
            g.renderTooltip(mc.font, lines, hoveredCellStack.getTooltipImage(), hoveredCellStack, mouseX, mouseY);
            return true;
        }
        // Compact fallback when a huge network exceeded the stack serialization budget.
        var rawLines = Screen.getTooltipFromItem(mc, hoveredCellStack);
        var lines = new ArrayList<Component>(rawLines.size() + 4);
        String zeroBytesText = hoveredCell.totalBytes() > 0
                ? Tooltips.bytesUsed(0, hoveredCell.totalBytes()).getString()
                : "";
        String zeroTypesText = hoveredCell.totalTypes() > 0
                ? Tooltips.typesUsed(0, hoveredCell.totalTypes()).getString()
                : "";
        int insertIndex = -1;
        for (var line : rawLines) {
            String s = line.getString();
            if ((!zeroBytesText.isEmpty() && s.equals(zeroBytesText))
                    || (!zeroTypesText.isEmpty() && s.equals(zeroTypesText))) {
                if (insertIndex < 0) {
                    insertIndex = lines.size();
                }
                continue;
            }
            lines.add(line);
        }
        var cellStats = new ArrayList<Component>();
        if (hoveredCell.totalBytes() > 0) {
            cellStats.add(Tooltips.bytesUsed(hoveredCell.usedBytes(), hoveredCell.totalBytes()));
            cellStats.add(Tooltips.typesUsed(hoveredCell.usedTypes(), hoveredCell.totalTypes()));
        }
        if (hoveredCell.preformatted()) {
            var mode = (hoveredCell.whitelist() ? GuiText.Included : GuiText.Excluded).text();
            var match = (hoveredCell.fuzzy() ? GuiText.Fuzzy : GuiText.Precise).text();
            cellStats.add(GuiText.Partitioned.withSuffix(" - ").append(mode).append(" ").append(match));
        }
        if (!cellStats.isEmpty()) {
            int at = insertIndex >= 0 ? insertIndex : Math.min(1, lines.size());
            lines.addAll(at, cellStats);
        }
        if (hoveredCell.editable()) {
            lines.add(Component.translatable("gui.wcwt.drive.cell_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
        Optional<TooltipComponent> image = (!hoveredCell.upgrades().isEmpty()
                || !hoveredCell.contentPreview().isEmpty())
                ? Optional.of(new StorageCellTooltipComponent(
                        hoveredCell.upgrades(), hoveredCell.contentPreview(), hoveredCell.hasMoreContent(), true))
                : hoveredCellStack.getTooltipImage();
        g.renderTooltip(mc.font, lines, image, hoveredCellStack, mouseX, mouseY);
        return true;
    }

    private void renderDrawer(GuiGraphics g, int mouseX, int mouseY, int textColor) {
        var font = Minecraft.getInstance().font;
        int dx = x;
        int dy = drawerTop();
        // List cards are scissored strictly above drawerTop(), so the drawer renders at normal depth (z=0)
        // and its 3D items (z=150) never poke through tooltips (z=400).
        g.blit(DRAWER_TEXTURE, dx, dy, 0, 0, width, DRAWER_H, 256, 256);
        WcwtTextRendering.drawString(g, font, Component.translatable("gui.wcwt.drive.workbench"),
                dx + 4, dy + 4, textColor, false);

        boolean interactive = drawerInteractive();
        var d = detail;
        ItemStack cutoffItem = d != null ? d.compressionCutoffItem() : ItemStack.EMPTY;
        boolean hasCutoff = !cutoffItem.isEmpty();
        int[] buttonXs = hasCutoff ? BUTTON_X_6 : BUTTON_X_5;
        Icon[] icons = {Icon.COG, Icon.CLEAR,
                d != null && d.copyKeep() ? Icon.COPY_MODE_ON : Icon.COPY_MODE_OFF,
                fuzzyIcon(d)};
        boolean ecoLoaded = NeoEcoDriveCompat.isLoaded();
        for (int i = 0; i < buttonXs.length; i++) {
            int bx = dx + buttonXs[i];
            int by = dy + 2;
            boolean hovered = interactive && in(mouseX, mouseY, bx, by, 12, 12);
            (hovered ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND)
                    .getBlitter().dest(bx, by, 12, 12).blit(g);
            if (i < 4) {
                float alpha = i == 3 && (d == null || !d.fuzzyAvailable()) ? 0.4f : 1f;
                icons[i].getBlitter().dest(bx + 1, by + 1, 10, 10).opacity(alpha).blit(g);
            } else if (i == 4) {
                if (ecoLoaded) {
                    g.blit(ECO_UPLOAD_ICON, bx + 1, by + 1, 10, 10, 0, 0, 16, 16, 16, 16);
                } else {
                    Icon.ARROW_UP.getBlitter().dest(bx + 1, by + 1, 10, 10).blit(g);
                }
            } else {
                var pose = g.pose();
                pose.pushPose();
                pose.translate(bx + 1, by + 1, 0);
                pose.scale(10.0F / 16.0F, 10.0F / 16.0F, 1.0F);
                g.renderItem(cutoffItem, 0, 0);
                pose.popPose();
            }
            if (hovered) {
                currentTooltip = buttonTooltip(i, d);
                currentTooltipArea = new Rect2i(bx, by, 12, 12);
            }
        }

        var cell = hasSelection ? list.findCell(selectedPos, selectedSlot) : null;
        var card = hasSelection ? list.find(selectedPos) : null;
        ItemStack drawerCellStack = ItemStack.EMPTY;
        if (d != null && !d.cellStack().isEmpty()) {
            drawerCellStack = d.cellStack();
        } else if (cell != null && card != null && selectedSlot >= 0 && selectedSlot < card.stacks().length) {
            drawerCellStack = card.stacks()[selectedSlot];
        }
        if (!drawerCellStack.isEmpty()) {
            g.renderItem(drawerCellStack, dx + 4, dy + 17);
            if (interactive && in(mouseX, mouseY, dx + 4, dy + 17, 16, 16)) {
                renderAeSlotHighlight(g, dx + 4, dy + 17);
                hoveredCellStack = drawerCellStack;
                hoveredCell = cell;
                hoveredDrawerCoords = card != null ? card.coords() : BlockPos.of(selectedPos).toShortString();
            }
        } else if (card != null && card.drive().ecoDrive() && ecoLoaded) {
            g.blit(DriveCardList.ECO_STORAGE_WIDGET, dx + 4, dy + 17, 0, 52, 16, 16, 256, 256);
        } else {
            Icon.BACKGROUND_STORAGE_CELL.getBlitter().dest(dx + 4, dy + 17).opacity(0.4f).blit(g);
        }

        int upgradeSlots = d != null ? d.upgrades().size() : 0;
        for (int i = 0; i < 4; i++) {
            int ux = dx + 25 + 18 * i;
            int uy = dy + 17;
            if (i >= upgradeSlots) {
                g.fill(ux, uy, ux + 16, uy + 16, DISABLED_SLOT_SHADE);
                continue;
            }
            var up = d.upgrades().get(i);
            if (up.isEmpty()) {
                Icon.BACKGROUND_UPGRADE.getBlitter().dest(ux, uy).opacity(0.4f).blit(g);
            } else {
                g.renderItem(up, ux, uy);
            }
            if (interactive && in(mouseX, mouseY, ux, uy, 16, 16)) {
                renderAeSlotHighlight(g, ux, uy);
                if (!up.isEmpty()) {
                    currentTooltip = Screen.getTooltipFromItem(Minecraft.getInstance(), up);
                    currentTooltipArea = new Rect2i(ux, uy, 16, 16);
                }
            }
        }

        if (d != null) {
            if (d.totalBytes() > 0) {
                double ratio = Math.min(1.0, (double) d.usedBytes() / d.totalBytes());
                boolean typesFull = d.totalTypes() > 0 && d.usedTypes() >= d.totalTypes();
                int level = ratio >= 0.95 || typesFull ? 2 : ratio >= 0.75 ? 1 : 0;
                int w = d.usedBytes() > 0 ? (int) Math.max(1, Math.round(19 * ratio)) : 0;
                if (w > 0) {
                    g.blit(DRAWER_TEXTURE, dx + 104, dy + 21, 0, 100 + 10 * level, w, 8, 256, 256);
                }
            } else if (d.infiniteFull()) {
                g.blit(DRAWER_TEXTURE, dx + 104, dy + 21, 0, 100, 19, 8, 256, 256);
            }
        }
        if (interactive && d != null && in(mouseX, mouseY, dx + 102, dy + 19, 26, 12)) {
            if (d.totalBytes() > 0) {
                currentTooltip = List.of(
                        Component.translatable("gui.ae2.BytesUsed", d.usedBytes() + " / " + d.totalBytes()),
                        Component.translatable("gui.ae2.Types").append(": " + d.usedTypes() + " / " + d.totalTypes()));
            } else if (d.infiniteFull()) {
                currentTooltip = List.of(
                        Component.translatable("gui.ae2.BytesUsed", "∞"),
                        Component.translatable("gui.ae2.Types").append(": ∞"));
            } else {
                currentTooltip = List.of(
                        Component.translatable("gui.ae2.BytesUsed", "0 / 0"),
                        Component.translatable("gui.ae2.Types").append(": 0 / 0"));
            }
            currentTooltipArea = new Rect2i(dx + 102, dy + 19, 26, 12);
        }

        int scroll = configScroll();
        for (int row = 0; row < CONFIG_ROWS; row++) {
            for (int col = 0; col < CONFIG_COLS; col++) {
                int idx = (scroll + row) * CONFIG_COLS + col;
                int sx = dx + 4 + 18 * col;
                int sy = dy + 37 + 18 * row;
                if (idx >= localConfig.size()) {
                    // Match vanilla AE2 CellWorkbenchScreen: dim/gray out disabled partition slots.
                    g.fill(sx, sy, sx + 16, sy + 16, DISABLED_SLOT_SHADE);
                    continue;
                }
                var key = localConfig.get(idx);
                if (key != null) {
                    g.renderItem(key.wrapForDisplayOrFilter(), sx, sy);
                }
                if (idx == draggedConfigIndex && interactive) {
                    g.renderOutline(sx, sy, 16, 16, SELECTED);
                }
                if (interactive && in(mouseX, mouseY, sx, sy, 16, 16)) {
                    renderAeSlotHighlight(g, sx, sy);
                    if (key != null) {
                        currentTooltip = key.wrapForDisplayOrFilter().getTooltipLines(
                                net.minecraft.world.item.Item.TooltipContext.EMPTY, Minecraft.getInstance().player,
                                Minecraft.getInstance().options.advancedItemTooltips
                                        ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL);
                        currentTooltipArea = new Rect2i(sx, sy, 16, 16);
                    }
                }
            }
        }

        if (configScrollbar != null) {
            configScrollbar.drawForegroundLayer(g, configScrollbar.getBounds(), new Point(mouseX, mouseY));
        }
    }

    private static Icon fuzzyIcon(@Nullable DriveCellDetailPacket d) {
        if (d == null) {
            return Icon.FUZZY_IGNORE;
        }
        return switch (fuzzyMode(d)) {
            case PERCENT_25 -> Icon.FUZZY_PERCENT_25;
            case PERCENT_50 -> Icon.FUZZY_PERCENT_50;
            case PERCENT_75 -> Icon.FUZZY_PERCENT_75;
            case PERCENT_99 -> Icon.FUZZY_PERCENT_99;
            case IGNORE_ALL -> Icon.FUZZY_IGNORE;
        };
    }

    private static FuzzyMode fuzzyMode(DriveCellDetailPacket d) {
        var values = FuzzyMode.values();
        return d.fuzzyMode() >= 0 && d.fuzzyMode() < values.length ? values[d.fuzzyMode()] : FuzzyMode.IGNORE_ALL;
    }

    private static List<Component> buttonTooltip(int i, @Nullable DriveCellDetailPacket d) {
        return switch (i) {
            case 0 -> List.of(Component.translatable("gui.tooltips.ae2.PartitionStorage"),
                    Component.translatable("gui.tooltips.ae2.PartitionStorageHint").withStyle(ChatFormatting.GRAY));
            case 1 -> List.of(Component.translatable("gui.tooltips.ae2.Clear"));
            case 2 -> List.of(Component.translatable("gui.ae2.CopyMode"),
                    Component.translatable("gui.ae2.CopyModeDesc").withStyle(ChatFormatting.GRAY));
            case 3 -> {
                String key = d == null ? "gui.tooltips.ae2.FZIgnoreAll" : switch (fuzzyMode(d)) {
                    case PERCENT_25 -> "gui.tooltips.ae2.FZPercent_25";
                    case PERCENT_50 -> "gui.tooltips.ae2.FZPercent_50";
                    case PERCENT_75 -> "gui.tooltips.ae2.FZPercent_75";
                    case PERCENT_99 -> "gui.tooltips.ae2.FZPercent_99";
                    case IGNORE_ALL -> "gui.tooltips.ae2.FZIgnoreAll";
                };
                yield List.of(Component.translatable("gui.tooltips.ae2.FuzzyMode"),
                        Component.translatable(key).withStyle(ChatFormatting.GRAY));
            }
            case 4 -> List.of(Component.translatable("gui.wcwt.drive.import_bookmarks"),
                    Component.translatable("gui.wcwt.drive.import_bookmarks_hint").withStyle(ChatFormatting.GRAY));
            default -> {
                ItemStack cutoff = d != null ? d.compressionCutoffItem() : ItemStack.EMPTY;
                if (cutoff.isEmpty()) {
                    yield List.of(Component.translatable("gui.tooltips.megacells.CompressionCutoff"));
                }
                yield List.of(Component.translatable("gui.tooltips.megacells.CompressionCutoff"),
                        cutoff.getHoverName().copy().withStyle(ChatFormatting.GRAY));
            }
        };
    }

    // ───────────────────────────── input ─────────────────────────────

    private void send(DriveActionPacket.Action action, long pos, int slot, int value, @Nullable AEKey key) {
        PacketDistributor.sendToServer(new DriveActionPacket(action, pos, slot, value, key));
    }

    public boolean isMouseOverPanel(double mx, double my) {
        return visible && in(mx, my, x, y, width, height);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible) {
            return false;
        }
        if (returnButton != null && returnButton.mouseClicked(mx, my, button)) {
            return true;
        }
        boolean prevHasSelection = hasSelection;
        long prevSelectedPos = selectedPos;
        int prevSelectedSlot = selectedSlot;
        if (hasSelection && drawerProgress > 0f
                && !in(mx, my, x, drawerTop(), width, y + height - drawerTop())) {
            closeDrawerLocal();
        }
        var point = new Point((int) mx, (int) my);
        if (searchField != null) {
            boolean over = searchField.isMouseOver(mx, my);
            searchField.setFocused(over);
            if (over) {
                if (button == 1) {
                    searchField.setValue("");
                } else {
                    searchField.mouseClicked(mx, my, button);
                }
                return true;
            }
        }
        if (!in(mx, my, x, y, width, height)) {
            return false;
        }
        if (drawerProgress > 0f && my >= drawerTop()) {
            if (drawerInteractive()) {
                if (configScrollbar != null && hits(configScrollbar, mx, my)
                        && configScrollbar.onMouseDown(point, button)) {
                    return true;
                }
                clickDrawer(mx, my, button);
            }
            return true;
        }
        if (listScrollbar != null && hits(listScrollbar, mx, my) && listScrollbar.onMouseDown(point, button)) {
            return true;
        }
        var hit = hitList(mx, my);
        if (hit != null) {
            clickCard(hit, button, prevHasSelection && prevSelectedPos == hit.card().pos()
                    && prevSelectedSlot == hit.slot());
        }
        return true;
    }

    private void clickCard(DriveCardList.Hit hit, int button, boolean wasSelected) {
        long pos = hit.card().pos();
        switch (hit.part()) {
            case PRIORITY -> {
                if (button == 0) {
                    priorityOpener.open(pos, hit.card().drive().priority());
                }
            }
            case HEADER -> {
                if (button == 0) {
                    send(DriveActionPacket.Action.CHAT_COORDS, pos, 0, 0, null);
                    playClick();
                }
            }
            case SLOT -> {
                var cell = hit.card().cell(hit.slot());
                if (button == 1 && !cell.isEmpty() && carried.get().isEmpty()) {
                    // Right-clicking the selected cell only closes it, which mouseClicked already did.
                    if (!wasSelected && cell.editable()) {
                        select(pos, hit.slot());
                    }
                } else if (button == 0 || button == 1) {
                    send(DriveActionPacket.Action.CELL_CLICK, pos, hit.slot(), Screen.hasShiftDown() ? 1 : 0, null);
                }
            }
            case BYTES, TYPES -> {
            }
        }
    }

    private void select(long pos, int slot) {
        hasSelection = true;
        selectedPos = pos;
        selectedSlot = slot;
        detail = null;
        localConfig.clear();
        updateConfigRange();
        send(DriveActionPacket.Action.SELECT, pos, slot, 0, null);
    }

    private void clickDrawer(double mx, double my, int button) {
        int dy = drawerTop();
        boolean hasCutoff = detail != null && !detail.compressionCutoffItem().isEmpty();
        int[] buttonXs = hasCutoff ? BUTTON_X_6 : BUTTON_X_5;
        for (int i = 0; i < buttonXs.length; i++) {
            if (in(mx, my, x + buttonXs[i], dy + 2, 12, 12)) {
                switch (i) {
                    case 0 -> send(DriveActionPacket.Action.PARTITION, 0L, 0, 0, null);
                    case 1 -> send(DriveActionPacket.Action.CLEAR, 0L, 0, 0, null);
                    case 2 -> send(DriveActionPacket.Action.COPY_MODE, 0L, 0, 0, null);
                    case 3 -> {
                        if (detail != null && detail.fuzzyAvailable()) {
                            send(DriveActionPacket.Action.FUZZY, 0L, 0, button == 1 ? -1 : 1, null);
                        }
                    }
                    case 4 -> {
                        var bookmarks = WcwtJeiBookmarkKeys.getBookmarkKeys();
                        if (!bookmarks.isEmpty()) {
                            PacketDistributor.sendToServer(new DriveImportBookmarksPacket(bookmarks));
                        }
                    }
                    default -> send(DriveActionPacket.Action.COMPRESSION_CUTOFF, 0L, 0, button == 1 ? -1 : 1, null);
                }
                playClick();
                return;
            }
        }
        int upgradeSlots = detail != null ? detail.upgrades().size() : 0;
        for (int i = 0; i < Math.min(4, upgradeSlots); i++) {
            if (in(mx, my, x + 25 + 18 * i, dy + 17, 16, 16)) {
                send(DriveActionPacket.Action.UPGRADE_CLICK, 0L, i, 0, null);
                return;
            }
        }
        if (in(mx, my, x + 4, dy + 37, CONFIG_COLS * 18, CONFIG_ROWS * 18)) {
            int col = ((int) mx - (x + 4)) / 18;
            int row = ((int) my - (dy + 37)) / 18;
            int idx = (configScroll() + row) * CONFIG_COLS + col;
            if (idx < 0 || idx >= localConfig.size()) {
                return;
            }
            AEKey key = null;
            var held = carried.get();
            if (button == 0 && !held.isEmpty()) {
                key = AEItemKey.of(held);
            }
            localConfig.set(idx, key);
            draggedConfigIndex = idx;
            send(DriveActionPacket.Action.CONFIG_SET, 0L, idx, 0, key);
        }
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!visible) {
            return false;
        }
        var point = new Point((int) mx, (int) my);
        if (listScrollbar != null) {
            listScrollbar.onMouseUp(point, button);
        }
        if (configScrollbar != null) {
            configScrollbar.onMouseUp(point, button);
        }
        if (returnButton != null && returnButton.isMouseOver(mx, my) && returnButton.mouseReleased(mx, my, button)) {
            return true;
        }
        draggedConfigIndex = -1;
        // Swallow releases over the panel so vanilla never treats them as "dropped outside the window".
        return in(mx, my, x, y, width, height);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        if (!visible) {
            return false;
        }
        var point = new Point((int) mx, (int) my);
        if (drawerInteractive() && button == 0 && !carried.get().isEmpty()
                && in(mx, my, x + 4, drawerTop() + 37, CONFIG_COLS * 18, CONFIG_ROWS * 18)) {
            int col = ((int) mx - (x + 4)) / 18;
            int row = ((int) my - (drawerTop() + 37)) / 18;
            int idx = (configScroll() + row) * CONFIG_COLS + col;
            if (idx >= 0 && idx < localConfig.size() && idx != draggedConfigIndex) {
                AEKey key = AEItemKey.of(carried.get());
                localConfig.set(idx, key);
                draggedConfigIndex = idx;
                send(DriveActionPacket.Action.CONFIG_SET, 0L, idx, 0, key);
            }
            return true;
        }
        if (listScrollbar != null && listScrollbar.onMouseDrag(point, button)) {
            return true;
        }
        return configScrollbar != null && configScrollbar.onMouseDrag(point, button);
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        if (!visible || !in(mx, my, x, y, width, height)) {
            return false;
        }
        var point = new Point((int) mx, (int) my);
        if (drawerProgress > 0f && my >= drawerTop()) {
            if (configScrollbar != null && drawerInteractive()) {
                configScrollbar.onMouseWheel(point, delta);
            }
            return true;
        }
        if (listScrollbar != null) {
            listScrollbar.onMouseWheel(point, delta);
        }
        return true;
    }

    private static boolean hits(Scrollbar sb, double mx, double my) {
        var b = sb.getBounds();
        return mx >= b.getX() && mx < b.getX() + b.getWidth() && my >= b.getY() && my < b.getY() + b.getHeight();
    }

    @Override
    public List<Component> getTooltipMessage() {
        return currentTooltip;
    }

    @Override
    public Rect2i getTooltipArea() {
        return currentTooltipArea;
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return visible && !currentTooltip.isEmpty();
    }
}
