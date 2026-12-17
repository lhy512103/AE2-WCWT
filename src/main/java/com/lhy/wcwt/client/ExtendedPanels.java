package com.lhy.wcwt.client;

import appeng.api.stacks.AEKey;
import appeng.client.Point;
import appeng.client.gui.WidgetContainer;
import appeng.client.gui.widgets.Scrollbar;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.client.gui.GhostTarget;
import com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen;
import com.lhy.wcwt.client.gui.panels.AdvancedCodingPanel;
import com.lhy.wcwt.client.gui.panels.CosmeticArmorPanel;
import com.lhy.wcwt.client.gui.panels.DrivePanel;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect;
import com.lhy.wcwt.client.gui.panels.ExtendedUIPanel;
import com.lhy.wcwt.client.gui.panels.ResonatingLightningPatternCodingPanel;
import com.lhy.wcwt.client.gui.panels.SlotGridPanel;
import com.lhy.wcwt.client.gui.panels.ToolboxPanel;
import com.lhy.wcwt.client.gui.panels.ToolkitPanel;
import com.lhy.wcwt.client.gui.widgets.CellScrollingUpgradesPanel;
import com.lhy.wcwt.client.gui.widgets.CollapseToggleButton;
import com.lhy.wcwt.client.gui.widgets.ExtendedUIButton;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.CurioSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveListPacket;
import com.lhy.wcwt.network.ExtendedUIPacket;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import de.mari_023.ae2wtlib.api.gui.ScrollingUpgradesPanel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** The panels next to the terminal, one of which can be open, and the buttons that open them. */
final class ExtendedPanels extends TerminalSection {
    private static final ResourceLocation CURIOS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("curios", "textures/gui/curios/inventory.png");
    private static final List<SlotSemantic> COSMETIC_ARMOR_SLOTS = List.of(
            WcwtSlotSemantics.DECORATIVE_HELMET, WcwtSlotSemantics.DECORATIVE_ARMOR,
            WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS, WcwtSlotSemantics.DECORATIVE_BOOTS);
    private static final Map<ExtendedUIType, KeyMapping> HOTKEYS = Map.of(
            ExtendedUIType.ADVANCED_CODING, WcwtKeybindings.OPEN_ADVANCED_CODING,
            ExtendedUIType.COSMETIC_ARMOR, WcwtKeybindings.OPEN_COSMETIC_ARMOR,
            ExtendedUIType.CURIOS, WcwtKeybindings.OPEN_CURIOS,
            ExtendedUIType.TOOL_SLOTS_BOX, WcwtKeybindings.OPEN_TOOL_SLOTS_BOX,
            ExtendedUIType.TOOLKIT, WcwtKeybindings.OPEN_TOOLKIT,
            ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING,
            WcwtKeybindings.OPEN_RESONATING_LIGHTNING_PATTERN_CODING);

    private static final List<String> BUTTON_IDS = IntStream.range(0, ExtendedUIType.values().length)
            .mapToObj(index -> "extended_functions_" + index).toList();
    private static final int BUTTONS_LEFT = 358;
    private static final int BUTTON_SPACING = 21;
    /** The frame around a button, which is larger than the part that can be clicked. */
    private static final Rect BUTTON_FRAME = new Rect(-4, -4, 28, 27);
    private static final int CURIO_TOGGLE_SIZE = 8;

    private final ScrollingUpgradesPanel upgrades;
    private final CellScrollingUpgradesPanel cellUpgrades;
    private final Scrollbar curiosScrollbar;
    private final AdvancedCodingPanel advancedCoding;
    private final CosmeticArmorPanel cosmeticArmor = new CosmeticArmorPanel();
    private final SlotGridPanel curios = SlotGridPanel.curios();
    private final ToolboxPanel toolbox = new ToolboxPanel();
    private final ToolkitPanel toolkit = new ToolkitPanel();
    private final ResonatingLightningPatternCodingPanel resonatingLightning;
    private final DrivePanel drive;
    private final Map<ExtendedUIType, ExtendedUIPanel> panels = new EnumMap<>(ExtendedUIType.class);
    private final Map<ExtendedUIType, ExtendedUIButton> buttons = new EnumMap<>(ExtendedUIType.class);
    private final CollapseToggleButton collapseButton;

    private final Set<ExtendedUIType> available = EnumSet.noneOf(ExtendedUIType.class);
    private @Nullable ExtendedUIPanel open;
    private boolean reopenedToolkit;
    /** What the server has sent, for the screen that replaces this one when the terminal is collapsed. */
    private List<DriveListPacket.Drive> drives = List.of();
    private @Nullable DriveCellDetailPacket driveDetail;

