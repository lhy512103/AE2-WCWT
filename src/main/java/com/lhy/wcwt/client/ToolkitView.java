package com.lhy.wcwt.client;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import appeng.items.tools.NetworkToolItem;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.panels.ToolkitPanel;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.ToolkitSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.network.ToolkitMemorySlotPacket;
import com.lhy.wcwt.network.ToolkitNetworkToolDepositPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The toolkit. Depending on the settings it has a panel of its own or takes the place of the provider list.
 * Added to the screen, this draws the button that lets slots remember their tools.
 */
final class ToolkitView extends TerminalSection implements Renderable {
    private static final ResourceLocation WCWT_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_tools.png");
    private static final int SLOT_SIZE = ToolkitPanel.SLOT_SIZE;
    private static final int COLUMNS_IN_PROVIDER_AREA = 9;
    private static final long DOUBLE_CLICK_MS = 550;

    private final ExtendedPanelLayout layout = ExtendedPanelLayout.load("wcwt_management_toolkit.json");
    private final Scrollbar scrollbar;
    private final ToolkitPanel panel;
    /** Where the toolkit is in the area of the provider list. */
    private Rect area = new Rect(176, 210, 162, 72);
    private Rect areaSlots = new Rect(177, 211, 16, 16);
    private Rect areaScrollbar = new Rect(343, 221, 12, 60);
    private Rect areaMemoryButton = new Rect(343, 209, 12, 12);

    private boolean memoryMode;
    private boolean slotsOutdated = true;
    private boolean slotsOpen;
    private boolean slotsInProviderArea;
    private int slotsScroll;
    private @Nullable Slot lastClicked;
    private long lastClickedAt;

    ToolkitView(WirelessComprehensiveWorkTerminalScreen screen, ToolkitPanel panel) {
        super(screen);
        this.panel = panel;
        scrollbar = screen.addScrollbar("toolkit_scrollbar");
    }

    void copyFrom(ToolkitView previous) {
        memoryMode = previous.memoryMode;
    }

    void init() {
        int width = screen.getXSize();
        int height = screen.getYSize();
        area = layout.widget("management_toolkit_background", area, width, height);
        areaSlots = layout.slot("management_toolkit_slots", areaSlots, width, height);
        areaScrollbar = layout.widget("management_toolkit_scrollbar", areaScrollbar, width, height);
        areaMemoryButton = layout.widget("management_toolkit_memory", areaMemoryButton, width, height);
        slotsOutdated = true;
    }

    boolean isInProviderArea() {
        return WcwtClientConfig.expandToolkitInManagementArea()
                && menu.getMenuHost().getCurrentExtendedUI() == ExtendedUIType.TOOLKIT;
    }

    private boolean isPanelOpen() {
        return panel.isVisible();
    }

    boolean isOpen() {
        return isPanelOpen() || isInProviderArea();
    }

    /** Where the toolkit is on the screen, null if it is closed. */
    @Nullable
    Rect2i bounds() {
        if (isInProviderArea()) {
            return new Rect2i(screen.getGuiLeft() + area.left(), screen.getGuiTop() + area.top(),
                    area.width(), area.height());
        }
        return isPanelOpen() ? panel.getBounds() : null;
    }

