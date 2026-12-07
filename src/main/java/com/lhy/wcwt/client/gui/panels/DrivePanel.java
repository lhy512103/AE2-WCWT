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
import appeng.core.definitions.AEBlocks;
import appeng.core.localization.GuiText;
import appeng.core.localization.Tooltips;
import appeng.items.storage.StorageCellTooltipComponent;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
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
            com.lhy.wcwt.util.ResourceLocationCompat.id("ae2", "textures/guis/wcwt/wcwt_drive_panel.png");
    private static final ResourceLocation DRAWER_TEXTURE =
            com.lhy.wcwt.util.ResourceLocationCompat.id("ae2", "textures/guis/wcwt/wcwt_cell_drawer.png");
    private static final ResourceLocation WCWT_STATES =
            com.lhy.wcwt.util.ResourceLocationCompat.id("ae2", "textures/guis/wcwt/wcwt_states.png");
    /** 1.20 风格模糊匹配图标（10×10，原生尺寸绘制）：忽略、25%、50%、75%、99%。 */
    private static final int[][] CLASSIC_FUZZY_UV = {{192, 176}, {208, 176}, {224, 176}, {240, 176}, {0, 208}};
    private static final ResourceLocation ECO_UPLOAD_ICON =
            com.lhy.wcwt.util.ResourceLocationCompat.id("neoecoae", "textures/gui/widget/upload.png");
    private static final ResourceLocation ECO_STORAGE_WIDGET =
            com.lhy.wcwt.util.ResourceLocationCompat.id("neoecoae", "textures/guis/storage/storage_widget.png");

    public static final int PANEL_W = 134;
    public static final int PANEL_H = 186;
    private static final int LIST_X = 4, LIST_Y = 16, LIST_W = 111, LIST_H = 160;
    private static final int CARD_U = 136, CARD_V = 0, CARD_W = 111;
    private static final int CARD_HEADER_H = 14;
    private static final int CARD_BOTTOM_PAD = 3;
    private static final int SLOT_COLS = 5;
    private static final int SLOT_PITCH = 18;
    private static final int SCROLL_STEP_PX = 18;
    private static final int DRAWER_H = 94;
    private static final int CONFIG_COLS = 6, CONFIG_ROWS = 3;
    private static final int[] BUTTON_X_5 = {65, 78, 91, 104, 117};
    private static final int[] BUTTON_X_6 = {59, 71, 83, 95, 107, 119};
    private static final long ANIM_MS = 160L;
    private static final int SELECTED = 0xFFFFC34D;
    private static final int DISABLED_SLOT_SHADE = 0x7A3A3E4C;
    /** 当前帧是否使用 1.20.1 原版斜面边框（非 1.21 风格资源包且非暗色主题）。 */
    private boolean classicBevel;
    private static final int HIT_PRIORITY = -1;
    private static final int HIT_HEADER = -2;

    @FunctionalInterface
    public interface PriorityOpener {
        void open(long pos, int priority);
    }

    private record Card(DriveListPacket.Drive drive, ItemStack[] stacks, ItemStack iconStack,
                        Component name, String coords, String search, int rows, int height) {
    }

    private final Supplier<ItemStack> carried;
    private final Supplier<ScreenStyle> style;
    private final PriorityOpener priorityOpener;

    private List<Card> allCards = List.of();
    private List<Card> cards = List.of();
    @Nullable
    private List<Long> lastSentVisibleOrder;
    private int totalListHeight;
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
    @Nullable
    private ItemStack defaultDriveIconStack;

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
        var sorted = new ArrayList<>(drives);
        sorted.sort(Comparator.comparingInt(DriveListPacket.Drive::priority).reversed()
                .thenComparingLong(DriveListPacket.Drive::pos));
        if (defaultDriveIconStack == null) {
            defaultDriveIconStack = AEBlocks.DRIVE.stack();
        }
        var built = new ArrayList<Card>(sorted.size());
        for (var drive : sorted) {
            int slotCount = drive.cells().size();
            var stacks = new ItemStack[slotCount];
            var search = new StringBuilder();
            ItemStack iconStack = drive.blockIcon().isEmpty() ? defaultDriveIconStack : drive.blockIcon();
            Component name;
            if (!drive.name().isEmpty()) {
                name = Component.literal(drive.name());
            } else if (!drive.blockIcon().isEmpty()) {
                name = drive.blockIcon().getHoverName();
            } else {
                name = Component.translatable("block.ae2.drive");
            }
            search.append(name.getString());
            var pos = BlockPos.of(drive.pos());
            String coords = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            search.append(' ').append(coords);
            for (int i = 0; i < slotCount; i++) {
                var cell = drive.cells().get(i);
                if (cell.isEmpty()) {
                    stacks[i] = ItemStack.EMPTY;
                } else {
                    stacks[i] = !cell.stack().isEmpty() ? cell.stack() : new ItemStack(cell.item());
                    search.append(' ').append(stacks[i].getHoverName().getString());
                }
            }
            int rows = Math.max(1, (slotCount + SLOT_COLS - 1) / SLOT_COLS);
            int cardHeight = CARD_HEADER_H + rows * SLOT_PITCH + CARD_BOTTOM_PAD;
            built.add(new Card(drive, stacks, iconStack, name, coords,
                    search.toString(), rows, cardHeight));
        }
        allCards = built;
        refilter();
        if (hasSelection && findCell(selectedPos, selectedSlot) == null) {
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
        String needle = searchText.trim();
        if (needle.isEmpty()) {
            cards = allCards;
        } else {
            var filtered = new ArrayList<Card>();
            for (var card : allCards) {
                if (JecSearchCompat.contains(card.search(), needle)) {
                    filtered.add(card);
                }
            }
            cards = filtered;
        }
        int total = 0;
        for (var card : cards) {
            total += card.height();
        }
        totalListHeight = total;
        updateListRange();
        syncVisibleDriveOrder();
    }

    private void syncVisibleDriveOrder() {
        if (!visible) {
            return;
        }
        int visibleTop = y + LIST_Y;
        int visibleBottom = listBottom();
        int cursorY = visibleTop - scrollPixelOffset();
        var inViewport = new ArrayList<Long>(cards.size());
        var remaining = new ArrayList<Long>(cards.size());
        for (var card : cards) {
            int top = cursorY;
            int bottom = top + card.height();
            cursorY = bottom;
            if (bottom > visibleTop && top < visibleBottom) {
                inViewport.add(card.drive().pos());
            } else {
                remaining.add(card.drive().pos());
            }
        }
        var ordered = new ArrayList<Long>(cards.size());
        ordered.addAll(inViewport);
        ordered.addAll(remaining);
        if (!ordered.equals(lastSentVisibleOrder)) {
            lastSentVisibleOrder = List.copyOf(ordered);
            com.lhy.wcwt.network.ModNetworking.sendToServer(new DriveVisibleOrderPacket(ordered));
        }
    }

    private int visibleListHeight() {
        return Math.max(1, listBottom() - (y + LIST_Y));
    }

    private void updateListRange() {
        if (listScrollbar != null) {
            int visibleH = visibleListHeight();
            lastListVisibleHeight = visibleH;
            int overflow = Math.max(0, totalListHeight - visibleH);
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

    @Nullable
    private Card findCard(long pos) {
        for (var card : allCards) {
            if (card.drive().pos() == pos) {
                return card;
            }
        }
        return null;
    }

    @Nullable
    private DriveListPacket.Cell findCell(long pos, int slot) {
        var card = findCard(pos);
        if (card == null || slot < 0 || slot >= card.drive().cells().size()) {
            return null;
        }
        var cell = card.drive().cells().get(slot);
        return cell.isEmpty() ? null : cell;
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
        int maxPx = Math.max(0, totalListHeight - visibleListHeight());
        return Math.min(maxPx, Math.max(0, listScrollbar.getCurrentScroll() * SCROLL_STEP_PX));
    }

    private int configScroll() {
        return configScrollbar != null ? configScrollbar.getCurrentScroll() : 0;
    }

    /** {cardIndex, slot} where slot -1 = priority button, -2 = header, 0..N-1 = cell slot, or null. */
    @Nullable
    private int[] hitList(double mx, double my) {
        if (mx < x + LIST_X || mx >= x + LIST_X + LIST_W || my < y + LIST_Y || my >= listBottom()) {
            return null;
        }
        int relX = (int) mx - (x + LIST_X);
        int cursorY = y + LIST_Y - scrollPixelOffset();
        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            int cardTop = cursorY;
            int cardBottom = cardTop + card.height();
            cursorY = cardBottom;
            if (my < cardTop || my >= cardBottom) {
                continue;
            }
            int relY = (int) my - cardTop;
            if (relX >= 99 && relX < 109 && relY >= 1 && relY < 11) {
                return new int[] {i, HIT_PRIORITY};
            }
            if (relX >= 2 && relX < 98 && relY >= 1 && relY < 13) {
                return new int[] {i, HIT_HEADER};
            }
            int gridH = card.rows() * SLOT_PITCH;
            if (relX >= 3 && relX < 3 + SLOT_COLS * SLOT_PITCH && relY >= 15 && relY < 15 + gridH) {
                int localX = relX - 3;
                int localY = relY - 15;
                if (localX % SLOT_PITCH < 16 && localY % SLOT_PITCH < 16) {
                    int col = localX / SLOT_PITCH;
                    int row = localY / SLOT_PITCH;
                    int slot = row * SLOT_COLS + col;
                    if (slot < card.drive().cells().size()) {
                        return new int[] {i, slot};
                    }
                }
            }
            return null;
        }
        return null;
    }

    private static boolean in(double mx, double my, int x0, int y0, int w, int h) {
        return mx >= x0 && mx < x0 + w && my >= y0 && my < y0 + h;
    }

    /** Matches AE2's {@code AEBaseScreen.renderSlotHighlight} cyan-bordered translucent highlight. */
    private void renderAeSlotHighlight(GuiGraphics g, int x, int y) {
        if (classicBevel) {
            // 1.20 原版：与 vanilla 槽位悬停一致的半透明白色覆盖。
            g.fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x80FFFFFF, 0x80FFFFFF, 0);
            return;
        }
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
        classicBevel = !(isLight(textColor) || com.lhy.wcwt.client.gui.WcwtAe2Textures.usingThemedExtraPanels());
        WcwtTextRendering.drawString(g, font, Component.translatable("gui.wcwt.extended_ui.drive"),
                x + 4, y + 4, textColor, false);
        if (searchField != null) {
            searchField.render(g, mouseX, mouseY, partialTick);
        }

        int bottom = listBottom();
        if (bottom > y + LIST_Y) {
            g.enableScissor(x + LIST_X, y + LIST_Y, x + LIST_X + LIST_W, bottom);
            renderCards(g, mouseX, mouseY, textColor, bottom);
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

    private void renderCards(GuiGraphics g, int mouseX, int mouseY, int textColor, int visibleBottom) {
        var font = Minecraft.getInstance().font;
        boolean darkTheme = isLight(textColor);
        // 1.20.1 默认风格用 AE2 原版灰阶；启用 1.21 风格资源包时沿用 1.21.1 的蓝灰配色。
        boolean modernStyle = darkTheme || com.lhy.wcwt.client.gui.WcwtAe2Textures.usingThemedExtraPanels();
        int nameColor = darkTheme ? 0xFFE0E0E6 : modernStyle ? 0xFF303038 : 0xFF404040;
        int borderColor = darkTheme ? 0xFF9EA4B8 : modernStyle ? 0xFFF2F2F2 : 0xFFFFFFFF;
        int bodyBgColor = darkTheme ? 0xFF3E4250 : modernStyle ? 0xFF8C92A8 : 0xFFB7B7B7;
        int slotBgColor = darkTheme ? 0xFF565B6C : modernStyle ? 0xFFADB0C4 : 0xFF8B8B8B;
        int dividerColor = darkTheme ? 0xFF282B36 : modernStyle ? 0xFF696D88 : 0xFF8B8B8B;
        classicBevel = !modernStyle;
        boolean ecoLoaded = false;

        int visibleTop = y + LIST_Y;
        int cursorY = visibleTop - scrollPixelOffset();
        var hit = hitList(mouseX, mouseY);
        for (int index = 0; index < cards.size(); index++) {
            var card = cards.get(index);
            int cx = x + LIST_X;
            int cy = cursorY;
            int ch = card.height();
            cursorY += ch;
            if (cy + ch <= visibleTop) {
                continue;
            }
            if (cy >= visibleBottom) {
                break;
            }

            // Header bar from panel atlas + dynamic-height body background.
            g.blit(PANEL_TEXTURE, cx, cy, CARD_U, CARD_V, CARD_W, CARD_HEADER_H, 256, 256);
            g.fill(cx, cy + CARD_HEADER_H, cx + CARD_W, cy + ch - 1, bodyBgColor);
            g.hLine(cx, cx + CARD_W - 1, cy + ch - 1, dividerColor);

            // Render 3D Drive / ECO Storage System icon on the left of the card header.
            var iconPose = g.pose();
            iconPose.pushPose();
            iconPose.translate(cx + 2, cy + 2, 0);
            iconPose.scale(10.0F / 16.0F, 10.0F / 16.0F, 1.0F);
            g.renderItem(card.iconStack(), 0, 0);
            iconPose.popPose();

            float scale = WcwtTextRendering.isEnglish() ? WcwtTextRendering.ENGLISH_SCALE : 1f;
            int nameMax = 84;
            String name = card.name().getString();
            if (font.width(name) * scale > nameMax) {
                name = font.plainSubstrByWidth(name, Math.max(1, (int) (nameMax / scale) - font.width("…"))) + "…";
            }
            WcwtTextRendering.drawString(g, font, name, cx + 13, cy + 3, nameColor, false);

            if (hit != null && hit[0] == index && hit[1] == HIT_HEADER) {
                var headerTip = new ArrayList<Component>(4);
                headerTip.add(card.name());
                headerTip.add(Component.literal(card.coords()).withStyle(ChatFormatting.AQUA));
                if (!card.drive().dimension().isEmpty()) {
                    headerTip.add(Component.literal(card.drive().dimension()).withStyle(ChatFormatting.GRAY));
                }
                headerTip.add(Component.translatable("gui.wcwt.drive.click_coords_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
                currentTooltip = headerTip;
                currentTooltipArea = new Rect2i(cx + 2, cy + 1, 96, 12);
            }

            boolean prioHover = hit != null && hit[0] == index && hit[1] == HIT_PRIORITY;
            var bg = prioHover ? Icon.TAB_BUTTON_BACKGROUND_FOCUS : Icon.TAB_BUTTON_BACKGROUND;
            bg.getBlitter().dest(cx + 99, cy + 1, 10, 10).blit(g);
            Icon.WRENCH.getBlitter().dest(cx + 100, cy + 2, 8, 8).blit(g);
            if (prioHover) {
                currentTooltip = List.of(Component.translatable("gui.ae2.Priority"),
                        Component.literal(String.valueOf(card.drive().priority())).withStyle(ChatFormatting.GRAY));
                currentTooltipArea = new Rect2i(cx + 99, cy + 1, 10, 10);
            }

            long usedBytes = 0, totalBytes = 0, usedTypes = 0, totalTypes = 0;
            boolean hasInfiniteCell = false;
            int slotCount = card.drive().cells().size();
            boolean useEcoSlotBg = card.drive().ecoDrive() && ecoLoaded;
            for (int slot = 0; slot < slotCount; slot++) {
                int sx = cx + 3 + SLOT_PITCH * (slot % SLOT_COLS);
                int sy = cy + 15 + SLOT_PITCH * (slot / SLOT_COLS);
                // Draw slot background cell square.
                g.fill(sx, sy, sx + 16, sy + 16, slotBgColor);

                var stack = card.stacks()[slot];
                var cell = card.drive().cells().get(slot);
                if (stack.isEmpty()) {
                    if (useEcoSlotBg) {
                        g.blit(ECO_STORAGE_WIDGET, sx, sy, 0, 52, 16, 16, 256, 256);
                    } else {
                        Icon.BACKGROUND_STORAGE_CELL.getBlitter().dest(sx, sy).opacity(0.4f).blit(g);
                    }
                } else {
                    g.renderItem(stack, sx, sy);
                    usedBytes += cell.usedBytes();
                    totalBytes += cell.totalBytes();
                    usedTypes += cell.usedTypes();
                    totalTypes += cell.totalTypes();
                    if (cell.infiniteFull()) {
                        hasInfiniteCell = true;
                    }
                    drawCellUsage(g, sx, sy, cell);
                }
                boolean selected = hasSelection && selectedPos == card.drive().pos() && selectedSlot == slot;
                boolean hovered = hit != null && hit[0] == index && hit[1] == slot;
                if (selected) {
                    var pose = g.pose();
                    pose.pushPose();
                    pose.translate(0, 0, 210);
                    g.renderOutline(sx - 1, sy - 1, 18, 18, SELECTED);
                    pose.popPose();
                }
                if (hovered) {
                    renderAeSlotHighlight(g, sx, sy);
                }
                if (hovered && !stack.isEmpty()) {
                    hoveredCellStack = stack;
                    hoveredCell = cell;
                    hoveredDrawerCoords = null;
                }
            }

            // Tight dynamic white border hugging ONLY the actual slots (zero bottom/right gap).
            drawTightSlotGridBorder(g, cx, cy, slotCount, borderColor);
            if (classicBevel) {
                // AE2 1.20 的凹陷槽位：左上暗边、右下亮边。
                drawClassicSlotBevel(g, cx, cy, slotCount);
            }

            // Two vertical usage bars on the right, pixel-for-pixel matching the white border height.
            int barTop = cy + 14;
            int barOuterH = card.rows() * SLOT_PITCH;
            drawVerticalBar(g, cx + 96, barTop, barOuterH, borderColor,
                    totalBytes > 0 ? (double) usedBytes / totalBytes : (hasInfiniteCell ? 1.0 : 0.0),
                    true, hasInfiniteCell && totalBytes <= 0);
            drawVerticalBar(g, cx + 103, barTop, barOuterH, borderColor,
                    totalTypes > 0 ? (double) usedTypes / totalTypes : (hasInfiniteCell ? 1.0 : 0.0),
                    false, hasInfiniteCell && totalTypes <= 0);

            if (mouseY >= visibleTop && mouseY < visibleBottom) {
                if (in(mouseX, mouseY, cx + 96, barTop, 5, barOuterH)) {
                    String bytesStr = totalBytes > 0 ? (usedBytes + " / " + totalBytes) : (hasInfiniteCell ? "∞" : "0 / 0");
                    currentTooltip = List.of(Component.translatable("gui.ae2.BytesUsed", bytesStr));
                    currentTooltipArea = new Rect2i(cx + 96, barTop, 5, barOuterH);
                } else if (in(mouseX, mouseY, cx + 103, barTop, 5, barOuterH)) {
                    String typesStr = totalTypes > 0 ? (usedTypes + " / " + totalTypes) : (hasInfiniteCell ? "∞" : "0 / 0");
                    currentTooltip = List.of(Component.translatable("gui.ae2.Types").append(": " + typesStr));
                    currentTooltipArea = new Rect2i(cx + 103, barTop, 5, barOuterH);
                }
            }
        }
    }

    /**
     * Draws a tight 1px white outline around exactly {@code slotCount} slots arranged in 5-column rows.
     * Supports single partial rows (e.g. 3 slots -> 54x18), full rectangles, and multi-row stepped polygons
     * (e.g. 13 slots -> 5+5+3).
     */
    private static void drawTightSlotGridBorder(GuiGraphics g, int cx, int cy, int slotCount, int borderColor) {
        if (slotCount <= 0) {
            return;
        }
        int rows = (slotCount + SLOT_COLS - 1) / SLOT_COLS;
        int lastCols = slotCount % SLOT_COLS == 0 ? SLOT_COLS : slotCount % SLOT_COLS;
        int left = cx + 2;
        int top = cy + 14;
        int bottom = cy + 14 + rows * SLOT_PITCH - 1;
        if (rows == 1) {
            int w = lastCols * SLOT_PITCH;
            g.renderOutline(left, top, w, SLOT_PITCH, borderColor);
            return;
        }
        int fullRight = cx + 2 + SLOT_COLS * SLOT_PITCH - 1;
        if (lastCols == SLOT_COLS) {
            g.renderOutline(left, top, SLOT_COLS * SLOT_PITCH, rows * SLOT_PITCH, borderColor);
            return;
        }
        int partialRight = cx + 2 + lastCols * SLOT_PITCH - 1;
        int midY = cy + 14 + (rows - 1) * SLOT_PITCH - 1;
        g.hLine(left, fullRight, top, borderColor);
        g.vLine(left, top, bottom, borderColor);
        g.vLine(fullRight, top, midY, borderColor);
        g.hLine(partialRight, fullRight, midY, borderColor);
        g.vLine(partialRight, midY, bottom, borderColor);
        g.hLine(left, partialRight, bottom, borderColor);
    }

    private static final int CLASSIC_DARK = 0xFF373737;

    private static void drawClassicSlotBevel(GuiGraphics g, int cx, int cy, int slotCount) {
        int rows = (slotCount + SLOT_COLS - 1) / SLOT_COLS;
        int left = cx + 2;
        int top = cy + 14;
        g.hLine(left, left + Math.min(slotCount, SLOT_COLS) * SLOT_PITCH - 1, top, CLASSIC_DARK);
        g.vLine(left, top, top + rows * SLOT_PITCH - 1, CLASSIC_DARK);
    }

    private void drawVerticalBar(GuiGraphics g, int bx, int by, int outerH, int borderColor,
                                 double ratio, boolean isBytes, boolean infiniteFull) {
        if (outerH < 4) {
            return;
        }
        g.renderOutline(bx, by, 5, outerH, borderColor);
        if (classicBevel) {
            g.hLine(bx, bx + 4, by, CLASSIC_DARK);
            g.vLine(bx, by, by + outerH - 1, CLASSIC_DARK);
        }
        int innerH = outerH - 2;
        g.fill(bx + 1, by + 1, bx + 4, by + 1 + innerH, classicBevel ? 0xFF555555 : 0xFF4F556B);
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        if (clamped <= 0.0) {
            return;
        }
        int fillH = Math.max(1, Math.min(innerH, (int) Math.round(innerH * clamped)));
        int fillColor;
        if (infiniteFull) {
            fillColor = isBytes ? 0xFF3CE85A : 0xFF33C4FF;
        } else if (isBytes) {
            fillColor = clamped >= 0.95 ? 0xFFFF4545 : clamped >= 0.75 ? 0xFFFFB830 : 0xFF3CE85A;
        } else {
            fillColor = clamped >= 1.0 ? 0xFFFF4545 : 0xFF33C4FF;
        }
        g.fill(bx + 1, by + 1 + innerH - fillH, bx + 4, by + 1 + innerH, fillColor);
    }

    /** Renders a high-contrast 2px capacity bar inside the bottom of the 16x16 slot (above the item icon). */
    private static void drawCellUsage(GuiGraphics g, int sx, int sy, DriveListPacket.Cell cell) {
        int barX = sx + 1;
        int barWidth = 14;
        double byteRatio;
        double typeRatio;
        if (cell.infiniteFull() && cell.totalBytes() <= 0) {
            byteRatio = 1.0;
            typeRatio = 1.0;
        } else {
            byteRatio = cell.totalBytes() > 0 ? Math.min(1.0, (double) cell.usedBytes() / cell.totalBytes()) : 0.0;
            typeRatio = cell.totalTypes() > 0 ? Math.min(1.0, (double) cell.usedTypes() / cell.totalTypes()) : 0.0;
        }
        int byteWidth = byteRatio > 0.0 ? Math.max(1, Math.min(barWidth, (int) Math.round(barWidth * byteRatio))) : 0;
        int typeWidth = typeRatio > 0.0 ? Math.max(1, Math.min(barWidth, (int) Math.round(barWidth * typeRatio))) : 0;

        int byteColor = (cell.infiniteFull() && cell.totalBytes() <= 0)
                ? 0xFF3CE85A
                : (byteRatio >= 0.95 ? 0xFFFF4545 : byteRatio >= 0.75 ? 0xFFFFB830 : 0xFF3CE85A);
        int typeColor = (cell.infiniteFull() && cell.totalBytes() <= 0)
                ? 0xFF33C4FF
                : (typeRatio >= 1.0 ? 0xFFFF4545 : 0xFF33C4FF);

        var pose = g.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        g.fill(barX, sy + 14, barX + barWidth, sy + 16, 0xE0141822);
        if (byteWidth > 0) {
            g.fill(barX, sy + 14, barX + byteWidth, sy + 15, byteColor);
        }
        if (typeWidth > 0) {
            g.fill(barX, sy + 15, barX + typeWidth, sy + 16, typeColor);
        }
        pose.popPose();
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
        Icon[] icons = {Icon.WRENCH, Icon.CLEAR,
                d != null && d.copyKeep() ? Icon.COPY_MODE_ON : Icon.COPY_MODE_OFF,
                fuzzyIcon(d)};
        boolean ecoLoaded = false;
        for (int i = 0; i < buttonXs.length; i++) {
            int bx = dx + buttonXs[i];
            int by = dy + 2;
            boolean hovered = interactive && in(mouseX, mouseY, bx, by, 12, 12);
            if (classicBevel) {
                drawClassicToolbarButton(g, bx, by, hovered);
            } else {
                Icon.TOOLBAR_BUTTON_BACKGROUND.getBlitter().dest(bx, by, 12, 12).blit(g);
                if (hovered) {
                    g.fill(bx + 1, by + 1, bx + 11, by + 11, 0x40FFFFFF);
                }
            }
            if (i == 3 && classicBevel) {
                boolean available = d != null && d.fuzzyAvailable();
                int[] uv = CLASSIC_FUZZY_UV[classicFuzzyIndex(d)];
                if (!available) {
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                    g.setColor(1f, 1f, 1f, 0.4f);
                }
                g.blit(WCWT_STATES, bx + 1, by + 1, uv[0], uv[1], 10, 10, 256, 256);
                if (!available) {
                    g.setColor(1f, 1f, 1f, 1f);
                }
            } else if (i < 4) {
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

        var cell = hasSelection ? findCell(selectedPos, selectedSlot) : null;
        var card = hasSelection ? findCard(selectedPos) : null;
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
            g.blit(ECO_STORAGE_WIDGET, dx + 4, dy + 17, 0, 52, 16, 16, 256, 256);
        } else {
            Icon.BACKGROUND_STORAGE_CELL.getBlitter().dest(dx + 4, dy + 17).opacity(0.4f).blit(g);
        }

        int upgradeSlots = d != null ? d.upgrades().size() : 0;
        for (int i = 0; i < 4; i++) {
            int ux = dx + 25 + 18 * i;
            int uy = dy + 17;
            if (i >= upgradeSlots) {
                drawDisabledSlot(g, ux, uy);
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
                    drawDisabledSlot(g, sx, sy);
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
                                Minecraft.getInstance().player,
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

    /** AE2 1.20 的禁用槽位是 0.4 透明度的槽位底图；这里在已画好的槽位上叠一层面板底色得到同样效果。 */
    private void drawDisabledSlot(GuiGraphics g, int x, int y) {
        if (classicBevel) {
            g.fill(x - 1, y - 1, x + 17, y + 17, 0x99C6C6C6);
        } else {
            g.fill(x, y, x + 16, y + 16, DISABLED_SLOT_SHADE);
        }
    }

    /** 12×12 的 AE2 1.20 工具栏按钮底：亮左上、暗右下，原生像素绘制避免 16→12 缩放发糊。 */
    private static void drawClassicToolbarButton(GuiGraphics g, int x, int y, boolean hovered) {
        g.fill(x, y, x + 12, y + 12, hovered ? 0xFF9C9C9C : 0xFF8B8B8B);
        g.fill(x, y, x + 11, y + 1, 0xFFE5E5E5);
        g.fill(x, y, x + 1, y + 11, 0xFFE5E5E5);
        g.fill(x + 1, y + 11, x + 12, y + 12, 0xFF444444);
        g.fill(x + 11, y + 1, x + 12, y + 12, 0xFF444444);
        g.fill(x + 11, y, x + 12, y + 1, 0xFF8B8B8B);
        g.fill(x, y + 11, x + 1, y + 12, 0xFF8B8B8B);
    }

    private static int classicFuzzyIndex(@Nullable DriveCellDetailPacket d) {
        if (d == null) {
            return 0;
        }
        return switch (fuzzyMode(d)) {
            case IGNORE_ALL -> 0;
            case PERCENT_25 -> 1;
            case PERCENT_50 -> 2;
            case PERCENT_75 -> 3;
            case PERCENT_99 -> 4;
        };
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

    private static boolean isLight(int argb) {
        int r = (argb >> 16) & 0xFF, gr = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return r + gr + b > 3 * 0x90;
    }

    // ───────────────────────────── input ─────────────────────────────

    private void send(DriveActionPacket.Action action, long pos, int slot, int value, @Nullable AEKey key) {
        com.lhy.wcwt.network.ModNetworking.sendToServer(new DriveActionPacket(action, pos, slot, value, key));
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
            var card = cards.get(hit[0]);
            long pos = card.drive().pos();
            if (hit[1] == HIT_PRIORITY) {
                if (button == 0) {
                    priorityOpener.open(pos, card.drive().priority());
                }
                return true;
            }
            if (hit[1] == HIT_HEADER) {
                if (button == 0) {
                    send(DriveActionPacket.Action.CHAT_COORDS, pos, 0, 0, null);
                    playClick();
                }
                return true;
            }
            int slot = hit[1];
            var cell = slot < card.drive().cells().size()
                    ? card.drive().cells().get(slot) : DriveListPacket.Cell.EMPTY;
            boolean filled = !cell.isEmpty();
            if (button == 1 && filled && carried.get().isEmpty()) {
                if (prevHasSelection && prevSelectedPos == pos && prevSelectedSlot == slot) {
                    // Already closed above — right-clicking the selected cell toggles it closed.
                    return true;
                }
                if (!cell.editable()) {
                    return true;
                }
                hasSelection = true;
                selectedPos = pos;
                selectedSlot = slot;
                detail = null;
                localConfig.clear();
                updateConfigRange();
                send(DriveActionPacket.Action.SELECT, pos, slot, 0, null);
            } else if (button == 0 || button == 1) {
                send(DriveActionPacket.Action.CELL_CLICK, pos, slot, Screen.hasShiftDown() ? 1 : 0, null);
            }
        }
        return true;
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
                        // WcwtJeiBookmarkKeys 引用 JEI 类，未安装 JEI 时不能加载它。
                        var bookmarks = net.minecraftforge.fml.ModList.get().isLoaded("jei")
                                ? WcwtJeiBookmarkKeys.getBookmarkKeys()
                                : List.<AEKey>of();
                        if (!bookmarks.isEmpty()) {
                            com.lhy.wcwt.network.ModNetworking.sendToServer(new DriveImportBookmarksPacket(bookmarks));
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