    ExtendedPanels(WirelessComprehensiveWorkTerminalScreen screen, WidgetContainer widgets) {
        super(screen);
        // The first slot has to be the one for the singularity. With WcwtScrollingUpgradesPanel instead, that slot
        // would also be there without a quantum bridge card, so that the others never move.
        var upgradeSlots = new ArrayList<>(menu.getSlots(AE2wtlibSlotSemantics.SINGULARITY));
        upgradeSlots.addAll(menu.getSlots(SlotSemantics.UPGRADE));
        upgrades = new ScrollingUpgradesPanel(upgradeSlots, menu.getMenuHost(), widgets, menu.getMenuHost()::getUpgrades);
        widgets.add("scrollingUpgrades", upgrades);
        cellUpgrades = new CellScrollingUpgradesPanel(
                new ArrayList<>(menu.getSlots(WcwtSlotSemantics.WCWT_CELL_UPGRADE)), widgets, this::editedCell);
        widgets.add("cellScrollingUpgrades", cellUpgrades);
        curiosScrollbar = screen.addScrollbar("curios_scrollbar");

        advancedCoding = new AdvancedCodingPanel(menu);
        resonatingLightning = new ResonatingLightningPatternCodingPanel(menu);
        drive = new DrivePanel(menu::getCarried, screen.getStyle(), this::editDrivePriority);
        panels.put(ExtendedUIType.ADVANCED_CODING, advancedCoding);
        panels.put(ExtendedUIType.COSMETIC_ARMOR, cosmeticArmor);
        panels.put(ExtendedUIType.CURIOS, curios);
        panels.put(ExtendedUIType.TOOL_SLOTS_BOX, toolbox);
        panels.put(ExtendedUIType.TOOLKIT, toolkit);
        panels.put(ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING, resonatingLightning);
        panels.put(ExtendedUIType.DRIVE, drive);
        panels.forEach((type, panel) -> {
            panel.setOnClose(() -> switchTo(ExtendedUIType.NONE));
            buttons.put(type, new ExtendedUIButton(menu.getMenuHost(), type, button -> toggle(type)));
        });
        collapseButton = new CollapseToggleButton(menu::isTerminalCollapsed,
                button -> screen.setCollapsed(!menu.isTerminalCollapsed()));
    }

    void copyFrom(ExtendedPanels previous) {
        setDrives(previous.drives);
        if (previous.driveDetail != null) {
            setDriveDetail(previous.driveDetail);
        }
    }

    AdvancedCodingPanel advancedCoding() {
        return advancedCoding;
    }

    DrivePanel drive() {
        return drive;
    }

    ToolkitPanel toolkit() {
        return toolkit;
    }

    /** The bounds of the panel with the upgrade cards. */
    Rect2i upgradeBounds() {
        return upgrades.getBounds();
    }

    /** Adds the buttons and panels to the screen and puts the panels into the lower right corner. */
    void init(int visibleRows) {
        upgrades.setMaxRows(Math.max(2, visibleRows));
        cellUpgrades.setMaxRows(2);
        var all = new ArrayList<AbstractWidget>(List.of(collapseButton));
        all.addAll(buttons.values());
        screen.addSectionWidgetsBehind(all);
        panels.forEach((type, panel) -> {
            int right = type == ExtendedUIType.TOOL_SLOTS_BOX ? 2 : 1;
            int bottom = switch (type) {
                case COSMETIC_ARMOR -> 27;
                case TOOL_SLOTS_BOX -> 25;
                default -> 1;
            };
            panel.setPosition(screen.getGuiLeft() + screen.getXSize() - right,
                    screen.getGuiTop() + screen.getYSize() - panel.getBounds().getHeight() - bottom);
            screen.addOverlay(panel);
        });
        refreshAvailable();
    }

    // Opening and closing

    private ExtendedUIType openType() {
        return menu.getMenuHost().getCurrentExtendedUI();
    }

    private void refreshAvailable() {
        available.clear();
        for (var type : panels.keySet()) {
            if (isAvailable(type)) {
                available.add(type);
            }
        }
    }

