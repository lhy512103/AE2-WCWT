package com.lhy.wcwt.client;

import appeng.api.stacks.AEKeyTypes;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.me.items.CraftingTermScreen;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.Scrollbar;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.panels.AdvancedCodingPanel;
import com.lhy.wcwt.client.gui.panels.DrivePanel;
import com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout;
import com.lhy.wcwt.client.gui.widgets.FavoriteItemsButton;
import com.lhy.wcwt.client.gui.widgets.PlayerEntityWidget;
import com.lhy.wcwt.client.gui.widgets.TopActionButton;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.menu.ToolkitSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.DriveCellDetailPacket;
import com.lhy.wcwt.network.DriveListPacket;
import com.lhy.wcwt.network.TerminalCollapsePacket;
import de.mari_023.ae2wtlib.api.terminal.IUniversalTerminalCapable;
import de.mari_023.ae2wtlib.api.terminal.ItemWUT;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.anti_ad.mc.ipn.api.IPNButton;
import org.anti_ad.mc.ipn.api.IPNGuiHint;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * The terminal. Its parts have classes of their own, see {@link TerminalSection}; this one puts them on the screen and
 * passes the mouse and the keyboard on to them.
 */
@IPNPlayerSideOnly
@IPNSlotsIgnoreForInventoryTypes(
        value = {
                "appeng.menu.slot.AppEngSlot",
                "appeng.menu.slot.FakeSlot",
                "appeng.menu.slot.OptionalRestrictedInputSlot",
                "appeng.menu.slot.PatternTermSlot",
                "appeng.menu.slot.RestrictedInputSlot",
                "com.lhy.wcwt.menu.ToolkitSlot",
                "com.lhy.wcwt.menu.CurioSlot",
                "net.neoforged.neoforge.items.SlotItemHandler"
        },
        ignoreCraftingSlots = true
)
@IPNGuiHint(button = IPNButton.SORT, horizontalOffset = 179, bottom = 1)
@IPNGuiHint(button = IPNButton.SORT_COLUMNS, horizontalOffset = 179, bottom = 1)
@IPNGuiHint(button = IPNButton.SORT_ROWS, horizontalOffset = 179, bottom = 1)
@IPNGuiHint(button = IPNButton.SORT_PLAYER, horizontalOffset = 179, bottom = 1)
@IPNGuiHint(button = IPNButton.SORT_COLUMNS_PLAYER, horizontalOffset = 179, bottom = 1)
@IPNGuiHint(button = IPNButton.SORT_ROWS_PLAYER, horizontalOffset = 179, bottom = 1)
public class WirelessComprehensiveWorkTerminalScreen extends CraftingTermScreen<WirelessComprehensiveWorkTerminalMenu>
        implements IUniversalTerminalCapable {
    private static final String LAYOUT = "screens/wcwt/wireless_comprehensive_work_terminal.json";
    private static final String COLLAPSED_LAYOUT = "screens/wcwt/wireless_comprehensive_work_terminal_zoomout.json";
    private static final ResourceLocation AE2_STATES = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation WCWT_STATES =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation WTLIB_ICONS =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/wtlib/guis/icons.png");
    private static final ResourceLocation GUIDE_ICON = WcwtMod.id("textures/guis/tutorial_guide_icon.png");
    private static final String SOUND_MUFFLER = "extremesoundmuffler";

    private final Inventory playerInventory;
    private final boolean collapsed;
    private final ExtendedPanelLayout layout;

    private final NetworkItems items;
    private final ViewCellsPanel viewCells = new ViewCellsPanel(this);
    private final ExtendedPanels panels;
    private final PatternCacheView patternCache;
    private final ProviderListView providers;
    private final ToolkitView toolkit;
    private final ManualWorkspaceView workspace;
    private final PatternEncodingView encoding;
    private final KeyTypeFilters keyTypeFilters;
    private final TopActionButton guideButton;
    private final TopActionButton settingsButton;
    private final TopActionButton magnetButton;
    private final TerminalGuide guide;
    private final PracticeHints practiceHints;

    private long lastGameTime = Long.MIN_VALUE;
    private boolean firstFrameOfTick = true;
    /** Whether something other than a slot has used the last press of a mouse button. */
    private boolean pressTaken;
    private boolean ignoreSlotClicks;

    public WirelessComprehensiveWorkTerminalScreen(WirelessComprehensiveWorkTerminalMenu menu,
                                                   Inventory playerInventory,
                                                   Component title) {
        this(menu, playerInventory, title, menu.isTerminalCollapsed());
    }

    private WirelessComprehensiveWorkTerminalScreen(WirelessComprehensiveWorkTerminalMenu menu,
                                                    Inventory playerInventory,
                                                    Component title,
                                                    boolean collapsed) {
        super(menu, playerInventory, title, WcwtTextRendering.applyToStyle(
                StyleManager.loadStyleDoc("/" + (collapsed ? COLLAPSED_LAYOUT : LAYOUT))));
        this.playerInventory = playerInventory;
        this.collapsed = collapsed;
        this.layout = ExtendedPanelLayout.load(
                ResourceLocation.fromNamespaceAndPath("ae2", collapsed ? COLLAPSED_LAYOUT : LAYOUT));
        prepareKeyTypeSelection();

        // All widgets with a position in the layout file have to be added here, before init() places them.
        items = new NetworkItems(this, repo);
        addToLeftToolbar(new FavoriteItemsButton(WcwtFavorites::isEnabled, button -> items.toggleFavoritesFirst()));
        addToLeftToolbar(viewCells.button());
        if (menu.getMenuHost().getItemStack().getItem() instanceof ItemWUT) {
            addToLeftToolbar(cycleTerminalButton());
        }
        widgets.add("player", new PlayerEntityWidget(Objects.requireNonNull(Minecraft.getInstance().player)));
        panels = new ExtendedPanels(this, widgets);
        patternCache = new PatternCacheView(this);
        providers = new ProviderListView(this);
        toolkit = new ToolkitView(this, panels.toolkit());
        workspace = new ManualWorkspaceView(this);
        encoding = new PatternEncodingView(this);
        keyTypeFilters = new KeyTypeFilters(this, repo::updateView);

        var muteButton = new TopActionButton(WCWT_STATES, 80, 0, 16, 16, 256, 256,
                Component.translatable("gui.wcwt.top_action.mute"), button -> openSoundMuffler());
        muteButton.visible = ModList.get().isLoaded(SOUND_MUFFLER);
        widgets.add("turn_off_sound_button", muteButton);
        guideButton = new TopActionButton(GUIDE_ICON, 0, 0, 10, 10, 10, 10,
                Component.translatable("gui.wcwt.top_action.guide"), button -> guide().openMenu());
        widgets.add("onboardingGuideButton", guideButton);
        settingsButton = new TopActionButton(AE2_STATES, 32, 65, 16, 15, 256, 256,
                Component.translatable("gui.ae2wtlib.wireless_terminal_settings_title"),
                button -> switchToScreen(new WirelessSettingsSubScreen(this)));
        widgets.add("wirelessTerminalSettingsButton", settingsButton);
        magnetButton = new TopActionButton(WTLIB_ICONS, 0, 0, 16, 16, 128, 128,
                Component.translatable("gui.ae2wtlib.Magnet"), button -> menu.openWcwtMagnetMenu());
        TerminalSection.setVisible(magnetButton, false);
        widgets.add("magnetCardMenuButton", magnetButton);
        widgets.add("trashButton", new TopActionButton(WTLIB_ICONS, 0, 32, 16, 16, 128, 128,
                Component.translatable("gui.ae2wtlib.trash"), button -> menu.openWcwtTrashMenu()));

        guide = new TerminalGuide(this, guideButton);
        practiceHints = new PracticeHints(this, guideButton);
        viewCells.takeOver(widgets);
    }

    /** Makes the window for choosing key types, which AE2 made for a few of them, large enough for all. */
    private static void prepareKeyTypeSelection() {
        try {
            var background = StyleManager.loadStyleDoc("/screens/key_type_selection.json").getGeneratedBackground();
            if (background != null) {
                background.setHeight(20 + AEKeyTypes.getAll().size() * 20 + 6);
            }
        } catch (RuntimeException ignored) {
            // Then AE2 does this when the window is opened.
        }
    }

    private void openSoundMuffler() {
        if (!WcwtReflect.runStatic(SOUND_MUFFLER, "com.leobeliik.extremesoundmuffler.SoundMufflerCommon",
                "openMainScreen")) {
            getPlayer().displayClientMessage(Component.translatable("gui.wcwt.top_action.unavailable"), true);
        }
    }

    @Override
    public void init() {
        super.init();
        items.init();
        providers.init();
        // The upgrade cards have as many rows as the item list, and the buttons are below them.
        panels.init(getVisibleRows());
        viewCells.updateSlots();
        addOverlay(viewCells);
        toolkit.init();
        addOverlay(toolkit);
        encoding.init();
        workspace.init();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!WcwtPracticeClient.inRoom() && !guide.isActive() && !WcwtClientConfig.hasSeenGuideTopic("practice_intro")) {
            guide.openMenu();
        }
    }

    @Override
    protected void updateBeforeRender() {
        if (menu.isTerminalCollapsed() != collapsed) {
            reopen();
            return;
        }
        super.updateBeforeRender();
        var level = Minecraft.getInstance().level;
        long gameTime = level != null ? level.getGameTime() : lastGameTime + 1;
        firstFrameOfTick = gameTime != lastGameTime;
        lastGameTime = gameTime;
        if (firstFrameOfTick) {
            // Reads the upgrade cards from the item, which is too much work for every frame.
            TerminalSection.setVisible(magnetButton,
                    WcwtWirelessFeatures.hasMagnetCardInstalled(menu.getMenuHost().getItemStack()));
        }
        items.update();
        keyTypeFilters.update();
        panels.update();
        toolkit.update();
        workspace.update();
        encoding.update();
        patternCache.update();
        providers.update();
    }

    /** Shows the small or the large version of the terminal. */
    void setCollapsed(boolean collapsed) {
        menu.setTerminalCollapsed(collapsed);
        PacketDistributor.sendToServer(new TerminalCollapsePacket(menu.containerId, collapsed));
        reopen();
    }

    /** The two versions have different layout files, so each needs a screen of its own. */
    private void reopen() {
        var next = new WirelessComprehensiveWorkTerminalScreen(menu, playerInventory, title, menu.isTerminalCollapsed());
        next.panels.copyFrom(panels);
        next.viewCells.copyFrom(viewCells);
        next.providers.copyFrom(providers);
        next.toolkit.copyFrom(toolkit);
        next.guide.copyFrom(guide);
        next.items.copyFrom(items);
        switchToScreen(next);
    }

    // For the parts of the terminal

    static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    ExtendedPanelLayout layout() {
        return layout;
    }

    boolean isCollapsed() {
        return collapsed;
    }

    /** True in one frame per tick, for work that has no effect on the others. */
    boolean isFirstFrameOfTick() {
        return firstFrameOfTick;
    }

    ExtendedPanels panels() {
        return panels;
    }

    ProviderListView providers() {
        return providers;
    }

    ToolkitView toolkit() {
        return toolkit;
    }

    ManualWorkspaceView workspace() {
        return workspace;
    }

    PatternEncodingView encoding() {
        return encoding;
    }

    TerminalGuide guide() {
        return guide;
    }

    PracticeHints practiceHints() {
        return practiceHints;
    }

    Scrollbar addScrollbar(String id) {
        var scrollbar = widgets.addScrollBar(id, Scrollbar.SMALL);
        scrollbar.setCaptureMouseWheel(false);
        return scrollbar;
    }

    /** Adds a widget that has a position in the layout file. Only possible in the constructor. */
    void addStyledWidget(String id, AbstractWidget widget) {
        widgets.add(id, widget);
    }

    @Nullable
    AbstractWidget styledWidget(String id) {
        return WidgetLookup.widget(widgets, id);
    }

    void addSectionWidget(AbstractWidget widget) {
        addRenderableWidget(widget);
    }

    /** Adds widgets that are drawn before all others. */
    void addSectionWidgetsBehind(List<? extends AbstractWidget> widgets) {
        widgets.forEach(this::addRenderableWidget);
        renderables.removeAll(widgets);
        renderables.addAll(0, widgets);
    }

    /** Draws something on top of everything that was added before. */
    void addOverlay(Renderable overlay) {
        renderables.remove(overlay);
        renderables.add(overlay);
    }

    boolean isMouseOver(Slot slot, double mouseX, double mouseY) {
        return isHovering(slot, mouseX, mouseY);
    }

    // For AE2, AE2 Wireless Terminals and other mods

    @Override
    public WTMenuHost getHost() {
        return menu.getMenuHost();
    }

    @Override
    public void storeState() {
        super.storeState();
        menu.getMenuHost().markForSave();
    }

    public AdvancedCodingPanel getAdvancedCodingPanel() {
        return panels.advancedCoding();
    }

    public DrivePanel getDrivePanel() {
        return panels.drive();
    }

    @Override
    public List<Rect2i> getExclusionZones() {
        var zones = new ExclusionZones(this);
        panels.addTo(zones);
        zones.addSmallInTerminal(viewCells.bounds());
        var hint = WcwtPracticeClient.overlayBounds(this);
        if (hint != null) {
            zones.list().add(hint);
        }
        return zones.list();
    }

    /** The terminal with the buttons to the left of it, but without what is far away. */
    public Rect2i getJeiGuiBounds() {
        int guiLeft = leftPos;
        for (var zone : super.getExclusionZones()) {
            int top = Math.max(0, zone.getY());
            int bottom = Math.min(height, zone.getY() + zone.getHeight());
            int left = Math.max(0, zone.getX());
            int right = Math.min(leftPos, zone.getX() + zone.getWidth());
            if (bottom > top && right > left && right - left <= 40) {
                guiLeft = Math.min(guiLeft, left);
            }
        }
        return new Rect2i(guiLeft, topPos, leftPos + imageWidth - guiLeft, imageHeight);
    }

    public void updateDriveList(DriveListPacket packet) {
        panels.updateDrives(packet);
    }

    public void updateDriveCellDetail(DriveCellDetailPacket packet) {
        panels.setDriveDetail(packet);
    }

    /** Shows the providers the menu has received since the last call. */
    public void takePatternProviders() {
        providers.takeProviders();
    }

    public void focusPatternProviderSlot(long providerId, int slot) {
        providers.focus(providerId, slot);
    }

    public boolean toggleFavoriteForHoveredRepoSlot() {
        return !isTypingInPatternManagementField() && items.toggleFavorite(hoveredSlot);
    }

    public boolean handleExtendedUiHotkey(int keyCode, int scanCode) {
        return panels.hotkeyPressed(keyCode, scanCode);
    }

    public boolean isTypingInPatternManagementField() {
        return styledWidget("search") instanceof AETextField search && search.isFocused()
                || providers.toolbar().isTyping()
                || workspace.isTyping()
                || panels.drive().isSearchFocused();
    }

    /** Puts the name of whatever the player points at into the search fields. */
    public boolean fillProviderSearchFromJeiIngredient() {
        String name = HoveredName.find(hoveredSlot);
        if (name == null) {
            return false;
        }
        if (styledWidget("search") instanceof AETextField search) {
            search.setValue(name);
        }
        if (WcwtClientConfig.fillSearchHotkeySyncPatternManagement()) {
            providers.toolbar().setSearchText(name);
        }
        return true;
    }

    // Drawing

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        // Nothing below the guide reacts to the mouse.
        boolean covered = guide.isActive();
        super.render(guiGraphics, covered ? TerminalSection.HIDDEN : mouseX, covered ? TerminalSection.HIDDEN : mouseY,
                partialTicks);
    }

    @Override
    public void drawBG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        super.drawBG(guiGraphics, offsetX, offsetY, mouseX, mouseY, partialTicks);
        items.renderBackground(guiGraphics);
        workspace.renderBackground(guiGraphics, mouseX, mouseY);
        encoding.renderBackground(guiGraphics, mouseX, mouseY);
        toolkit.renderBackground(guiGraphics);
    }

    @Override
    public void renderSlot(GuiGraphics guiGraphics, Slot slot) {
        if (slot instanceof RepoSlot) {
            items.renderSlot(guiGraphics, slot, graphics -> super.renderSlot(graphics, slot));
            return;
        }
        items.finishSlots(guiGraphics);
        if (isDrawnByProviderList(slot) || panels.renderSlot(guiGraphics, slot)) {
            return;
        }
        patternCache.renderSelection(guiGraphics, slot);
        if (!(slot instanceof ToolkitSlot toolkitSlot && toolkit.renderMemory(guiGraphics, toolkitSlot))) {
            super.renderSlot(guiGraphics, slot);
        }
        items.renderCraftableMark(guiGraphics, slot);
        panels.renderCurioToggle(guiGraphics, slot);
    }

    private boolean isDrawnByProviderList(Slot slot) {
        return menu.getSlotSemantic(slot) == WcwtSlotSemantics.WCWT_PATTERN_PROVIDER;
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics guiGraphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        if (isDrawnByProviderList(slot)) {
            return;
        }
        items.finishSlots(guiGraphics);
        super.renderSlotHighlight(guiGraphics, slot, mouseX, mouseY, partialTick);
        items.renderOverHighlight(guiGraphics, slot);
        panels.renderCurioToggle(guiGraphics, slot);
    }

    @Override
    public void drawFG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        items.finishSlots(guiGraphics);
        super.drawFG(guiGraphics, offsetX, offsetY, mouseX, mouseY);
        workspace.renderLabels(guiGraphics);
        providers.render(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        panels.renderOverlay(guiGraphics);
        if (panels.renderTooltip(guiGraphics, mouseX, mouseY)
                || encoding.renderTooltip(guiGraphics, mouseX, mouseY)
                || workspace.renderTooltip(guiGraphics, mouseX, mouseY)
                || toolkit.renderTooltip(guiGraphics, mouseX, mouseY)
                || providers.renderTooltip(guiGraphics, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = super.getTooltipFromContainerItem(stack);
        return hoveredSlot == null ? lines : items.tooltip(hoveredSlot, lines);
    }

    // Mouse

    /** Clicks on the guide are handled before recipe viewers see them. */
    boolean guideClicked(double mouseX, double mouseY, int button) {
        pressTaken = guide.clicked(mouseX, mouseY, button);
        return pressTaken;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressTaken = guideClicked(mouseX, mouseY, button) || sectionClicked(mouseX, mouseY, button);
        if (pressTaken) {
            return true;
        }
        setDragging(false);
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        // Only true again if one of the widgets has used the press.
        pressTaken = isDragging();
        return handled;
    }

    private boolean sectionClicked(double mouseX, double mouseY, int button) {
        if (minecraft.options.keyPickItem.matchesMouse(button) && encoding.editAmount(mouseX, mouseY)
                || button == 1 && providers.toolbar().rightClicked(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 || button == 1) {
            providers.beforeClick(mouseX, mouseY);
        }
        if (button == 0 && (workspace.clicked(mouseX, mouseY) || encoding.clicked(mouseX, mouseY))
                || toolkit.clicked(mouseX, mouseY, button)
                || panels.clicked(mouseX, mouseY, button)) {
            return true;
        }
        return button == 0 && (providers.clicked(mouseX, mouseY) || providers.quickInsert(mouseX, mouseY)
                || patternCache.clicked(mouseX, mouseY));
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        // With an item on the cursor, the game handles the release of a button like a click.
        ignoreSlotClicks = panels.released(mouseX, mouseY, button) || pressTaken;
        pressTaken = false;
        try {
            return super.mouseReleased(mouseX, mouseY, button);
        } finally {
            ignoreSlotClicks = false;
        }
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        return !panels.contains(mouseX, mouseY) && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
    }

    @Override
    protected void slotClicked(@Nullable Slot slot, int slotIdx, int mouseButton, ClickType clickType) {
        if (ignoreSlotClicks
                || slot != null && (workspace.clicked(slot, mouseButton) || patternCache.isLocked(slot))) {
            return;
        }
        super.slotClicked(slot, slotIdx, mouseButton, clickType);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return panels.dragged(mouseX, mouseY, button, dragX, dragY)
                || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return guide.scrolled(mouseX, mouseY, scrollY)
                || panels.scrolled(mouseX, mouseY, scrollY)
                || patternCache.scrolled(mouseX, mouseY, scrollY)
                || encoding.scrolled(mouseX, mouseY, scrollY)
                || workspace.scrolled(mouseX, mouseY, scrollY)
                || providers.scrolled(mouseX, mouseY, scrollY)
                || toolkit.scrolled(mouseX, mouseY, scrollY)
                || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // Keyboard

    @Override
    public boolean charTyped(char character, int modifiers) {
        return guide.isActive()
                || panels.drive().charTyped(character, modifiers)
                || providers.toolbar().charTyped(character, modifiers)
                || super.charTyped(character, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return guide.keyPressed(keyCode, scanCode, modifiers)
                || panels.drive().keyPressed(keyCode, scanCode, modifiers)
                || providers.toolbar().keyPressed(keyCode, scanCode, modifiers)
                || workspace.keyPressed(keyCode, scanCode, modifiers)
                || WcwtKeybindings.TOGGLE_FAVORITE_ITEM.matches(keyCode, scanCode) && toggleFavoriteForHoveredRepoSlot()
                || super.keyPressed(keyCode, scanCode, modifiers);
    }
}