    private List<Slot> slots() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
    }

    /** Moves the slots if the toolkit was opened, closed, moved or scrolled. */
    void update() {
        boolean open = isOpen();
        boolean inProviderArea = isInProviderArea();
        int scroll = scrollbar.getCurrentScroll();
        if (!slotsOutdated && slotsOpen == open && slotsInProviderArea == inProviderArea && slotsScroll == scroll) {
            return;
        }
        if (inProviderArea) {
            updateSlots(areaSlots.left(), areaSlots.top(), COLUMNS_IN_PROVIDER_AREA,
                    Math.max(1, area.height() / SLOT_SIZE), areaScrollbar);
        } else if (open) {
            int x = panel.getBounds().getX() - screen.getGuiLeft();
            int y = panel.getBounds().getY() - screen.getGuiTop();
            updateSlots(x + panel.getSlotAnchorX(), y + panel.getSlotAnchorY(), panel.getColumns(),
                    ToolkitPanel.VISIBLE_ROWS, new Rect(x + panel.getScrollbarX(), y + panel.getScrollbarY(),
                            0, panel.getScrollbarHeight()));
        } else {
            slots().forEach(TerminalSection::hide);
            scrollbar.setVisible(false);
        }
        slotsOutdated = false;
        slotsOpen = open;
        slotsInProviderArea = inProviderArea;
        slotsScroll = scrollbar.getCurrentScroll();
    }

    private void updateSlots(int left, int top, int columns, int visibleRows, Rect scrollbarRect) {
        var slots = slots();
        int maxScroll = Math.max(0, Math.ceilDiv(slots.size(), columns) - visibleRows);
        scrollbar.setPosition(new Point(scrollbarRect.left(), scrollbarRect.top()));
        scrollbar.setHeight(scrollbarRect.height());
        scrollbar.setRange(0, maxScroll, 1);
        scrollbar.setVisible(maxScroll > 0 || !isInProviderArea());
        int first = scrollbar.getCurrentScroll() * columns;
        for (int i = 0; i < slots.size(); i++) {
            int position = i - first;
            if (position >= 0 && position < columns * visibleRows) {
                show(slots.get(i), left + position % columns * SLOT_SIZE, top + position / columns * SLOT_SIZE);
            } else {
                hide(slots.get(i));
            }
        }
    }

    private @Nullable ToolkitSlot slotAt(double mouseX, double mouseY) {
        for (var slot : slots()) {
            if (slot.isActive() && slot instanceof ToolkitSlot toolkitSlot
                    && isOver(new Rect(slot.x, slot.y, SLOT_SIZE, SLOT_SIZE), mouseX, mouseY)) {
                return toolkitSlot;
            }
        }
        return null;
    }

    private @Nullable Rect memoryButton() {
        if (isInProviderArea()) {
            return areaMemoryButton;
        }
        if (!isPanelOpen()) {
            return null;
        }
        var button = panel.getMemoryButton();
        return new Rect(panel.getBounds().getX() - screen.getGuiLeft() + button.left(),
                panel.getBounds().getY() - screen.getGuiTop() + button.top(), button.width(), button.height());
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        var memoryButton = memoryButton();
        if (memoryButton == null) {
            return false;
        }
        if (button == 0 && isOver(memoryButton, mouseX, mouseY)) {
            memoryMode = !memoryMode;
            WirelessComprehensiveWorkTerminalScreen.playClick();
            return true;
        }
        var slot = button == 0 || button == 1 ? slotAt(mouseX, mouseY) : null;
        if (slot != null && memoryMode) {
            remember(slot, button == 0);
            return true;
        }
        return slot != null && button == 0 && doubleClicked(slot);
    }

    /** Lets the slot only take the tool that is in it now, or any tool again. */
    private void remember(ToolkitSlot slot, boolean remember) {
        if (remember && slot.getItem().isEmpty()) {
            return;
        }
        PacketDistributor.sendToServer(
                new ToolkitMemorySlotPacket(menu.containerId, slot.toolkitLogicalIndex(), remember));
        menu.setToolkitMemorySlot(slot.toolkitLogicalIndex(), remember);
        WirelessComprehensiveWorkTerminalScreen.playClick();
    }

    /** Puts the network tool into the empty slot that was double-clicked. */
    private boolean doubleClicked(ToolkitSlot slot) {
        if (!slot.getItem().isEmpty() || !hasNetworkTool()) {
            return false;
        }
        long now = Util.getMillis();
        if (slot != lastClicked || now - lastClickedAt > DOUBLE_CLICK_MS) {
            lastClicked = slot;
            lastClickedAt = now;
            return false;
        }
        lastClicked = null;
        PacketDistributor.sendToServer(
                new ToolkitNetworkToolDepositPacket(menu.containerId, slot.toolkitLogicalIndex()));
        WirelessComprehensiveWorkTerminalScreen.playClick();
        return true;
    }

    private boolean hasNetworkTool() {
        var player = Minecraft.getInstance().player;
        return menu.getCarried().getItem() instanceof NetworkToolItem
                || player != null && player.getInventory().items.stream()
                        .anyMatch(stack -> stack.getItem() instanceof NetworkToolItem);
    }

    boolean scrolled(double mouseX, double mouseY, double delta) {
        var bounds = bounds();
        return bounds != null && bounds.contains((int) mouseX, (int) mouseY)
                && scroll(scrollbar, mouseX, mouseY, delta);
    }

    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        var text = tooltip(mouseX, mouseY);
        if (text != null) {
            graphics.renderTooltip(font(), text, mouseX, mouseY);
        }
        return text != null;
    }

    private @Nullable Component tooltip(double mouseX, double mouseY) {
        var button = memoryButton();
        if (button == null) {
            return null;
        }
        if (isOver(button, mouseX, mouseY)) {
            return Component.translatable(memoryMode
                    ? "gui.wcwt.toolkit.memory_mode.enabled"
                    : "gui.wcwt.toolkit.memory_mode.disabled");
        }
        var slot = memoryMode ? slotAt(mouseX, mouseY) : null;
        if (slot == null) {
            return null;
        }
        return Component.translatable(slot.getItem().isEmpty()
                ? "gui.wcwt.toolkit.memory_slot.empty"
                : "gui.wcwt.toolkit.memory_slot.set");
    }

    void renderBackground(GuiGraphics graphics) {
        if (isInProviderArea()) {
            graphics.blit(BACKGROUND, screen.getGuiLeft() + area.left(), screen.getGuiTop() + area.top(),
                    0, 0, area.width(), area.height(), 256, 256);
        }
    }

    /** Draws the tool that belongs into the slot if it is not there. Returns false if the slot is to be drawn as usual. */
    boolean renderMemory(GuiGraphics graphics, ToolkitSlot slot) {
        if (!memoryMode && slot.hasItem() || !menu.hasToolkitMemory(slot.toolkitLogicalIndex())) {
            return false;
        }
        var tool = menu.getToolkitMemoryStack(slot.toolkitLogicalIndex());
        if (!tool.isEmpty()) {
            graphics.setColor(1, 1, 1, 0.38F);
            graphics.renderItem(tool, slot.x, slot.y);
            graphics.setColor(1, 1, 1, 1);
        }
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var button = memoryButton();
        if (button != null) {
            boolean lit = memoryMode || isOver(button, mouseX, mouseY);
            graphics.blit(WCWT_STATES, screen.getGuiLeft() + button.left(), screen.getGuiTop() + button.top(),
                    button.width(), button.height(), lit ? 16 : 0, 48, 16, 16, 256, 256);
        }
    }
}