    private boolean isAvailable(ExtendedUIType type) {
        return menu.getMenuHost().isExtendedUiInstalled(type) && switch (type) {
            case ADVANCED_CODING, TOOLKIT, DRIVE -> true;
            case COSMETIC_ARMOR -> WcwtOptionalFeatureGates.isCosmeticArmorAvailable();
            case CURIOS -> WcwtOptionalFeatureGates.isCuriosAvailable();
            case TOOL_SLOTS_BOX -> menu.getToolbox().isPresent();
            case RESONATING_LIGHTNING_PATTERN_CODING ->
                    WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable();
            case NONE -> false;
        };
    }

    private void toggle(ExtendedUIType type) {
        var next = openType() == type ? ExtendedUIType.NONE : type;
        switchTo(next);
        screen.guide().panelOpened(next);
    }

    private void switchTo(ExtendedUIType type) {
        if (WcwtClientConfig.expandToolkitInManagementArea()) {
            WcwtClientConfig.setLastManagementToolkitOpen(type == ExtendedUIType.TOOLKIT);
        }
        set(type);
        update();
    }

    private void set(ExtendedUIType type) {
        menu.getMenuHost().setCurrentExtendedUI(type);
        PacketDistributor.sendToServer(new ExtendedUIPacket(menu.containerId, type));
    }

    /** The toolkit in the place of the provider list stays open until the player closes it. */
    private void reopenToolkit() {
        if (reopenedToolkit || !WcwtClientConfig.expandToolkitInManagementArea()) {
            return;
        }
        reopenedToolkit = true;
        if (WcwtClientConfig.lastManagementToolkitOpen() && openType() == ExtendedUIType.NONE
                && available.contains(ExtendedUIType.TOOLKIT)) {
            set(ExtendedUIType.TOOLKIT);
        }
    }

    boolean hotkeyPressed(int key, int scanCode) {
        for (var hotkey : HOTKEYS.entrySet()) {
            if (hotkey.getValue().matches(key, scanCode)) {
                if (!isAvailable(hotkey.getKey())) {
                    return false;
                }
                WirelessComprehensiveWorkTerminalScreen.playClick();
                toggle(hotkey.getKey());
                return true;
            }
        }
        return false;
    }

    // Layout

    /** Has to be called once per frame. */
    void update() {
        if (screen.isFirstFrameOfTick()) {
            // Reads the upgrade cards from the item, which is too much work for every frame.
            refreshAvailable();
        }
        reopenToolkit();
        if (openType() != ExtendedUIType.NONE && !available.contains(openType())) {
            set(ExtendedUIType.NONE);
        }
        open = screen.toolkit().isInProviderArea() ? null : panels.get(openType());
        for (var panel : panels.values()) {
            panel.setVisible(panel == open);
        }
        updateButtons();
        updateSlots();
        updateCellUpgrades();
    }

    private void updateButtons() {
        // Most panels are large enough to cover the buttons.
        boolean covered = open != null && open != cosmeticArmor && open != toolbox;
        // The height of the upgrade cards depends on the size of the terminal.
        int top = upgrades.getBounds().getHeight() + 3;
        int index = 0;
        setVisible(collapseButton, !covered);
        moveButton(collapseButton, index++, top);
        for (var type : panels.keySet()) {
            var button = buttons.get(type);
            boolean visible = !covered && available.contains(type);
            setVisible(button, visible);
            if (visible) {
                moveButton(button, index++, top);
            }
        }
    }

    private void moveButton(AbstractWidget button, int index, int top) {
        int minY = top + index * BUTTON_SPACING;
        var position = widget(BUTTON_IDS.get(index), new Rect(BUTTONS_LEFT, minY, button.getWidth(), button.getHeight()));
        boolean hidden = position.left() < -1000 || position.top() < -1000;
        move(button, hidden ? BUTTONS_LEFT : position.left(), Math.max(minY, position.top()));
    }

    private int left(ExtendedUIPanel panel) {
        return panel.getX() - screen.getGuiLeft();
    }

    private int top(ExtendedUIPanel panel) {
        return panel.getY() - screen.getGuiTop();
    }

    private void updateSlots() {
        place(WcwtSlotSemantics.COPY_PATTERN, open == advancedCoding, slot("COPY_PATTERN", 358, 101));
        place(WcwtSlotSemantics.WCWT_STORAGE_CELL, open == advancedCoding, slot("WCWT_STORAGE_CELL", 466, 80));
        for (int i = 0; i < COSMETIC_ARMOR_SLOTS.size(); i++) {
            var position = cosmeticArmor.slot(i);
            place(COSMETIC_ARMOR_SLOTS.get(i), open == cosmeticArmor, left(cosmeticArmor) + position.left(),
                    top(cosmeticArmor) + position.top(), 1);
        }
        place(SlotSemantics.TOOLBOX, open == toolbox, left(toolbox) + toolbox.firstSlot().left(),
                top(toolbox) + toolbox.firstSlot().top(), 3);
        updateCurios();
        updateResonatingStorage();
    }

    private void updateCurios() {
        var slots = menu.getSlots(WcwtSlotSemantics.AE_CURIOS);
        var scrollbar = curios.scrollbar();
        curiosScrollbar.setVisible(open == curios);
        curiosScrollbar.setHeight(scrollbar.height());
        curiosScrollbar.setRange(0,
                Math.max(0, Math.ceilDiv(slots.size(), curios.columns()) - SlotGridPanel.VISIBLE_ROWS), 1);
        curiosScrollbar.setPosition(new Point(left(curios) + scrollbar.left(), top(curios) + scrollbar.top()));
        placeRows(slots, open == curios, left(curios) + curios.firstSlot().left(),
                top(curios) + curios.firstSlot().top(), curios.columns(), SlotGridPanel.VISIBLE_ROWS,
                curiosScrollbar.getCurrentScroll());
    }

    private void updateResonatingStorage() {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE);
        if (open != resonatingLightning) {
            slots.forEach(TerminalSection::hide);
            return;
        }
        var first = resonatingLightning.firstStorageSlot();
        int columns = resonatingLightning.storageColumns();
        for (int i = 0; i < slots.size(); i++) {
            show(slots.get(i), left(resonatingLightning) + first.left()
                            + i % columns * resonatingLightning.storageSpacingX(),
                    top(resonatingLightning) + first.top() + i / columns * resonatingLightning.storageSpacingY());
        }
    }

    /** The upgrade cards of the cell in the panel are on top of the panel. */
    private void updateCellUpgrades() {
        cellUpgrades.setVisible(open == advancedCoding && hasCellUpgradeSlots());
        if (cellUpgrades.isVisible()) {
            cellUpgrades.setPosition(new Point(upgrades.getBounds().getX(),
                    top(advancedCoding) - cellUpgrades.getBounds().getHeight() + 3));
        }
    }

    /** Where an ingredient of a recipe viewer can be dropped. */
    List<GhostTarget> ghostTargets(AEKey key) {
        return open == advancedCoding ? advancedCoding.ghostTargets(key)
                : open == drive ? drive.ghostTargets() : List.of();
    }

    private ItemStack editedCell() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL).getFirst().getItem();
    }

    private boolean hasCellUpgradeSlots() {
        for (int i = 0; i < WirelessComprehensiveWorkTerminalMenu.CELL_UPGRADE_SLOTS; i++) {
            if (menu.isSlotEnabled(i)) {
                return true;
            }
        }
        return false;
    }

    /** Where the panel is on the screen if it is open, otherwise where the buttons are. */
    Rect2i areaOf(ExtendedUIType type) {
        if (open != null && open == panels.get(type)) {
            return open.getBounds();
        }
        var visible = new ArrayList<AbstractWidget>(List.of(collapseButton));
        visible.addAll(buttons.values());
        var area = onScreen(visible, 4);
        return area != null ? area : new Rect2i(screen.getGuiLeft() + screen.getXSize() - 4, screen.getGuiTop(),
                30, Math.min(screen.getYSize(), 160));
    }

    AbstractWidget collapseButton() {
        return collapseButton;
    }

    void addTo(ExclusionZones zones) {
        zones.addSmallInTerminal(upgrades.getBounds());
        zones.addSmallInTerminal(cellUpgrades.isVisible() ? cellUpgrades.getBounds() : null);
        if (collapseButton.visible) {
            addTo(zones, collapseButton);
        }
        for (var button : buttons.values()) {
            if (button.visible) {
                addTo(zones, button);
            }
        }
        if (open != null) {
            zones.addPanel(open.getBounds());
        }
    }

    private static void addTo(ExclusionZones zones, AbstractWidget button) {
        zones.addSmall(button.getX() + BUTTON_FRAME.left(), button.getY() + BUTTON_FRAME.top(),
                BUTTON_FRAME.width(), BUTTON_FRAME.height());
    }

    // Input

    /** Whether the mouse is on a panel, so that a click there does not count as one outside of the terminal. */
    boolean contains(double mouseX, double mouseY) {
        return open != null && open.getBounds().contains((int) mouseX, (int) mouseY);
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        if (open != null && open.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        var curio = button == 0 ? curioToggleAt(mouseX, mouseY) : null;
        if (curio == null) {
            return false;
        }
        curio.toggleRenderStatus();
        CuriosBridge.toggleRender(curio.getIdentifier(), curio.getSlotIndex());
        WirelessComprehensiveWorkTerminalScreen.playClick();
        return true;
    }

    boolean released(double mouseX, double mouseY, int button) {
        return open != null && open.mouseReleased(mouseX, mouseY, button);
    }

    boolean dragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return open != null && open.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    boolean scrolled(double mouseX, double mouseY, double wheel) {
        return open != null && open.mouseScrolled(mouseX, mouseY, 0, wheel)
                || contains(mouseX, mouseY) && scroll(curiosScrollbar, mouseX, mouseY, wheel);
    }

    // Drives

    void updateDrives(DriveListPacket packet) {
        setDrives(packet.applyTo(drives));
    }

    private void setDrives(List<DriveListPacket.Drive> drives) {
        this.drives = drives;
        drive.setDrives(drives);
    }

    void setDriveDetail(DriveCellDetailPacket detail) {
        driveDetail = detail.isClosed() ? null : detail;
        drive.setDetail(detail);
    }

    private void editDrivePriority(long pos, int priority) {
        screen.switchToScreen(new WcwtDrivePrioritySubScreen(screen, pos, priority, changed -> setDrives(drives.stream()
                .map(drive -> drive.pos() == pos ? drive.withPriority(changed) : drive).toList())));
    }

    // Drawing

    /** Draws the slots that do not look like other slots. Returns false for all others. */
    boolean renderSlot(GuiGraphics graphics, Slot slot) {
        var semantic = menu.getSlotSemantic(slot);
        if (open == advancedCoding) {
            // The panel draws its own slots.
            return semantic == WcwtSlotSemantics.COPY_PATTERN || semantic == WcwtSlotSemantics.WCWT_STORAGE_CELL;
        }
        if (open != resonatingLightning || semantic != WcwtSlotSemantics.WCWT_RESONATING_STORAGE) {
            return false;
        }
        graphics.renderItem(slot.getItem(), slot.x + 1, slot.y + 1);
        graphics.renderItemDecorations(font(), slot.getItem(), slot.x + 1, slot.y + 1);
        return true;
    }

    /** Draws the button that shows or hides the curio on the player. */
    void renderCurioToggle(GuiGraphics graphics, Slot slot) {
        if (open == curios && slot instanceof CurioSlot curio && curio.canToggleRendering()) {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(0, 0, 300);
            graphics.blit(CURIOS_TEXTURE, slot.x + 12, slot.y - 1, curio.getRenderStatus() ? 75 : 83, 0,
                    CURIO_TOGGLE_SIZE, CURIO_TOGGLE_SIZE, 256, 256);
            pose.popPose();
        }
    }

    private @Nullable CurioSlot curioToggleAt(double mouseX, double mouseY) {
        if (open != curios) {
            return null;
        }
        for (var slot : menu.getSlots(WcwtSlotSemantics.AE_CURIOS)) {
            if (slot instanceof CurioSlot curio && curio.canToggleRendering() && curio.isActive()
                    && isOver(new Rect(slot.x + 12, slot.y - 1, CURIO_TOGGLE_SIZE, CURIO_TOGGLE_SIZE), mouseX, mouseY)) {
                return curio;
            }
        }
        return null;
    }

    /** Draws what has to be on top of the items in the slots. */
    void renderOverlay(GuiGraphics graphics) {
        if (open == cosmeticArmor) {
            cosmeticArmor.renderToggles(graphics);
        }
    }

    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (drive.renderCellTooltip(graphics, mouseX, mouseY)) {
            return true;
        }
        Component text = null;
        if (curioToggleAt(mouseX, mouseY) != null) {
            text = Component.translatable("gui.curios.toggle");
        } else if (open == curios && screen.getSlotUnderMouse() instanceof CurioSlot curio && !curio.hasItem()
                && menu.getCarried().isEmpty()) {
            text = Component.literal(nameOf(curio));
        }
        if (text == null) {
            return false;
        }
        graphics.renderTooltip(font(), text, mouseX, mouseY);
        return true;
    }

    private static String nameOf(CurioSlot slot) {
        var key = "curios.identifier." + slot.getIdentifier();
        return I18n.exists(key) ? I18n.get(key) : StringUtils.capitalize(slot.getIdentifier().toLowerCase());
    }
}
