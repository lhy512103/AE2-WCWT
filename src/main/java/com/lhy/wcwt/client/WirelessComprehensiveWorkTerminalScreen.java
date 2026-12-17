package com.lhy.wcwt.client;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.client.gui.me.items.CraftingTermScreen;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.network.ServerboundPacket;
import appeng.core.network.serverbound.InventoryActionPacket;
import appeng.helpers.InventoryAction;
import appeng.menu.slot.AppEngSlot;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.Point;
import appeng.core.localization.ButtonToolTips;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.api.stacks.AEKeyType;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import de.mari_023.ae2wtlib.api.gui.ScrollingUpgradesPanel;
import de.mari_023.ae2wtlib.api.terminal.IUniversalTerminalCapable;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import de.mari_023.ae2wtlib.api.terminal.ItemWUT;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.panels.*;
import com.lhy.wcwt.client.gui.widgets.*;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ExtendedUIPacket;
import com.lhy.wcwt.network.TerminalCollapsePacket;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeOverlay.Hint;
import com.lhy.wcwt.menu.CurioSlot;
import com.lhy.wcwt.menu.ToolkitSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import appeng.parts.encoding.EncodingMode;
import org.anti_ad.mc.ipn.api.IPNButton;
import org.anti_ad.mc.ipn.api.IPNGuiHint;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 无线综合工作终端界面
 * 集成了多个AE2附属模组的功能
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
    private static final String STYLE_PATH = "/screens/wcwt/wireless_comprehensive_work_terminal.json";
    private static final String ZOOMOUT_STYLE_PATH = "/screens/wcwt/wireless_comprehensive_work_terminal_zoomout.json";

    // ─── 可选模组的反射目标（统一走 WcwtReflect，缺失时自动降级，不影响进游戏） ───
    private static final String ESM_SOUND_MUFFLER_COMMON =
            "com.leobeliik.extremesoundmuffler.SoundMufflerCommon";

    private static final int JEI_TOP_NAVIGATION = 28;
    private static final int JEI_BOTTOM_SEARCH = 28;
    private static final int JEI_RESERVED_COLUMNS_PX = 2 * 18 + 12;

    
    // 扩展UI按钮
    private CollapseToggleButton collapseToggleButton;
    private ExtendedUIButton advancedCodingButton;
    private ExtendedUIButton cosmeticArmorButton;
    private ExtendedUIButton curiosButton;
    private ExtendedUIButton toolboxButton;
    private ExtendedUIButton toolkitButton;
    private ExtendedUIButton resonatingLightningPatternCodingButton;
    private ExtendedUIButton driveButton;
    private FavoriteItemsButton favoriteItemsButton;
    private final ViewCellsPanel viewCells = new ViewCellsPanel(this);
    private final ProviderListView providers;
    private final ToolkitView toolkit;
    private final PatternCacheView patternCache;
    private final ManualWorkspaceView workspace;
    private final PatternEncodingView encoding;


    
    
    // 过滤显示按钮
    private ItemDisplayButton itemDisplayButton;
    private FluidDisplayButton fluidDisplayButton;
    private OtherTypesDisplayButton otherTypesDisplayButton;
    private TopActionButton muteButton;
    private TopActionButton onboardingGuideButton;
    private TopActionButton wirelessTerminalSettingsButton;
    private TopActionButton magnetCardMenuButton;
    private TopActionButton trashButton;
    @Nullable
    private Boolean onboardingOriginalCollapsed;
    @Nullable
    private String onboardingSavedSearch;
    @Nullable
    private String onboardingSavedMapping;
    private boolean onboardingMappingDemoActive;
    private final com.lhy.wcwt.client.gui.WcwtOnboardingOverlay onboardingOverlay =
            new com.lhy.wcwt.client.gui.WcwtOnboardingOverlay(
                    this::locateOnboardingTarget,
                    new com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.StepListener() {
                        @Override
                        public void onStepEnter(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic topic,
                                                com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step step) {
                            handleOnboardingStepEnter(topic, step);
                        }

                        @Override
                        public void onGuideClose(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic topic) {
                            handleOnboardingGuideClose(topic);
                        }
                    });
    
    // 扩展UI面板
    private AdvancedCodingPanel advancedCodingPanel;
    private CosmeticArmorPanel cosmeticArmorPanel;
    private CuriosPanel curiosPanel;
    private ToolboxPanel toolboxPanel;
    private ToolkitPanel toolkitPanel;
    private ResonatingLightningPatternCodingPanel resonatingLightningPatternCodingPanel;
    private com.lhy.wcwt.client.gui.panels.DrivePanel drivePanel;
    /** Last drive data from the server, kept so a re-init (resize, returning from a sub screen) needs no re-sync. */
    private List<com.lhy.wcwt.network.DriveListPacket.Drive> lastDriveList = List.of();
    private @Nullable com.lhy.wcwt.network.DriveCellDetailPacket lastDriveDetail;

    // 滚动升级槽面板（当前恢复为 WTLib 原版实现）
    // 如果以后想恢复“奇点槽始终占位、不随量子桥卡出现而跳位”的自定义行为：
    // 1. 把这里改回 `private WcwtScrollingUpgradesPanel upgradesPanel;`
    // 2. 构造器里把 `new ScrollingUpgradesPanel(...)` 改回 `new WcwtScrollingUpgradesPanel(...)`
    private ScrollingUpgradesPanel upgradesPanel;
    /** 元件工作台升级槽滚动面板：显示在右侧 WTLib 升级槽面板正下方，默认 2 行。 */
    private CellScrollingUpgradesPanel cellUpgradesPanel;
    /** 饰品界面滑块：Curios 真实槽位按 6 列、9 行分页显示。 */
    private Scrollbar curiosScrollbar;
    private int extendedUiAvailabilityMask = -1;
    private boolean extendedUiAvailabilityMaskResolved;
    private final boolean[] cosmeticArmorVisible = new boolean[4];
    /** Game time seen by the previous frame; work that can only change once per tick is gated on it. */
    private long lastUpdateGameTime = Long.MIN_VALUE;
    private boolean firstFrameOfTick = true;
    private int lastExtendedUiButtonMask = -1;
    private IExtendedUIHost.ExtendedUIType lastExtendedUiVisibilityType = null;
    private boolean lastExtendedUiToolkitInManagementArea;
    private boolean extendedUiVisibilityDirty = true;
    private boolean panelSlotActivityDirty = true;
    private boolean lastAdvancedPanelOpen;
    private boolean lastResonatingPanelOpen;
    private boolean lastCosmeticPanelOpen;
    private boolean lastCuriosPanelOpen;
    private boolean lastToolboxPanelOpen;
    private boolean lastCellUpgradesPanelVisible;
    private int lastCuriosSlotScroll = Integer.MIN_VALUE;
    private final Inventory playerInventory;
    private final boolean collapsedLayout;
    private final ExtendedPanelLayout mainLayout;
    private ExtendedPanelLayout.Rect pinnedRowOverlayRect =
            new ExtendedPanelLayout.Rect(7, 272, 324, 18);

    private final List<Slot> favoritedRepoSlots = new ArrayList<>();
    private boolean repoSlotsPending;
    private static final int PLAYER_INVENTORY_SLOT_HIT_SIZE = 18;
    private static final Point HIDDEN_SLOT_POS = new Point(-9999, -9999);
    private static final ResourceLocation CURIOS_INVENTORY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("curios", "textures/gui/curios/inventory.png");
    private static final ResourceLocation AE2_STATES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation WCWT_GUI_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wireless_comprehensive_work_terminal_gui.png");
    private static final ResourceLocation WCWT_STATES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation TUTORIAL_GUIDE_ICON =
            ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "textures/guis/tutorial_guide_icon.png");
    private static final ResourceLocation WTLIB_ICONS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/wtlib/guis/icons.png");
    
    private boolean lastObservedLinkConnected;
    private boolean observedLinkConnectionOnce;
    private final Set<AEKey> craftableIndicatorKeys = new HashSet<>();
    private boolean craftableIndicatorsChanged = true;
    private boolean attemptedRestoreManagementToolkitOpenState;
    private boolean rebuildingFavoriteRepoView;
    
    static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    ExtendedPanelLayout layout() {
        return mainLayout;
    }

    boolean isCollapsed() {
        return collapsedLayout;
    }

    /** Whether the toolkit takes the place of the provider list. */
    boolean isToolkitInProviderArea() {
        return toolkit.isInProviderArea();
    }

    Scrollbar addScrollbar(String id) {
        var scrollbar = widgets.addScrollBar(id, Scrollbar.SMALL);
        scrollbar.setCaptureMouseWheel(false);
        return scrollbar;
    }

    ProviderListView providers() {
        return providers;
    }

    boolean isFirstFrameOfTick() {
        return firstFrameOfTick;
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

    /** Draws something on top of everything that was added before. */
    private void addOverlay(Renderable overlay) {
        renderables.remove(overlay);
        renderables.add(overlay);
    }

    boolean isMouseOver(Slot slot, double mouseX, double mouseY) {
        return isHovering(slot, mouseX, mouseY);
    }

    private static boolean isWutHost(WirelessComprehensiveWorkTerminalMenu menu) {
        var host = menu.getMenuHost();
        return host != null && host.getItemStack().getItem() instanceof ItemWUT;
    }

    @Override
    public WTMenuHost getHost() {
        return getMenu().getMenuHost();
    }

    @Override
    public boolean isHandlingRightClick() {
        return false;
    }

    @Override
    public void storeState() {
        super.storeState();
        getMenu().getMenuHost().markForSave();
    }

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
                StyleManager.loadStyleDoc(collapsed ? ZOOMOUT_STYLE_PATH : STYLE_PATH)));
        this.playerInventory = playerInventory;
        this.collapsedLayout = collapsed;
        this.mainLayout = ExtendedPanelLayout.load(ResourceLocation.fromNamespaceAndPath(
                "ae2",
                collapsed
                        ? "screens/wcwt/wireless_comprehensive_work_terminal_zoomout.json"
                        : "screens/wcwt/wireless_comprehensive_work_terminal.json"));
        WcwtFavorites.ensureLoaded();
        hookRepoUpdateListener();
        favoriteItemsButton = addToLeftToolbar(new FavoriteItemsButton(WcwtFavorites::isEnabled,
                btn -> toggleFavoritedItemsFirst()));
        addToLeftToolbar(viewCells.button());
        if (isWutHost(menu)) {
            addToLeftToolbar(cycleTerminalButton());
        }
        widgets.add("player", new PlayerEntityWidget(Objects.requireNonNull(Minecraft.getInstance().player)));

        var host = menu.getMenuHost();

        // 注册带滑块的滚动升级面板（当前使用 WTLib 原版实现）
        // 槽位顺序：先放 SINGULARITY 槽（ScrollingUpgradesPanel 约定第一槽为奇点槽），再放普通升级槽
        //
        // 如果以后想切回 WCWT 自定义稳定版，请把下面这行：
        //   upgradesPanel = new ScrollingUpgradesPanel(...)
        // 改成：
        //   upgradesPanel = new WcwtScrollingUpgradesPanel(...)
        if (host != null) {
            var allUpgradeSlots = new ArrayList<>(menu.getSlots(AE2wtlibSlotSemantics.SINGULARITY));
            allUpgradeSlots.addAll(menu.getSlots(SlotSemantics.UPGRADE));
            upgradesPanel = new ScrollingUpgradesPanel(allUpgradeSlots, host, widgets, host::getUpgrades);
            widgets.add("scrollingUpgrades", upgradesPanel);

            cellUpgradesPanel = new CellScrollingUpgradesPanel(
                    new ArrayList<>(menu.getSlots(WcwtSlotSemantics.WCWT_CELL_UPGRADE)), widgets,
                    this::getCurrentCellWorkbenchStack);
            widgets.add("cellScrollingUpgrades", cellUpgradesPanel);
        }

        patternCache = new PatternCacheView(this);
        providers = new ProviderListView(this);
        toolkit = new ToolkitView(this);

        curiosScrollbar = widgets.addScrollBar("curios_scrollbar", Scrollbar.SMALL);
        curiosScrollbar.setHeight(CuriosPanel.DEFAULT_SCROLLBAR_HEIGHT);
        curiosScrollbar.setCaptureMouseWheel(false);

        prewarmKeyTypeSelectionScreenHeight();
        craftableIndicatorsChanged = true;

        // Widgets with a position in the layout file have to be added before init() places them.
        workspace = new ManualWorkspaceView(this);
        encoding = new PatternEncodingView(this);

        // 显示过滤按钮
        itemDisplayButton = new ItemDisplayButton(btn -> selectKeyTypePreset(KeyTypePreset.ITEMS));
        widgets.add("item_display_button", itemDisplayButton);

        fluidDisplayButton = new FluidDisplayButton(btn -> selectKeyTypePreset(KeyTypePreset.FLUIDS));
        widgets.add("fluid_display_button", fluidDisplayButton);

        otherTypesDisplayButton = new OtherTypesDisplayButton(btn -> selectKeyTypePreset(KeyTypePreset.OTHERS));
        widgets.add("no_item_fluid_display_button", otherTypesDisplayButton);

        muteButton = new TopActionButton(WCWT_STATES_TEXTURE, 80, 0, 16, 16, 256, 256,
                Component.translatable("gui.wcwt.top_action.mute"), btn -> openExtremeSoundMuffler());
        muteButton.visible = ModList.get().isLoaded("extremesoundmuffler");
        widgets.add("turn_off_sound_button", muteButton);

        onboardingGuideButton = new TopActionButton(TUTORIAL_GUIDE_ICON, 0, 0, 10, 10, 10, 10,
                Component.translatable("gui.wcwt.top_action.guide"),
                btn -> openPracticeGuide());
        widgets.add("onboardingGuideButton", onboardingGuideButton);

        wirelessTerminalSettingsButton = new TopActionButton(AE2_STATES_TEXTURE, 32, 65, 16, 15, 256, 256,
                Component.translatable("gui.ae2wtlib.wireless_terminal_settings_title"),
                btn -> openWirelessTerminalSettings());
        widgets.add("wirelessTerminalSettingsButton", wirelessTerminalSettingsButton);

        magnetCardMenuButton = new TopActionButton(WTLIB_ICONS_TEXTURE, 0, 0, 16, 16, 128, 128,
                Component.translatable("gui.ae2wtlib.Magnet"),
                btn -> menu.openWcwtMagnetMenu());
        magnetCardMenuButton.visible = false;
        magnetCardMenuButton.active = false;
        widgets.add("magnetCardMenuButton", magnetCardMenuButton);

        trashButton = new TopActionButton(WTLIB_ICONS_TEXTURE, 0, 32, 16, 16, 128, 128,
                Component.translatable("gui.ae2wtlib.trash"),
                btn -> menu.openWcwtTrashMenu());
        widgets.add("trashButton", trashButton);

        viewCells.takeOver(widgets);
    }

    private void openExtremeSoundMuffler() {
        boolean opened = WcwtReflect.runStatic("extremesoundmuffler", ESM_SOUND_MUFFLER_COMMON, "openMainScreen");
        if (!opened) {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                player.displayClientMessage(Component.translatable("gui.wcwt.top_action.unavailable"), true);
            }
        }
    }

    private void openWirelessTerminalSettings() {
        switchToScreen(new WirelessSettingsSubScreen(this));
    }

    @Override
    public void init() {
        super.init();
        pinnedRowOverlayRect = mainLayout.widget("pinned_row_overlay", pinnedRowOverlayRect, imageWidth, imageHeight);
        providers.init();
        craftableIndicatorsChanged = true;
        syncRepoRowSize();
        // 升级槽 maxRows 与终端风格联动（参考 WTLib WCT/WAT/WET 的标准做法）。
        // 切换"小/中/大终端"会让 ME 网格行数变化 → getVisibleRows() 变化 → 升级槽行数也跟着变。
        if (upgradesPanel != null) {
            upgradesPanel.setMaxRows(Math.max(2, getVisibleRows()));
        }
        if (cellUpgradesPanel != null) {
            cellUpgradesPanel.setMaxRows(2);
        }
        // 扩展按钮位置依赖升级槽实际高度，必须在 setMaxRows 之后调用。
        initExtendedUIButtons();
        initializePanels();
        markExtendedUiLayoutDirty();
        viewCells.updateSlots();
        addOverlay(viewCells);
        toolkit.init(toolkitPanel);
        addOverlay(toolkit);
        encoding.init();
        workspace.init();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!WcwtPracticeClient.inRoom() && !onboardingOverlay.isActive()
                && !WcwtClientConfig.hasSeenGuideTopic("practice_intro")) {
            openPracticeGuide();
        }
    }

    private void syncRepoRowSize() {
        int firstRepoRowY = Integer.MIN_VALUE;
        int columns = 0;

        for (Slot slot : menu.slots) {
            if (!(slot instanceof RepoSlot)) {
                continue;
            }

            if (firstRepoRowY == Integer.MIN_VALUE) {
                firstRepoRowY = slot.y;
            }

            if (slot.y != firstRepoRowY) {
                break;
            }

            columns++;
        }

        if (columns > 0) {
            repo.setRowSize(columns);
        }

    }


    private void renderPinnedRowBackgroundOverlay(GuiGraphics guiGraphics, int offsetX, int offsetY) {
        if (!repo.hasPinnedRow()) {
            return;
        }
        guiGraphics.blit(
                WCWT_GUI_TEXTURE,
                offsetX + pinnedRowOverlayRect.left(),
                offsetY + pinnedRowOverlayRect.top(),
                7,
                307,
                pinnedRowOverlayRect.width(),
                pinnedRowOverlayRect.height(),
                512,
                512);
    }

    private void hookRepoUpdateListener() {
        repo.setUpdateViewListener(() -> {
            rebuildFavoriteRepoView();
            invokeMeStorageUpdateScrollbar();
            craftableIndicatorsChanged = true;
        });
    }

    private void rebuildFavoriteRepoView() {
        if (rebuildingFavoriteRepoView) {
            return;
        }
        if (!repo.isEnabled()) {
            return;
        }

        rebuildingFavoriteRepoView = true;
        try {
            if (!WcwtFavorites.isEnabled() || WcwtFavorites.isEmpty()) {
                return;
            }

            @SuppressWarnings("unchecked")
            var view = (List<GridInventoryEntry>) WcwtReflect
                    .findDeclaredField(appeng.client.gui.me.common.Repo.class, "view")
                    .flatMap(field -> WcwtReflect.readField(repo, field))
                    .orElse(null);
            if (view == null || view.size() < 2) {
                return;
            }

            List<GridInventoryEntry> favorited = new ArrayList<>();
            List<GridInventoryEntry> normal = new ArrayList<>();
            for (var entry : view) {
                if (entry == null || entry.getWhat() == null) {
                    continue;
                }
                if (WcwtFavorites.isFavorited(entry.getWhat())) {
                    favorited.add(entry);
                } else {
                    normal.add(entry);
                }
            }

            if (favorited.isEmpty()) {
                return;
            }

            view.clear();
            view.addAll(favorited);
            view.addAll(normal);
        } finally {
            rebuildingFavoriteRepoView = false;
        }
    }

    private void toggleFavoritedItemsFirst() {
        WcwtFavorites.setEnabled(!WcwtFavorites.isEnabled());
        repo.updateView();
        invokeMeStorageUpdateScrollbar();
    }

    public boolean toggleFavoriteForHoveredRepoSlot() {
        if (isTypingInPatternManagementField()) {
            return false;
        }
        if (!(hoveredSlot instanceof RepoSlot repoSlot)) {
            return false;
        }
        GridInventoryEntry entry = repoSlot.getEntry();
        if (entry == null || entry.getWhat() == null) {
            return false;
        }
        WcwtFavorites.toggle(entry.getWhat());
        repo.updateView();
        invokeMeStorageUpdateScrollbar();
        return true;
    }

    private void invokeMeStorageUpdateScrollbar() {
        // AE2 的 updateScrollbar 是私有实现，找不到时只丢一次 warn 并跳过：
        // 这一路只影响滚动条刷新，不该因为上游改了内部方法名就让收藏功能崩掉。
        WcwtReflect.findDeclaredMethod(MEStorageScreen.class, "updateScrollbar")
                .ifPresent(method -> WcwtReflect.run(this, method));
    }

    private Set<AEKey> craftableIndicatorKeys() {
        if (craftableIndicatorsChanged) {
            craftableIndicatorsChanged = false;
            craftableIndicatorKeys.clear();
            if (repo.isEnabled()) {
                for (var entry : repo.getAllEntries()) {
                    if (entry.isCraftable()) {
                        craftableIndicatorKeys.add(entry.getWhat());
                    }
                }
            }
        }
        return craftableIndicatorKeys;
    }

    /** 扩展UI按钮每次 init() 重新注册（因为 addRenderableWidget 会被 clearWidgets() 清空）。*/
    private void initExtendedUIButtons() {
        var host = menu.getMenuHost();
        if (host == null) return;

        collapseToggleButton = new CollapseToggleButton(
                menu::isTerminalCollapsed,
                btn -> toggleTerminalCollapsed());
        advancedCodingButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.ADVANCED_CODING,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.ADVANCED_CODING));
        cosmeticArmorButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR));
        curiosButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.CURIOS,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.CURIOS));
        toolboxButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX));
        toolkitButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.TOOLKIT,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.TOOLKIT));
        resonatingLightningPatternCodingButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING));
        driveButton = new ExtendedUIButton(
                host, IExtendedUIHost.ExtendedUIType.DRIVE,
                btn -> toggleExtendedUI(IExtendedUIHost.ExtendedUIType.DRIVE));

        addRenderableWidget(collapseToggleButton);
        addRenderableWidget(advancedCodingButton);
        addRenderableWidget(cosmeticArmorButton);
        addRenderableWidget(curiosButton);
        addRenderableWidget(toolboxButton);
        addRenderableWidget(toolkitButton);
        addRenderableWidget(resonatingLightningPatternCodingButton);
        addRenderableWidget(driveButton);

        layoutExtendedUIButtons();

        // 调整渲染图层：将它们在 renderables 列表中移到最前面，
        // 从而被后渲染的四个样板按钮遮挡（图层放在下面）。
        renderables.remove(collapseToggleButton);
        renderables.remove(advancedCodingButton);
        renderables.remove(cosmeticArmorButton);
        renderables.remove(curiosButton);
        renderables.remove(toolboxButton);
        renderables.remove(toolkitButton);
        renderables.remove(resonatingLightningPatternCodingButton);
        renderables.remove(driveButton);

        renderables.add(0, driveButton);
        renderables.add(0, resonatingLightningPatternCodingButton);
        renderables.add(0, toolkitButton);
        renderables.add(0, toolboxButton);
        renderables.add(0, curiosButton);
        renderables.add(0, cosmeticArmorButton);
        renderables.add(0, advancedCodingButton);
        renderables.add(0, collapseToggleButton);
    }

    private void layoutExtendedUIButtons() {
        if (collapseToggleButton == null || advancedCodingButton == null || cosmeticArmorButton == null
                || curiosButton == null || toolboxButton == null || toolkitButton == null
                || resonatingLightningPatternCodingButton == null || driveButton == null) {
            return;
        }
        if (extendedUiAvailabilityMask < 0) {
            refreshExtendedUiAvailabilityMask();
        }
        int availableMask = extendedUiAvailabilityMask;
        if (!extendedUiVisibilityDirty && availableMask == lastExtendedUiButtonMask) {
            return;
        }

        // 扩展 UI 按钮位置优先读取 JSON 的 extended_functions_0..7。
        // 折叠按钮固定占据首个槽位，后续按钮按可用状态顺次补位。
        final int EXT_BTN_GAP_TOP = 1;
        final int EXT_BTN_GAP_LEFT = 1;
        int fallbackX;
        var topTab = encoding.tab(EncodingMode.CRAFTING);
        if (topTab.getWidth() > 0) {
            int tabRight = topTab.getX() + topTab.getWidth();
            fallbackX = tabRight + EXT_BTN_GAP_LEFT + 4; // setX = 外框左 + 4
        } else {
            fallbackX = leftPos + 331 + 22 + EXT_BTN_GAP_LEFT + 4;
        }
        int panelHeight = (upgradesPanel != null) ? upgradesPanel.getBounds().getHeight() : 46;
        int fallbackY = topPos + panelHeight + EXT_BTN_GAP_TOP + 2; // setY = 外框顶 + 4
        int extBtnSpacing = 21;

        int visibleIndex = 0;
        visibleIndex = placeFixedExtendedButton(collapseToggleButton, visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(advancedCodingButton, IExtendedUIHost.ExtendedUIType.ADVANCED_CODING,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(cosmeticArmorButton, IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(curiosButton, IExtendedUIHost.ExtendedUIType.CURIOS,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(toolboxButton, IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(toolkitButton, IExtendedUIHost.ExtendedUIType.TOOLKIT,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        visibleIndex = placeExtendedButton(resonatingLightningPatternCodingButton,
                IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        placeExtendedButton(driveButton, IExtendedUIHost.ExtendedUIType.DRIVE,
                visibleIndex, fallbackX, fallbackY, extBtnSpacing);
        lastExtendedUiButtonMask = availableMask;
    }

    private int placeFixedExtendedButton(AbstractWidget button, int visibleIndex,
                                         int fallbackX, int fallbackY, int spacing) {
        button.visible = true;
        button.active = true;
        var fallback = new ExtendedPanelLayout.Rect(fallbackX - leftPos,
                fallbackY - topPos + visibleIndex * spacing, button.getWidth(), button.getHeight());
        var rect = mainLayout.widget("extended_functions_" + visibleIndex, fallback, imageWidth, imageHeight);
        if (rect.left() < -1000 || rect.top() < -1000) {
            rect = fallback;
        }
        int minTopGui = fallback.top();
        rect = new ExtendedPanelLayout.Rect(rect.left(), Math.max(rect.top(), minTopGui), rect.width(),
                rect.height());
        button.setX(leftPos + rect.left());
        button.setY(topPos + rect.top());
        return visibleIndex + 1;
    }

    private void toggleTerminalCollapsed() {
        playClick();
        boolean nextCollapsed = !menu.isTerminalCollapsed();
        menu.setTerminalCollapsed(nextCollapsed);
        PacketDistributor.sendToServer(new TerminalCollapsePacket(menu.containerId, nextCollapsed));
        reopenForCollapseState(nextCollapsed);
    }

    private void reopenForCollapseState(boolean nextCollapsed) {
        var entries = new ArrayList<>(this.repo.getAllEntries());
        var next = new WirelessComprehensiveWorkTerminalScreen(menu, playerInventory, title, nextCollapsed);
        next.copyClientStateFrom(this, entries);
        switchToScreen(next);
    }

    private void copyClientStateFrom(WirelessComprehensiveWorkTerminalScreen previous,
                                     List<GridInventoryEntry> repoEntries) {
        this.lastDriveList = previous.lastDriveList;
        this.lastDriveDetail = previous.lastDriveDetail;
        this.viewCells.copyFrom(previous.viewCells);
        this.providers.copyFrom(previous.providers);
        this.toolkit.copyFrom(previous.toolkit);
        this.onboardingOriginalCollapsed = previous.onboardingOriginalCollapsed;
        this.onboardingSavedSearch = previous.onboardingSavedSearch;
        this.onboardingSavedMapping = previous.onboardingSavedMapping;
        this.onboardingMappingDemoActive = previous.onboardingMappingDemoActive;
        this.onboardingOverlay.restoreSnapshot(previous.onboardingOverlay.captureSnapshot());
        if (!repoEntries.isEmpty()) {
            this.repo.setEnabled(menu.getLinkStatus().connected());
            this.repo.handleUpdate(true, repoEntries);
            craftableIndicatorsChanged = true;
        }
    }

    private int placeExtendedButton(ExtendedUIButton button, IExtendedUIHost.ExtendedUIType type, int visibleIndex,
                                    int fallbackX, int fallbackY, int spacing) {
        boolean available = isExtendedUIAvailable(type);
        button.visible = available;
        button.active = available;
        if (!available) {
            // 未安装的扩展：保持不可见，且勿依赖默认 (0,0)；否则 updateExtendedUIVisibility 曾一度把 visible 设回 true 会画到界面左上角
            button.setX(-10000);
            button.setY(-10000);
            return visibleIndex;
        }

        var fallback = new ExtendedPanelLayout.Rect(fallbackX - leftPos,
                fallbackY - topPos + visibleIndex * spacing, button.getWidth(), button.getHeight());
        var rect = mainLayout.widget("extended_functions_" + visibleIndex, fallback, imageWidth, imageHeight);
        if (rect.left() < -1000 || rect.top() < -1000) {
            rect = fallback;
        }
        // JSON 可软编码 left/间距意图；顶边不得低于 fallback（随滚动升级槽高度与终端行数变化），
        // 否则行数多时会与右侧升级卡槽重叠。
        int minTopGui = fallback.top();
        rect = new ExtendedPanelLayout.Rect(rect.left(), Math.max(rect.top(), minTopGui), rect.width(),
                rect.height());
        button.setX(leftPos + rect.left());
        button.setY(topPos + rect.top());
        return visibleIndex + 1;
    }

    private boolean isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType type) {
        if ((extendedUiAvailabilityMask & extendedUiMask(type)) == 0) {
            return false;
        }
        return switch (type) {
            case ADVANCED_CODING -> true;
            case COSMETIC_ARMOR -> WcwtOptionalFeatureGates.isCosmeticArmorAvailable();
            case CURIOS -> WcwtOptionalFeatureGates.isCuriosAvailable();
            case TOOL_SLOTS_BOX -> menu.getToolbox().isPresent();
            case TOOLKIT -> true;
            case RESONATING_LIGHTNING_PATTERN_CODING -> WcwtOptionalFeatureGates
                    .isResonatingLightningPatternCodingAvailable();
            case DRIVE -> true;
            case NONE -> false;
        };
    }

    private int refreshExtendedUiAvailabilityMask() {
        if (extendedUiAvailabilityMaskResolved && !firstFrameOfTick) {
            return extendedUiAvailabilityMask;
        }
        extendedUiAvailabilityMaskResolved = true;
        var host = menu.getMenuHost();
        if (host == null) {
            return updateExtendedUiAvailabilityMask(0);
        }
        int mask = 0;
        for (var type : IExtendedUIHost.ExtendedUIType.values()) {
            if (type != IExtendedUIHost.ExtendedUIType.NONE && isExtendedUiCardInstalledUncached(type)) {
                mask |= extendedUiMask(type);
            }
        }
        return updateExtendedUiAvailabilityMask(mask);
    }

    private int updateExtendedUiAvailabilityMask(int mask) {
        if (extendedUiAvailabilityMask != mask) {
            extendedUiAvailabilityMask = mask;
            markExtendedUiLayoutDirty();
        }
        return extendedUiAvailabilityMask;
    }

    private void markExtendedUiLayoutDirty() {
        extendedUiVisibilityDirty = true;
        panelSlotActivityDirty = true;
    }

    private static int extendedUiMask(IExtendedUIHost.ExtendedUIType type) {
        return switch (type) {
            case ADVANCED_CODING -> 1;
            case COSMETIC_ARMOR -> 1 << 1;
            case CURIOS -> 1 << 2;
            case TOOL_SLOTS_BOX -> 1 << 3;
            case TOOLKIT -> 1 << 4;
            case RESONATING_LIGHTNING_PATTERN_CODING -> 1 << 5;
            case DRIVE -> 1 << 6;
            case NONE -> 0;
        };
    }
    
    private void initializePanels() {
        renderables.remove(advancedCodingPanel);
        renderables.remove(curiosPanel);
        renderables.remove(cosmeticArmorPanel);
        renderables.remove(toolboxPanel);
        renderables.remove(toolkitPanel);
        renderables.remove(resonatingLightningPatternCodingPanel);
        renderables.remove(drivePanel);

        int guiRight = leftPos + imageWidth;
        int guiBottom = topPos + imageHeight;

        // ────────── 各扩展UI面板的整体微调偏移 ──────────
        // 改这几个常量即可调整面板贴位。负值=向左/向上，正值=向右/向下。
        final int ADV_OFFSET_X = -1, ADV_OFFSET_Y = -1;     // 高级编码
        final int CUR_OFFSET_X = -1, CUR_OFFSET_Y = -1;     // 饰品
        final int COS_OFFSET_X = -1, COS_OFFSET_Y = -27;    // 装饰盔甲
        final int TOOL_OFFSET_X = -2, TOOL_OFFSET_Y = -25;  // 卡槽箱
        final int TOOLKIT_OFFSET_X = -1, TOOLKIT_OFFSET_Y = -1; // 工具包
        final int RLPC_OFFSET_X = -1, RLPC_OFFSET_Y = -1;   // 谐振过载编码器

        advancedCodingPanel = new AdvancedCodingPanel(0, 0);
        advancedCodingPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        advancedCodingPanel.setMenuSupplier(() -> menu);
        advancedCodingPanel.init();
        advancedCodingPanel.setPosition(
                guiRight + ADV_OFFSET_X,
                guiBottom - advancedCodingPanel.getBounds().getHeight() + ADV_OFFSET_Y);
        renderables.add(advancedCodingPanel);

        curiosPanel = new CuriosPanel(0, 0);
        curiosPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        curiosPanel.init();
        curiosPanel.setPosition(
                guiRight + CUR_OFFSET_X,
                guiBottom - curiosPanel.getBounds().getHeight() + CUR_OFFSET_Y);
        renderables.add(curiosPanel);

        cosmeticArmorPanel = new CosmeticArmorPanel(0, 0);
        cosmeticArmorPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        cosmeticArmorPanel.init();
        cosmeticArmorPanel.setPosition(
                guiRight + COS_OFFSET_X,
                guiBottom - cosmeticArmorPanel.getBounds().getHeight() + COS_OFFSET_Y);
        renderables.add(cosmeticArmorPanel);

        toolboxPanel = new ToolboxPanel(0, 0);
        toolboxPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        toolboxPanel.init();
        toolboxPanel.setPosition(
                guiRight + TOOL_OFFSET_X,
                guiBottom - toolboxPanel.getBounds().getHeight() + TOOL_OFFSET_Y);
        renderables.add(toolboxPanel);

        toolkitPanel = new ToolkitPanel(0, 0);
        toolkitPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        toolkitPanel.init();
        toolkitPanel.setPosition(
                guiRight + TOOLKIT_OFFSET_X,
                guiBottom - toolkitPanel.getBounds().getHeight() + TOOLKIT_OFFSET_Y);
        renderables.add(toolkitPanel);

        resonatingLightningPatternCodingPanel = new ResonatingLightningPatternCodingPanel(0, 0);
        resonatingLightningPatternCodingPanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        resonatingLightningPatternCodingPanel.setMenuSupplier(() -> menu);
        resonatingLightningPatternCodingPanel.init();
        resonatingLightningPatternCodingPanel.setPosition(
                guiRight + RLPC_OFFSET_X,
                guiBottom - resonatingLightningPatternCodingPanel.getBounds().getHeight() + RLPC_OFFSET_Y);
        renderables.add(resonatingLightningPatternCodingPanel);

        drivePanel = new com.lhy.wcwt.client.gui.panels.DrivePanel(0, 0, () -> menu.getCarried(), this::getStyle,
                this::openDrivePriority);
        drivePanel.setOnCloseAction(this::closeExtendedUIFromPanel);
        drivePanel.init();
        drivePanel.setPosition(guiRight - 1, guiBottom - drivePanel.getBounds().getHeight() - 1);
        drivePanel.setDrives(lastDriveList);
        if (lastDriveDetail != null) {
            drivePanel.setDetail(lastDriveDetail);
        }
        renderables.add(drivePanel);
    }

    public AdvancedCodingPanel getAdvancedCodingPanel() {
        return advancedCodingPanel;
    }

    public com.lhy.wcwt.client.gui.panels.DrivePanel getDrivePanel() {
        return drivePanel;
    }

    private void closeExtendedUIFromPanel() {
        var host = menu.getMenuHost();
        if (host == null) {
            return;
        }

        host.closeExtendedUI();
        rememberManagementToolkitOpenState(false);
        PacketDistributor.sendToServer(new ExtendedUIPacket(menu.containerId, IExtendedUIHost.ExtendedUIType.NONE));
        updateExtendedUIVisibility();
    }

    @Override
    public List<Rect2i> getExclusionZones() {
        var zones = new ArrayList<Rect2i>();
        addRelativeOverflowZone(zones, upgradesPanel != null ? upgradesPanel.getBounds() : null);
        addRelativeOverflowZone(zones, cellUpgradesPanel != null && cellUpgradesPanel.isVisible()
                ? cellUpgradesPanel.getBounds() : null);
        addRelativeOverflowZone(zones, viewCells.bounds());
        addScreenOverflowZone(zones, collapseToggleButton);
        addScreenOverflowZone(zones, advancedCodingButton);
        addScreenOverflowZone(zones, cosmeticArmorButton);
        addScreenOverflowZone(zones, curiosButton);
        addScreenOverflowZone(zones, toolboxButton);
        addScreenOverflowZone(zones, toolkitButton);
        addScreenOverflowZone(zones, resonatingLightningPatternCodingButton);
        addScreenOverflowZone(zones, driveButton);
        addScreenOverflowZone(zones, advancedCodingPanel);
        addScreenOverflowZone(zones, cosmeticArmorPanel);
        addScreenOverflowZone(zones, curiosPanel);
        addScreenOverflowZone(zones, toolboxPanel);
        addScreenOverflowZone(zones, toolkitPanel);
        addScreenOverflowZone(zones, resonatingLightningPatternCodingPanel);
        addScreenOverflowZone(zones, drivePanel);
        var hint = WcwtPracticeClient.overlayBounds(this);
        if (hint != null) {
            zones.add(hint);
        }
        return zones;
    }

    public Rect2i getJeiGuiBounds() {
        int guiLeft = leftPos;
        for (var zone : super.getExclusionZones()) {
            int top = Math.max(0, zone.getY());
            int bottom = Math.min(height, zone.getY() + zone.getHeight());
            int left = Math.max(0, zone.getX());
            int right = Math.min(leftPos, zone.getX() + zone.getWidth());
            if (bottom <= top || right <= left || right - left > 40) {
                continue;
            }
            guiLeft = Math.min(guiLeft, left);
        }
        return new Rect2i(guiLeft, topPos, leftPos + imageWidth - guiLeft, imageHeight);
    }

    private void addRelativeOverflowZone(List<Rect2i> zones, @Nullable Rect2i relativeBounds) {
        if (relativeBounds == null || relativeBounds.getWidth() <= 0 || relativeBounds.getHeight() <= 0) {
            return;
        }
        addOverflowZone(zones, leftPos + relativeBounds.getX(), topPos + relativeBounds.getY(),
                relativeBounds.getWidth(), relativeBounds.getHeight(), true);
    }

    private void addScreenOverflowZone(List<Rect2i> zones, @Nullable AbstractWidget button) {
        if (button != null && button.visible) {
            addOverflowZone(zones, button.getX() - 4, button.getY() - 4, 28, 27, true);
        }
    }

    private void addScreenOverflowZone(List<Rect2i> zones, @Nullable ExtendedUIPanel panel) {
        if (panel != null && panel.isVisible()) {
            var bounds = panel.getBounds();
            addOverflowZone(zones, bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), false);
        }
    }

    private void addOverflowZone(List<Rect2i> zones, int x, int y, int w, int h, boolean reserveJeiColumns) {
        int guiRight = leftPos + imageWidth;
        int left = Math.max(guiRight, x);
        int rightLimit = reserveJeiColumns ? Math.min(width, jeiReservedRight()) : width;
        int right = Math.min(rightLimit, x + w);
        int top = Math.max(reserveJeiColumns ? JEI_TOP_NAVIGATION : 0, y);
        int bottom = Math.min(reserveJeiColumns ? height - JEI_BOTTOM_SEARCH : height, y + h);
        if (right > left && bottom > top) {
            zones.add(new Rect2i(left, top, right - left, bottom - top));
        }
    }

    private int jeiReservedRight() {
        return width - JEI_RESERVED_COLUMNS_PX;
    }

    private void toggleExtendedUI(IExtendedUIHost.ExtendedUIType type) {
        playClick();

        var host = menu.getMenuHost();
        if (host == null) return;
        
        // 如果点击的是当前已打开的UI，则关闭它
        IExtendedUIHost.ExtendedUIType newType;
        if (host.getCurrentExtendedUI() == type) {
            newType = IExtendedUIHost.ExtendedUIType.NONE;
            host.closeExtendedUI();
        } else {
            newType = type;
            host.setCurrentExtendedUI(type);
        }
        rememberManagementToolkitOpenState(newType == IExtendedUIHost.ExtendedUIType.TOOLKIT);
        
        // 发送网络数据包同步状态
        PacketDistributor.sendToServer(new ExtendedUIPacket(menu.containerId, newType));
        markExtendedUiLayoutDirty();
        updateExtendedUIVisibility();
        maybeTriggerExtendedUiGuide(newType);
    }
    
    private void updateExtendedUIVisibility() {
        var host = menu.getMenuHost();
        if (host == null) return;

        int availableMask = refreshExtendedUiAvailabilityMask();
        layoutExtendedUIButtons();
        host.setCurrentExtendedUI(menu.getSyncedExtendedUIType());
        
        var currentUI = host.getCurrentExtendedUI();
        if (currentUI != IExtendedUIHost.ExtendedUIType.NONE && !isExtendedUIAvailable(currentUI)) {
            currentUI = IExtendedUIHost.ExtendedUIType.NONE;
            host.closeExtendedUI();
            PacketDistributor.sendToServer(new ExtendedUIPacket(menu.containerId, currentUI));
        }
        boolean toolkitInManagementArea = toolkit.isInProviderArea();

        boolean visibilityStateChanged = extendedUiVisibilityDirty
                || lastExtendedUiVisibilityType != currentUI
                || lastExtendedUiToolkitInManagementArea != toolkitInManagementArea
                || lastExtendedUiButtonMask != availableMask;
        if (!visibilityStateChanged) {
            return;
        }
        boolean hideExtendedButtons = currentUI == IExtendedUIHost.ExtendedUIType.ADVANCED_CODING
                || currentUI == IExtendedUIHost.ExtendedUIType.CURIOS
                || (currentUI == IExtendedUIHost.ExtendedUIType.TOOLKIT && !toolkitInManagementArea)
                || currentUI == IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING
                || currentUI == IExtendedUIHost.ExtendedUIType.DRIVE;

        // 高级编码 / 饰品 / 工具包界面打开时，隐藏右侧这组扩展按钮；关闭后再显示。（卡槽箱不隐藏按钮）
        // 仅对已启用的扩展刷新显隐；不可用项须保持隐藏（不可被 !hideExtendedButtons 误判为显示）
        if (collapseToggleButton != null) {
            collapseToggleButton.visible = !hideExtendedButtons;
            collapseToggleButton.active = collapseToggleButton.visible;
        }
        if (advancedCodingButton != null) {
            advancedCodingButton.visible = !hideExtendedButtons
                    && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.ADVANCED_CODING);
            advancedCodingButton.active = advancedCodingButton.visible;
        }
        if (cosmeticArmorButton != null) {
            cosmeticArmorButton.visible = !hideExtendedButtons
                    && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR);
            cosmeticArmorButton.active = cosmeticArmorButton.visible;
        }
        if (curiosButton != null) {
            curiosButton.visible = !hideExtendedButtons && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.CURIOS);
            curiosButton.active = curiosButton.visible;
        }
        if (toolboxButton != null) {
            toolboxButton.visible = !hideExtendedButtons && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX);
            toolboxButton.active = toolboxButton.visible;
        }
        if (toolkitButton != null) {
            toolkitButton.visible = !hideExtendedButtons && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.TOOLKIT);
            toolkitButton.active = toolkitButton.visible;
        }
        if (resonatingLightningPatternCodingButton != null) {
            resonatingLightningPatternCodingButton.visible = !hideExtendedButtons
                    && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING);
            resonatingLightningPatternCodingButton.active = resonatingLightningPatternCodingButton.visible;
        }
        if (driveButton != null) {
            driveButton.visible = !hideExtendedButtons && isExtendedUIAvailable(IExtendedUIHost.ExtendedUIType.DRIVE);
            driveButton.active = driveButton.visible;
        }

        // 隐藏所有面板
        if (advancedCodingPanel != null) advancedCodingPanel.setVisible(false);
        if (cosmeticArmorPanel != null) cosmeticArmorPanel.setVisible(false);
        if (curiosPanel != null) curiosPanel.setVisible(false);
        if (toolboxPanel != null) toolboxPanel.setVisible(false);
        if (toolkitPanel != null) toolkitPanel.setVisible(false);
        if (resonatingLightningPatternCodingPanel != null) resonatingLightningPatternCodingPanel.setVisible(false);
        if (drivePanel != null) drivePanel.setVisible(false);
        
        // 显示当前选中的面板
        switch (currentUI) {
            case ADVANCED_CODING:
                if (advancedCodingPanel != null) advancedCodingPanel.setVisible(true);
                break;
            case COSMETIC_ARMOR:
                if (cosmeticArmorPanel != null) cosmeticArmorPanel.setVisible(true);
                break;
            case CURIOS:
                if (curiosPanel != null) curiosPanel.setVisible(true);
                break;
            case TOOL_SLOTS_BOX:
                if (toolboxPanel != null) toolboxPanel.setVisible(true);
                break;
            case TOOLKIT:
                if (toolkitPanel != null) toolkitPanel.setVisible(!toolkitInManagementArea);
                break;
            case RESONATING_LIGHTNING_PATTERN_CODING:
                if (resonatingLightningPatternCodingPanel != null) {
                    resonatingLightningPatternCodingPanel.setVisible(true);
                }
                break;
            case DRIVE:
                if (drivePanel != null) drivePanel.setVisible(true);
                break;
            case NONE:
                // 所有面板都已隐藏
                break;
        }
        lastExtendedUiVisibilityType = currentUI;
        lastExtendedUiToolkitInManagementArea = toolkitInManagementArea;
        extendedUiVisibilityDirty = false;
        panelSlotActivityDirty = true;
    }

    public boolean handleExtendedUiHotkey(int keyCode, int scanCode) {
        if (matchesHotkey(WcwtKeybindings.OPEN_ADVANCED_CODING, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.ADVANCED_CODING);
        }
        if (matchesHotkey(WcwtKeybindings.OPEN_COSMETIC_ARMOR, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR);
        }
        if (matchesHotkey(WcwtKeybindings.OPEN_CURIOS, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.CURIOS);
        }
        if (matchesHotkey(WcwtKeybindings.OPEN_TOOL_SLOTS_BOX, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX);
        }
        if (matchesHotkey(WcwtKeybindings.OPEN_TOOLKIT, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.TOOLKIT);
        }
        if (matchesHotkey(WcwtKeybindings.OPEN_RESONATING_LIGHTNING_PATTERN_CODING, keyCode, scanCode)) {
            return triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING);
        }
        return false;
    }

    public boolean isTypingInPatternManagementField() {
        return isMeTerminalSearchFieldFocused()
                || providers.toolbar().isTyping()
                || workspace.isTyping()
                || (drivePanel != null && drivePanel.isSearchFocused());
    }

    private boolean isMeTerminalSearchFieldFocused() {
        return WcwtReflect.findDeclaredField(MEStorageScreen.class, "searchField")
                .flatMap(field -> WcwtReflect.readField(this, field))
                .filter(AETextField.class::isInstance)
                .map(AETextField.class::cast)
                .map(AETextField::isFocused)
                .orElse(false);
    }

    private boolean triggerExtendedUiHotkey(IExtendedUIHost.ExtendedUIType type) {
        // A deliberate refresh: bypass the per-tick gate.
        extendedUiAvailabilityMaskResolved = false;
        refreshExtendedUiAvailabilityMask();
        if (!isExtendedUIAvailable(type)) {
            return false;
        }
        toggleExtendedUI(type);
        return true;
    }

    private static boolean matchesHotkey(net.minecraft.client.KeyMapping mapping, int keyCode, int scanCode) {
        return mapping.matches(keyCode, scanCode);
    }
    
    /** Puts the name of whatever the player points at into the search fields. */
    public boolean fillProviderSearchFromJeiIngredient() {
        String name = HoveredName.find(hoveredSlot);
        if (name == null) {
            return false;
        }
        applyJeiNameToMeTerminalSearch(name);
        if (WcwtClientConfig.fillSearchHotkeySyncPatternManagement()) {
            providers.toolbar().setSearchText(name);
        }
        return true;
    }

    private void applyJeiNameToMeTerminalSearch(String name) {
        WcwtReflect.findDeclaredField(MEStorageScreen.class, "searchField")
                .flatMap(field -> WcwtReflect.readField(this, field))
                .filter(AETextField.class::isInstance)
                .map(AETextField.class::cast)
                .ifPresent(searchField -> searchField.setValue(name));
        WcwtReflect.findDeclaredMethod(MEStorageScreen.class, "setSearchText", String.class)
                .ifPresent(method -> WcwtReflect.run(this, method, name));
    }

    /**
     * 仅高级编码面板专属的真实槽位（不含 CONFIG/替换 ghost —— 这些区域现在是面板内部自绘）。
     * 当面板打开时，这些槽位由 AdvancedCodingPanel.renderContent() 自行渲染，
     * 因此 renderSlot() 跳过它们，避免双重图标 / 错位。
     */
    private static final appeng.menu.SlotSemantic[] PANEL_SLOT_SEMANTICS = {
            com.lhy.wcwt.menu.WcwtSlotSemantics.COPY_PATTERN,
            com.lhy.wcwt.menu.WcwtSlotSemantics.WCWT_STORAGE_CELL
    };
    private static final appeng.menu.SlotSemantic[] RLPC_PANEL_SLOT_SEMANTICS = {
            com.lhy.wcwt.menu.WcwtSlotSemantics.WCWT_RESONATING_STORAGE
    };
    private static final appeng.menu.SlotSemantic[] COSMETIC_ARMOR_SLOT_SEMANTICS = {
            com.lhy.wcwt.menu.WcwtSlotSemantics.DECORATIVE_HELMET,
            com.lhy.wcwt.menu.WcwtSlotSemantics.DECORATIVE_ARMOR,
            com.lhy.wcwt.menu.WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS,
            com.lhy.wcwt.menu.WcwtSlotSemantics.DECORATIVE_BOOTS
    };
    @Override
    protected void updateBeforeRender() {
        if (menu.isTerminalCollapsed() != collapsedLayout) {
            reopenForCollapseState(menu.isTerminalCollapsed());
            return;
        }
        super.updateBeforeRender();
        var clientLevel = Minecraft.getInstance().level;
        long gameTime = clientLevel != null ? clientLevel.getGameTime() : lastUpdateGameTime + 1;
        firstFrameOfTick = gameTime != lastUpdateGameTime;
        lastUpdateGameTime = gameTime;
        WcwtFavorites.ensureLoaded();
        refreshRepoViewAfterTransientReconnect();
        restoreManagementToolkitOpenStateIfNeeded();
        if (magnetCardMenuButton != null && firstFrameOfTick) {
            // Reads the upgrade inventory off the item, so once per tick rather than once per frame.
            var host = menu.getMenuHost();
            boolean hasMagnet = host != null && WcwtWirelessFeatures.hasMagnetCardInstalled(host.getItemStack());
            magnetCardMenuButton.visible = hasMagnet;
            magnetCardMenuButton.active = hasMagnet;
        }
        updateKeyTypeFilterButtons();
        updateExtendedUIVisibility();
        updatePanelSlotActivity();
        toolkit.update();
        workspace.update();
        encoding.update();
        patternCache.update();
        providers.update();
    }

    private void refreshRepoViewAfterTransientReconnect() {
        boolean connected = menu.getLinkStatus().connected();
        if (!observedLinkConnectionOnce) {
            observedLinkConnectionOnce = true;
            lastObservedLinkConnected = connected;
            return;
        }
        if (!lastObservedLinkConnected && connected) {
            repo.updateView();
        }
        lastObservedLinkConnected = connected;
    }

    private enum KeyTypePreset {
        ITEMS,
        FLUIDS,
        OTHERS
    }

    private void selectKeyTypePreset(KeyTypePreset preset) {
        var synced = menu.getClientKeyTypeSelection();
        if (synced.keyTypes().isEmpty()) {
            return;
        }

        Set<AEKeyType> desired = switch (preset) {
            case ITEMS -> Set.of(AEKeyType.items());
            case FLUIDS -> Set.of(AEKeyType.fluids());
            case OTHERS -> {
                var others = new HashSet<AEKeyType>(synced.keyTypes().keySet());
                others.remove(AEKeyType.items());
                others.remove(AEKeyType.fluids());
                yield others;
            }
        };
        desired = desired.stream()
                .filter(synced.keyTypes()::containsKey)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        if (desired.isEmpty()) {
            desired = new HashSet<>(synced.keyTypes().keySet());
        }

        if (new HashSet<>(synced.enabledSet()).equals(desired)) {
            desired = new HashSet<>(synced.keyTypes().keySet());
        }

        for (var keyType : desired) {
            menu.selectKeyType(keyType, true);
        }
        for (var keyType : new ArrayList<>(synced.keyTypes().keySet())) {
            if (!desired.contains(keyType)) {
                menu.selectKeyType(keyType, false);
            }
        }

        updateKeyTypeFilterButtons();
        repo.updateView();
    }

    private void updateKeyTypeFilterButtons() {
        if (itemDisplayButton == null || fluidDisplayButton == null || otherTypesDisplayButton == null
                || !firstFrameOfTick) {
            return;
        }

        var keyTypes = menu.getClientKeyTypeSelection().keyTypes();
        var enabled = new HashSet<>(menu.getClientKeyTypeSelection().enabledSet());
        boolean itemOnly = enabled.size() == 1 && enabled.contains(AEKeyType.items());
        boolean fluidOnly = enabled.size() == 1 && enabled.contains(AEKeyType.fluids());
        boolean otherOnly = !enabled.isEmpty()
                && !enabled.contains(AEKeyType.items())
                && !enabled.contains(AEKeyType.fluids())
                && keyTypes.keySet().stream()
                        .filter(type -> type != AEKeyType.items() && type != AEKeyType.fluids())
                        .allMatch(enabled::contains);
        itemDisplayButton.setChecked(itemOnly);
        fluidDisplayButton.setChecked(fluidOnly);
        otherTypesDisplayButton.setChecked(otherOnly);
    }

    public void updateDriveList(com.lhy.wcwt.network.DriveListPacket packet) {
        setDriveList(packet.applyTo(lastDriveList));
    }

    private void setDriveList(List<com.lhy.wcwt.network.DriveListPacket.Drive> drives) {
        lastDriveList = drives;
        if (drivePanel != null) {
            drivePanel.setDrives(drives);
        }
    }

    public void updateDriveCellDetail(com.lhy.wcwt.network.DriveCellDetailPacket packet) {
        lastDriveDetail = packet.isClosed() ? null : packet;
        if (drivePanel != null) {
            drivePanel.setDetail(packet);
        }
    }

    private void openDrivePriority(long pos, int priority) {
        switchToScreen(new com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen(this, pos, priority, value ->
                setDriveList(lastDriveList.stream()
                        .map(drive -> drive.pos() == pos ? drive.withPriority(value) : drive).toList())));
    }

    /** Shows the providers the menu has received since the last call. */
    public void takePatternProviders() {
        providers.takeProviders();
    }

    public void focusPatternProviderSlot(long providerId, int slot) {
        providers.focus(providerId, slot);
    }

    void setPanelSlotsHidden(SlotSemantic semantic, boolean hidden) {
        setSlotsHidden(semantic, hidden);
        for (var slot : menu.getSlots(semantic)) {
            if (hidden) {
                TerminalSection.hide(slot);
            } else {
                TerminalSection.setActive(slot, true);
            }
        }
    }

    private boolean isExtendedUiCardInstalledUncached(IExtendedUIHost.ExtendedUIType type) {
        var host = menu.getMenuHost();
        return host != null && type != IExtendedUIHost.ExtendedUIType.NONE && host.isExtendedUiInstalled(type);
    }

    private static void prewarmKeyTypeSelectionScreenHeight() {
        try {
            var keyTypeSelectionStyle = StyleManager.loadStyleDoc("/screens/key_type_selection.json");
            var generatedBackground = keyTypeSelectionStyle.getGeneratedBackground();
            if (generatedBackground != null) {
                generatedBackground.setHeight(20 + appeng.api.stacks.AEKeyTypes.getAll().size() * 20 + 6);
            }
        } catch (RuntimeException ignored) {
            // AE2 will fall back to its own lazy sizing if this style is unavailable during early resource reload.
        }
    }

    /**
     * 面板关闭时 setSlotsHidden(true) → 槽位移到 (-9999,-9999)，vanilla 不渲染也不交互；
     * 面板打开时 setSlotsHidden(false) → 恢复 JSON 坐标，由 AdvancedCodingPanel 负责手绘渲染。
     */
    private void updatePanelSlotActivity() {
        boolean panelOpen = advancedCodingPanel != null && advancedCodingPanel.isVisible();
        boolean rlpcOpen = resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible();
        boolean cosmeticOpen = cosmeticArmorPanel != null && cosmeticArmorPanel.isVisible();
        boolean curiosOpen = curiosPanel != null && curiosPanel.isVisible();
        boolean toolboxOpen = toolboxPanel != null && toolboxPanel.isVisible();
        int curiosScroll = curiosScrollbar != null ? curiosScrollbar.getCurrentScroll() : 0;
        boolean showCellUpgrades = panelOpen && hasVisibleCellUpgradeSlot();

        boolean stateChanged = panelSlotActivityDirty
                || lastAdvancedPanelOpen != panelOpen
                || lastResonatingPanelOpen != rlpcOpen
                || lastCosmeticPanelOpen != cosmeticOpen
                || lastCuriosPanelOpen != curiosOpen
                || lastToolboxPanelOpen != toolboxOpen
                || lastCellUpgradesPanelVisible != showCellUpgrades
                || (curiosOpen && lastCuriosSlotScroll != curiosScroll);
        if (!stateChanged) {
            return;
        }

        if (lastAdvancedPanelOpen != panelOpen || panelSlotActivityDirty) {
            for (var semantic : PANEL_SLOT_SEMANTICS) {
                setPanelSlotsHidden(semantic, !panelOpen);
            }
        }
        if (lastResonatingPanelOpen != rlpcOpen || panelSlotActivityDirty) {
            for (var semantic : RLPC_PANEL_SLOT_SEMANTICS) {
                setPanelSlotsHidden(semantic, !rlpcOpen);
            }
        }

        if (lastCosmeticPanelOpen != cosmeticOpen || panelSlotActivityDirty) {
            for (var semantic : COSMETIC_ARMOR_SLOT_SEMANTICS) {
                setPanelSlotsHidden(semantic, !cosmeticOpen);
            }
        }
        if (cosmeticOpen) {
            positionCosmeticArmorSlots();
        }

        if (lastCuriosPanelOpen != curiosOpen || panelSlotActivityDirty || (curiosOpen && lastCuriosSlotScroll != curiosScroll)) {
            setPanelSlotsHidden(WcwtSlotSemantics.AE_CURIOS, !curiosOpen);
            if (curiosScrollbar != null) {
                curiosScrollbar.setVisible(curiosOpen);
            }
            updateCurioSlots();
        }

        if (lastToolboxPanelOpen != toolboxOpen || panelSlotActivityDirty) {
            if (toolboxOpen) {
                positionToolboxSlots();
            } else {
                hideToolboxSlots();
            }
        }

        if (lastResonatingPanelOpen != rlpcOpen || panelSlotActivityDirty) {
            updateResonatingStorageSlots();
        }

        // 元件升级卡槽：面板关闭→隐藏；面板打开→根据当前面板位置实时定位。
        // 元件没放入时 OptionalRestrictedInputSlot.isSlotEnabled() 自动返回 false，
        // vanilla 不渲染、不接点击，所以不需要再额外 hide。
        if (cellUpgradesPanel != null) {
            cellUpgradesPanel.setVisible(showCellUpgrades);
            if (showCellUpgrades && upgradesPanel != null && advancedCodingPanel != null) {
                int panelHeight = cellUpgradesPanel.getBounds().getHeight();
                // 仍然使用右侧 WTLib 升级槽列的 X；Y 改成底部贴住高级编码面板顶部。
                cellUpgradesPanel.setPosition(new Point(
                        upgradesPanel.getBounds().getX(),
                        advancedCodingPanel.getY() - topPos - panelHeight + 3));
            }
        } else if (!panelOpen) {
            setPanelSlotsHidden(com.lhy.wcwt.menu.WcwtSlotSemantics.WCWT_CELL_UPGRADE, true);
        }
        lastAdvancedPanelOpen = panelOpen;
        lastResonatingPanelOpen = rlpcOpen;
        lastCosmeticPanelOpen = cosmeticOpen;
        lastCuriosPanelOpen = curiosOpen;
        lastToolboxPanelOpen = toolboxOpen;
        lastCellUpgradesPanelVisible = showCellUpgrades;
        lastCuriosSlotScroll = curiosScroll;
        panelSlotActivityDirty = false;
    }

    private void updateResonatingStorageSlots() {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE);
        boolean open = resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible();
        if (!open || resonatingLightningPatternCodingPanel == null) {
            for (var slot : slots) {
                TerminalSection.hide(slot);
            }
            return;
        }

        var bounds = resonatingLightningPatternCodingPanel.getBounds();
        int columns = resonatingLightningPatternCodingPanel.getResonatingColumns();
        int slotSpacingX = resonatingLightningPatternCodingPanel.getResonatingSlotSpacingX();
        int slotSpacingY = resonatingLightningPatternCodingPanel.getResonatingSlotSpacingY();
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            int x = bounds.getX() - leftPos
                    + resonatingLightningPatternCodingPanel.getResonatingSlotAnchorX()
                    + (i % columns) * slotSpacingX;
            int y = bounds.getY() - topPos
                    + resonatingLightningPatternCodingPanel.getResonatingSlotAnchorY()
                    + (i / columns) * slotSpacingY;
            TerminalSection.show(slot, x, y);
        }
    }

    private void hideToolboxSlots() {
        for (var slot : menu.getSlots(SlotSemantics.TOOLBOX)) {
            TerminalSection.hide(slot);
        }
    }

    private void positionToolboxSlots() {
        if (toolboxPanel == null) {
            return;
        }
        var bounds = toolboxPanel.getBounds();
        var slots = menu.getSlots(SlotSemantics.TOOLBOX);
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            int x = bounds.getX() - leftPos + toolboxPanel.getSlotRelativeX() + (i % 3) * 18;
            int y = bounds.getY() - topPos + toolboxPanel.getSlotRelativeY() + (i / 3) * 18;
            TerminalSection.show(slot, x, y);
        }
    }

    private void updateCurioSlots() {
        var slots = getCurioSlots();
        boolean curiosOpen = curiosPanel != null && curiosPanel.isVisible();
        if (!curiosOpen || curiosPanel == null) {
            for (var slot : slots) {
                TerminalSection.hide(slot);
            }
            return;
        }

        int columns = curiosPanel.getColumns();
        int visibleSlots = columns * CuriosPanel.VISIBLE_ROWS;
        int totalRows = (slots.size() + columns - 1) / columns;
        int maxScroll = Math.max(0, totalRows - CuriosPanel.VISIBLE_ROWS);
        if (curiosScrollbar != null) {
            curiosScrollbar.setHeight(curiosPanel.getScrollbarHeight());
            curiosScrollbar.setRange(0, maxScroll, 1);
            curiosScrollbar.setVisible(true);
            var bounds = curiosPanel.getBounds();
            curiosScrollbar.setPosition(new Point(
                    bounds.getX() - leftPos + curiosPanel.getScrollbarX(),
                    bounds.getY() - topPos + curiosPanel.getScrollbarY()));
        }

        int firstSlot = (curiosScrollbar != null ? curiosScrollbar.getCurrentScroll() : 0) * columns;
        var bounds = curiosPanel.getBounds();
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            boolean visible = i >= firstSlot && i < firstSlot + visibleSlots;
            if (visible) {
                int visibleIndex = i - firstSlot;
                int x = bounds.getX() - leftPos
                        + curiosPanel.getSlotAnchorX()
                        + (visibleIndex % columns) * CuriosPanel.SLOT_SIZE;
                int y = bounds.getY() - topPos
                        + curiosPanel.getSlotAnchorY()
                        + (visibleIndex / columns) * CuriosPanel.SLOT_SIZE;
                TerminalSection.show(slot, x, y);
            } else {
                TerminalSection.hide(slot);
            }
        }
    }

    private void positionCosmeticArmorSlots() {
        if (cosmeticArmorPanel == null) {
            return;
        }
        var bounds = cosmeticArmorPanel.getBounds();
        for (int i = 0; i < COSMETIC_ARMOR_SLOT_SEMANTICS.length; i++) {
            for (var slot : menu.getSlots(COSMETIC_ARMOR_SLOT_SEMANTICS[i])) {
                int x = bounds.getX() - leftPos + cosmeticArmorPanel.getSlotRelativeX(i);
                int y = bounds.getY() - topPos + cosmeticArmorPanel.getSlotRelativeY(i);
                TerminalSection.show(slot, x, y);
            }
        }
    }

    private net.minecraft.world.item.ItemStack getCurrentCellWorkbenchStack() {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL);
        return slots.isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY : slots.get(0).getItem();
    }

    private boolean hasVisibleCellUpgradeSlot() {
        for (int i = 0; i < WirelessComprehensiveWorkTerminalMenu.CELL_UPGRADE_SLOTS; i++) {
            if (menu.isSlotEnabled(i)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 覆写 renderSlot：当高级编码面板打开时，跳过面板专属槽位的 vanilla 渲染。
     * 这些槽位的物品和悬停高亮由 AdvancedCodingPanel.renderContent() 在面板背景层之后绘制，
     * 确保物品显示在面板纹理上方，且不会出现双重图标。
     */
    @Override
    public void renderSlot(GuiGraphics guiGraphics, net.minecraft.world.inventory.Slot slot) {
        if (slot instanceof RepoSlot repoSlot) {
            renderRepoSlot(guiGraphics, repoSlot);
            return;
        }
        finishRepoSlots(guiGraphics);
        var semantic = menu.getSlotSemantic(slot);
        if (advancedCodingPanel != null && advancedCodingPanel.isVisible() && isPanelSlotSemantic(semantic)) {
            return;
        }
        if (resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible()
                && semantic == WcwtSlotSemantics.WCWT_RESONATING_STORAGE) {
            renderResonatingStorageSlot(guiGraphics, slot);
            return;
        }
        if (semantic == SlotSemantics.TOOLBOX
                && (toolboxPanel == null || !toolboxPanel.isVisible())) {
            return;
        }
        if (slot instanceof ToolkitSlot && !toolkit.isOpen()) {
            return;
        }
        if (semantic == WcwtSlotSemantics.WCWT_PATTERN_PROVIDER) {
            return;
        }
        patternCache.renderSelection(guiGraphics, slot);
        if (!(slot instanceof ToolkitSlot toolkitSlot && toolkit.renderMemory(guiGraphics, toolkitSlot))) {
            super.renderSlot(guiGraphics, slot);
        }
        renderCraftablePatternIndicator(guiGraphics, slot);
        renderCurioToggle(guiGraphics, slot);
    }

    private void renderRepoSlot(GuiGraphics guiGraphics, RepoSlot slot) {
        if (WcwtSlotBatch.isSupported()) {
            repoSlotsPending = true;
            var batch = WcwtSlotBatch.get();
            batch.collect(guiGraphics, () -> super.renderSlot(batch, slot));
        } else {
            super.renderSlot(guiGraphics, slot);
        }
        if (isFavorited(slot)) {
            repoSlotsPending = true;
            favoritedRepoSlots.add(slot);
        }
    }

    /** Draws the network slots collected since the last call. Must run before anything is painted over them. */
    private void finishRepoSlots(GuiGraphics guiGraphics) {
        if (!repoSlotsPending) {
            return;
        }
        repoSlotsPending = false;
        WcwtSlotBatch.get().draw();
        for (var slot : favoritedRepoSlots) {
            renderFavoritedIndicator(guiGraphics, slot);
        }
        favoritedRepoSlots.clear();
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = super.getTooltipFromContainerItem(stack);
        if (hoveredSlot != null && shouldShowCraftableIndicatorForSlot(hoveredSlot)) {
            lines = new ArrayList<>(lines);
            lines.add(ButtonToolTips.Craftable.text().withStyle(ChatFormatting.DARK_GRAY));
        }
        if (hoveredSlot != null && isFavorited(hoveredSlot)) {
            lines = new ArrayList<>(lines);
            lines.add(Component.translatable("gui.wcwt.favorite.marked").withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }

    private static boolean isFavorited(Slot slot) {
        if (!(slot instanceof RepoSlot repoSlot)) {
            return false;
        }
        var entry = repoSlot.getEntry();
        return entry != null && entry.getWhat() != null && WcwtFavorites.isFavorited(entry.getWhat());
    }

    private void renderFavoritedIndicator(GuiGraphics guiGraphics, Slot slot) {
        var poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(0, 0, 300);
        guiGraphics.blit(WCWT_STATES_TEXTURE, slot.x, slot.y, 48, 32, 16, 16, 256, 256);
        poseStack.popPose();
    }

    private void renderCraftablePatternIndicator(GuiGraphics guiGraphics, Slot slot) {
        if (!shouldShowCraftableIndicatorForSlot(slot)) {
            return;
        }
        var poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(0, 0, 100);
        StackSizeRenderer.renderSizeLabel(guiGraphics, this.font, slot.x - 11, slot.y - 11, "+", false);
        poseStack.popPose();
    }

    private boolean shouldShowCraftableIndicatorForSlot(Slot slot) {
        if (!slot.isActive() || craftableIndicatorKeys().isEmpty()) {
            return false;
        }

        var semantic = menu.getSlotSemantic(slot);
        if (semantic != WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID
                && semantic != WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS
                && semantic != WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION
                && semantic != WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE
                && semantic != WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE
                && semantic != WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT) {
            return false;
        }

        var slotContent = GenericStack.fromItemStack(slot.getItem());
        return slotContent != null && craftableIndicatorKeys().contains(slotContent.what());
    }

    private void renderResonatingStorageSlot(GuiGraphics guiGraphics, Slot slot) {
        if (!slot.getItem().isEmpty()) {
            guiGraphics.renderItem(slot.getItem(), slot.x + 1, slot.y + 1);
            guiGraphics.renderItemDecorations(font, slot.getItem(), slot.x + 1, slot.y + 1);
        }
    }

    private void renderCurioToggle(GuiGraphics guiGraphics, Slot slot) {
        if (!(slot instanceof CurioSlot curioSlot)
                || curiosPanel == null
                || !curiosPanel.isVisible()
                || !curioSlot.canToggleRendering()
                || slot.x == HIDDEN_SLOT_POS.getX()
                || slot.y == HIDDEN_SLOT_POS.getY()) {
            return;
        }

        int texX = curioSlot.getRenderStatus() ? 75 : 83;
        var poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(0, 0, 300);
        guiGraphics.blit(CURIOS_INVENTORY_TEXTURE, slot.x + 12, slot.y - 1, texX, 0, 8, 8, 256, 256);
        poseStack.popPose();
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics guiGraphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        if (menu.getSlotSemantic(slot) == WcwtSlotSemantics.WCWT_PATTERN_PROVIDER) {
            return;
        }
        finishRepoSlots(guiGraphics);
        super.renderSlotHighlight(guiGraphics, slot, mouseX, mouseY, partialTick);
        if (isFavorited(slot)) {
            renderFavoritedIndicator(guiGraphics, slot);
        }
        renderCurioToggle(guiGraphics, slot);
    }

    private boolean isCosmeticArmorVisible(int cosmeticIndex) {
        if (!ModList.get().isLoaded("cosmeticarmorreworked")) {
            return false;
        }
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        int slot = switch (cosmeticIndex) {
            case 0 -> 3;
            case 1 -> 2;
            case 2 -> 1;
            case 3 -> 0;
            default -> -1;
        };
        return slot >= 0 && com.lhy.wcwt.compat.CosmeticArmorReworkedBridge.isSkinArmor(player, slot);
    }

    private void renderCosmeticArmorToggleOverlay(GuiGraphics guiGraphics) {
        if (cosmeticArmorPanel == null || !cosmeticArmorPanel.isVisible()) {
            return;
        }
        var bounds = cosmeticArmorPanel.getBounds();
        var poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(0, 0, 400);
        if (firstFrameOfTick) {
            // Each check is a reflective call into Cosmetic Armor Reworked; once per tick is plenty.
            for (int cosmeticIndex = 0; cosmeticIndex < 4; cosmeticIndex++) {
                cosmeticArmorVisible[cosmeticIndex] = isCosmeticArmorVisible(cosmeticIndex);
            }
        }
        for (int cosmeticIndex = 0; cosmeticIndex < 4; cosmeticIndex++) {
            int iconX = bounds.getX() + 3 + cosmeticIndex * 18;
            int iconY = bounds.getY() + 15;
            int texX = cosmeticArmorVisible[cosmeticIndex] ? 208 : 192;
            guiGraphics.blit(WCWT_STATES_TEXTURE, iconX, iconY, texX, 0, 5, 5, 256, 256);
        }
        poseStack.popPose();
    }

    private static boolean isPanelSlotSemantic(appeng.menu.SlotSemantic slotSemantic) {
        for (var semantic : PANEL_SLOT_SEMANTICS) {
            if (semantic == slotSemantic) {
                return true;
            }
        }
        return false;
    }

    private List<Slot> getCurioSlots() {
        return menu.getSlots(WcwtSlotSemantics.AE_CURIOS);
    }

    private boolean isMouseOverCuriosPanel(double mouseX, double mouseY) {
        if (curiosPanel == null || !curiosPanel.isVisible()) {
            return false;
        }
        var bounds = curiosPanel.getBounds();
        return mouseX >= bounds.getX()
                && mouseX < bounds.getX() + bounds.getWidth()
                && mouseY >= bounds.getY()
                && mouseY < bounds.getY() + bounds.getHeight();
    }

    @Override
    public void drawBG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        super.drawBG(guiGraphics, offsetX, offsetY, mouseX, mouseY, partialTicks);
        renderPinnedRowBackgroundOverlay(guiGraphics, offsetX, offsetY);
        workspace.renderBackground(guiGraphics, mouseX, mouseY);
        encoding.renderBackground(guiGraphics, mouseX, mouseY);
        toolkit.renderBackground(guiGraphics);
    }

    @Override
    public void drawFG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        finishRepoSlots(guiGraphics);
        super.drawFG(guiGraphics, offsetX, offsetY, mouseX, mouseY);
        workspace.renderLabels(guiGraphics);
        providers.render(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void slotClicked(Slot slot, int slotIdx, int mouseButton, ClickType clickType) {
        if (slot != null && (workspace.clicked(slot, mouseButton) || patternCache.isLocked(slot))) {
            return;
        }
        super.slotClicked(slot, slotIdx, mouseButton, clickType);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (onboardingOverlay.isActive()) {
            return onboardingOverlay.mouseClicked(mouseX, mouseY, button);
        }
        if (this.minecraft.options.keyPickItem.matchesMouse(button)) {
            var slot = getSlotAt(mouseX, mouseY);
            if (menu.canModifyAmountForSlot(slot)) {
                var currentStack = GenericStack.fromItemStack(slot.getItem());
                if (currentStack != null) {
                    var screen = new PatternAmountSubScreen(
                            this,
                            currentStack,
                            newStack -> {
                                ServerboundPacket message = new InventoryActionPacket(
                                        InventoryAction.SET_FILTER,
                                        slot.index,
                                        GenericStack.wrapInItemStack(newStack));
                                PacketDistributor.sendToServer(message);
                            });
                    switchToScreen(screen);
                    return true;
                }
            }
        }

        if (workspace.clicked(getSlotAt(mouseX, mouseY), button)) {
            return true;
        }
        if (button == 1 && providers.toolbar().rightClicked(mouseX, mouseY)) {
            return true;
        }
        // Select the visible provider slot before the standard container click updates its state.
        if (button == 0 || button == 1) {
            providers.beforeClick(mouseX, mouseY);
        }
        if (button == 0 && (workspace.clicked(mouseX, mouseY) || encoding.clicked(mouseX, mouseY))) {
            return true;
        }
        // 先检查扩展UI面板是否处理点击
        if (advancedCodingPanel != null && advancedCodingPanel.isVisible()) {
            if (advancedCodingPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (cosmeticArmorPanel != null && cosmeticArmorPanel.isVisible()) {
            if (cosmeticArmorPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (curiosPanel != null && curiosPanel.isVisible()) {
            if (curiosPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            if (button == 0) {
                var curioToggleSlot = getCurioToggleSlotAt(mouseX, mouseY);
                if (curioToggleSlot != null) {
                    curioToggleSlot.toggleRenderStatus();
                    CuriosBridge.toggleRender(curioToggleSlot.getIdentifier(), curioToggleSlot.getSlotIndex());
                    playClick();
                    return true;
                }
            }
        }
        if (toolboxPanel != null && toolboxPanel.isVisible()) {
            if (toolboxPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (toolkit.clicked(mouseX, mouseY, button)) {
            return true;
        }
        if (resonatingLightningPatternCodingPanel != null && resonatingLightningPatternCodingPanel.isVisible()) {
            if (resonatingLightningPatternCodingPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (drivePanel != null && drivePanel.isVisible() && drivePanel.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && providers.clicked(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && providers.quickInsert(getPlayerInventorySlotAt(mouseX, mouseY))) {
            return true;
        }
        if (button == 0 && patternCache.clicked(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Nullable
    private Slot getSlotAt(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        for (int menuPos = 0; menuPos < menu.slots.size(); menuPos++) {
            Slot slot = menu.slots.get(menuPos);
            if (!slot.isActive()) {
                continue;
            }
            if (shouldIgnoreGhostSlot(menuPos, slot, relX, relY)) {
                continue;
            }
            if (relX >= slot.x && relX < slot.x + 16 && relY >= slot.y && relY < slot.y + 16) {
                return slot;
            }
        }
        return null;
    }

    private boolean shouldIgnoreGhostSlot(int menuPos, Slot slot, int relX, int relY) {
        var semantic = menu.getSlotSemantic(slot);
        if (semantic != null) {
            return false;
        }
        if (menuPos == slot.index) {
            return false;
        }
        if (upgradesPanel == null) {
            return false;
        }
        var bounds = upgradesPanel.getBounds();
        int panelLeft = bounds.getX();
        int panelTop = bounds.getY();
        int panelRight = panelLeft + bounds.getWidth();
        int panelBottom = panelTop + bounds.getHeight();
        boolean insideUpgradePanel = relX >= panelLeft && relX < panelRight && relY >= panelTop && relY < panelBottom;
        return !insideUpgradePanel;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (onboardingOverlay.isActive()) {
            return onboardingOverlay.charTyped(codePoint, modifiers);
        }
        if (drivePanel != null && drivePanel.charTyped(codePoint, modifiers)) {
            return true;
        }
        if (providers.toolbar().charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (onboardingOverlay.isActive()) {
            return onboardingOverlay.keyPressed(keyCode, scanCode, modifiers);
        }
        if (drivePanel != null && drivePanel.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (providers.toolbar().keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (workspace.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (WcwtKeybindings.TOGGLE_FAVORITE_ITEM.matches(keyCode, scanCode) && toggleFavoriteForHoveredRepoSlot()) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean isPlayerInventorySlot(Slot slot) {
        return slot.container == minecraft.player.getInventory();
    }

    @Nullable
    private Slot getPlayerInventorySlotAt(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        for (Slot slot : menu.slots) {
            if (!isPlayerInventorySlot(slot) || !slot.isActive()) {
                continue;
            }
            if (relX >= slot.x && relX < slot.x + PLAYER_INVENTORY_SLOT_HIT_SIZE
                    && relY >= slot.y && relY < slot.y + PLAYER_INVENTORY_SLOT_HIT_SIZE) {
                return slot;
            }
        }
        return null;
    }

    private static boolean inRect(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static boolean inRect(int x, int y, ExtendedPanelLayout.Rect rect) {
        return inRect(x, y, rect.left(), rect.top(), rect.width(), rect.height());
    }

    private CurioSlot getCurioToggleSlotAt(double mouseX, double mouseY) {
        if (curiosPanel == null || !curiosPanel.isVisible()) {
            return null;
        }
        for (var slot : getCurioSlots()) {
            if (slot instanceof CurioSlot curioSlot
                    && curioSlot.canToggleRendering()
                    && slot.x != HIDDEN_SLOT_POS.getX()
                    && slot.y != HIDDEN_SLOT_POS.getY()) {
                int toggleX = leftPos + slot.x + 12;
                int toggleY = topPos + slot.y - 1;
                if (mouseX >= toggleX && mouseX < toggleX + 8 && mouseY >= toggleY && mouseY < toggleY + 8) {
                    return curioSlot;
                }
            }
        }
        return null;
    }

    private void startOnboardingTopic(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic topic, boolean playSound) {
        if (topic == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.MAIN && onboardingOriginalCollapsed == null) {
            onboardingOriginalCollapsed = collapsedLayout;
        }
        onboardingOverlay.openTopic(topic, playSound);
    }

    private void openPracticeGuide() {
        WcwtClientConfig.markGuideTopicSeen("practice_intro");
        minecraft.setScreen(new WcwtPracticeGuideScreen(this,
                () -> startOnboardingTopic(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.MAIN, true)));
    }

    private void maybeTriggerExtendedUiGuide(IExtendedUIHost.ExtendedUIType newType) {
        if (WcwtPracticeClient.inRoom() || onboardingOverlay.isActive() || newType == IExtendedUIHost.ExtendedUIType.NONE) {
            return;
        }
        var topic = switch (newType) {
            case ADVANCED_CODING -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.ADVANCED_CODING;
            case DRIVE -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.DRIVE;
            case TOOLKIT -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.TOOLKIT;
            case CURIOS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.CURIOS;
            case COSMETIC_ARMOR -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.COSMETIC_ARMOR;
            case TOOL_SLOTS_BOX -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.TOOLBOX;
            case RESONATING_LIGHTNING_PATTERN_CODING ->
                    com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.RESONATING_LIGHTNING;
            default -> null;
        };
        if (topic != null && !WcwtClientConfig.hasSeenGuideTopic(topic.id())) {
            startOnboardingTopic(topic, false);
        }
    }

    private void handleOnboardingStepEnter(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic topic,
                                           com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step step) {
        // 1. 折叠 ↔ 完整模式实时切换对比演示（无缝保持当前引导步骤）
        if (topic == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.MAIN) {
            if ((step == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step.COLLAPSE_EXPANDED_DEMO
                    || step == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step.BATCH_PROCESSING
                    || step == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step.PATTERN_CACHE)
                    && collapsedLayout) {
                setCollapsedForOnboardingDemo(false);
                return;
            }
            if (step == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step.COLLAPSE_RETURN_DEMO && !collapsedLayout) {
                setCollapsedForOnboardingDemo(true);
                return;
            }
        }

        // 2. EAEP 映射四步实时模拟填入（仅本地临时演示，绝不写入真实配置，离开立即还原）
        String demoRaw = Component.translatable("gui.wcwt.guide.demo.map_raw").getString();
        String demoTarget = Component.translatable("gui.wcwt.guide.demo.map_target").getString();
        switch (step) {
            case EAEP_MAP_DEMO_1 -> applyOnboardingMappingDemo(demoRaw, "");
            case EAEP_MAP_DEMO_2 -> applyOnboardingMappingDemo(demoRaw, demoTarget);
            case EAEP_MAP_DEMO_3 -> applyOnboardingMappingDemo(demoTarget, "");
            case EAEP_MAP_DEMO_4 -> applyOnboardingMappingDemo(demoTarget, demoTarget);
            default -> restoreOnboardingDemoFields();
        }
    }

    private void handleOnboardingGuideClose(com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic topic) {
        restoreOnboardingDemoFields();
        WcwtClientConfig.markGuideTopicSeen(topic.id());
        Boolean restoreCollapsed = onboardingOriginalCollapsed;
        onboardingOriginalCollapsed = null;
        if (topic == com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.GuideTopic.MAIN
                && restoreCollapsed != null
                && restoreCollapsed != collapsedLayout) {
            setCollapsedForOnboardingDemo(restoreCollapsed);
        }
    }

    private void setCollapsedForOnboardingDemo(boolean nextCollapsed) {
        menu.setTerminalCollapsed(nextCollapsed);
        PacketDistributor.sendToServer(new TerminalCollapsePacket(menu.containerId, nextCollapsed));
        reopenForCollapseState(nextCollapsed);
    }

    private void applyOnboardingMappingDemo(String searchValue, String mappingValue) {
        if (!onboardingMappingDemoActive) {
            onboardingSavedSearch = providers.toolbar().searchText();
            onboardingSavedMapping = providers.toolbar().mappingText();
            onboardingMappingDemoActive = true;
        }
        providers.toolbar().setSearchText(searchValue);
        providers.toolbar().setMappingText(mappingValue);
    }

    private void restoreOnboardingDemoFields() {
        if (!onboardingMappingDemoActive) {
            return;
        }
        onboardingMappingDemoActive = false;
        if (onboardingSavedSearch != null) {
            providers.toolbar().setSearchText(onboardingSavedSearch);
        }
        if (onboardingSavedMapping != null) {
            providers.toolbar().setMappingText(onboardingSavedMapping);
        }
        onboardingSavedSearch = null;
        onboardingSavedMapping = null;
    }

    boolean handleOnboardingMouseClickPre(double mouseX, double mouseY, int button) {
        return onboardingOverlay.isActive() && onboardingOverlay.mouseClicked(mouseX, mouseY, button);
    }

    boolean handleOnboardingMouseScrollPre(double mouseX, double mouseY, double scrollY) {
        return onboardingOverlay.isActive() && onboardingOverlay.mouseScrolled(mouseX, mouseY, scrollY);
    }

    boolean handleOnboardingKeyPressPre(int keyCode, int scanCode, int modifiers) {
        return onboardingOverlay.isActive() && onboardingOverlay.keyPressed(keyCode, scanCode, modifiers);
    }

    void renderOnboardingOverlayPost(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (onboardingOverlay.isActive()) {
            onboardingOverlay.render(guiGraphics, this.font, this.width, this.height, mouseX, mouseY);
        }
    }

    Hint practiceHint(WcwtPracticeStep step) {
        var log = appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.OAK_LOG);
        return switch (step) {
            case TAKE_LOG -> new Hint("action.take_log", menu.slots.stream().filter(RepoSlot.class::isInstance)
                    .map(RepoSlot.class::cast).filter(slot -> slot.getEntry() != null && log.equals(slot.getEntry().getWhat()))
                    .findFirst().map(this::practiceSlot).orElse(null));
            case RETURN_LOG -> new Hint("action.return_log", inventoryPracticeSlot(net.minecraft.world.item.Items.OAK_LOG));
            case FILL_INPUT, FILL_OUTPUT -> practiceGhostHint(step == WcwtPracticeStep.FILL_INPUT);
            case ENCODE_MANUAL, LOAD_AUTO_BLANK, LOAD_MAPPING_BLANK -> practiceBlankHint();
            case UPLOAD_MANUAL -> new Hint("action.manual_upload", practiceUploadTarget());
            case ENABLE_UPLOAD -> new Hint("action.enable_upload", practiceRect(providers.toolbar().rect(ProviderToolbar.Button.AUTO_UPLOAD)));
            case TRANSFER_IRON, TRANSFER_GOLD, TRANSFER_AGAIN -> WcwtPracticeClient.recipeSearchHint(step);
            case ENCODE_IRON, ENCODE_GOLD -> new Hint("action.encode_upload", widgetRect(encoding.encodeButton(), 2),
                    WcwtPracticeClient.state().target());
            case SAVE_MAPPING -> providers.toolbar().mappingText().strip().equals(WcwtPractice.SECOND_PROVIDER)
                    ? new Hint("action.add_mapping", practiceRect(providers.toolbar().rect(ProviderToolbar.Button.ADD_MAPPING)))
                    : new Hint("action.type_mapping", practiceRect(providers.toolbar().mappingRect()), WcwtPractice.SECOND_PROVIDER);
            case FINISHED, FINISHED_BASIC -> new Hint("action.finish", widgetRect(onboardingGuideButton, 2));
            case INACTIVE -> new Hint(Component.empty(), null, null);
        };
    }

    Rect2i practiceGuideBounds() {
        return widgetRect(onboardingGuideButton, 2);
    }

    private Hint practiceGhostHint(boolean input) {
        if (encoding.mode() != EncodingMode.PROCESSING) {
            return new Hint("action.processing", widgetRect(encoding.tab(EncodingMode.PROCESSING), 2));
        }
        var item = input ? net.minecraft.world.item.Items.RAW_COPPER : net.minecraft.world.item.Items.COPPER_INGOT;
        var ghost = menu.getSlots(input ? WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS
                : WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS).getFirst();
        if (menu.getCarried().isEmpty()) {
            return new Hint("action.pick_up", inventoryPracticeSlot(item), item.getDescription());
        }
        if (ghost.getItem().is(item)) {
            int index = input ? 1 : 2;
            var originalSlot = menu.slots.stream().filter(this::isPlayerInventorySlot)
                    .filter(slot -> slot.container == minecraft.player.getInventory() && slot.getContainerSlot() == index)
                    .findFirst().orElse(null);
            return new Hint("action.put_back", originalSlot == null ? null : practiceSlot(originalSlot));
        }
        return new Hint(input ? "action.fill_input" : "action.fill_output", practiceSlot(ghost));
    }

    private Hint practiceBlankHint() {
        var slot = menu.getSlots(appeng.menu.SlotSemantics.BLANK_PATTERN).getFirst();
        if (slot.hasItem()) {
            return new Hint("action.encode", widgetRect(encoding.encodeButton(), 2));
        }
        var blank = appeng.core.definitions.AEItems.BLANK_PATTERN.asItem();
        return menu.getCarried().is(blank) ? new Hint("action.place_blank", practiceSlot(slot))
                : new Hint("action.pick_up", inventoryPracticeSlot(blank), blank.getDescription());
    }

    private Rect2i practiceUploadTarget() {
        var button = providers.firstUploadButton();
        return practiceRect(button != null ? button : providers.page());
    }

    @Nullable
    private Rect2i inventoryPracticeSlot(net.minecraft.world.item.Item item) {
        return menu.slots.stream().filter(this::isPlayerInventorySlot).filter(slot -> slot.getItem().is(item))
                .findFirst().map(this::practiceSlot).orElse(null);
    }

    private Rect2i practiceSlot(Slot slot) {
        return new Rect2i(leftPos + slot.x - 2, topPos + slot.y - 2, 20, 20);
    }

    private Rect2i practiceRect(ExtendedPanelLayout.Rect rect) {
        return new Rect2i(leftPos + rect.left() - 2, topPos + rect.top() - 2, rect.width() + 4, rect.height() + 4);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        if (onboardingOverlay.isActive()) {
            super.render(guiGraphics, -9999, -9999, partialTicks);
            return;
        }
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
    }

    private com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea locateOnboardingTarget(
            com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.Step step) {
        int meBottomOffset = collapsedLayout ? 191 : 235;
        return switch (step) {
            case COLLAPSE_INTRO, COLLAPSE_RETURN_DEMO -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    widgetRect(collapseToggleButton, 3));
            case COLLAPSE_EXPANDED_DEMO -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    !collapsedLayout
                            ? new Rect2i(leftPos + 5, topPos + imageHeight - 155, 346, 56)
                            : widgetRect(collapseToggleButton, 3));
            case BATCH_PROCESSING -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    !collapsedLayout
                            ? new Rect2i(leftPos + 5, topPos + imageHeight - 155, 168, 56)
                            : widgetRect(collapseToggleButton, 3),
                    Component.translatable("gui.wcwt.guide.demo.batch"));
            case PATTERN_CACHE -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    !collapsedLayout
                            ? new Rect2i(leftPos + 173, topPos + imageHeight - 155, 178, 56)
                            : widgetRect(collapseToggleButton, 3));
            case TOP_FILTERS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    new Rect2i(leftPos + 76, topPos + 1, 260, 17));
            case FAVORITES_AND_VIEWCELLS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    new Rect2i(leftPos - 18, topPos + 2, 22, Math.min(130, imageHeight - 20)));
            case MANUAL_MODES -> {
                Rect2i tabs = unionWidgets(3, workspace.modeButtons());
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        tabs != null ? tabs
                                : new Rect2i(leftPos + 5, topPos + imageHeight - meBottomOffset, 166, collapsedLayout ? 88 : 80));
            }
            case MANUAL_WORKBENCH_SUBS -> {
                Rect2i subs = unionWidgets(3, workspace.optionButtons());
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        subs != null ? subs
                                : new Rect2i(leftPos + 126, topPos + imageHeight - (collapsedLayout ? 132 : 182), 24, 24));
            }
            case MANUAL_BULK_CRAFT -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + 5, topPos + imageHeight - meBottomOffset, 166, collapsedLayout ? 88 : 80),
                    Component.translatable("gui.wcwt.guide.demo.bulk_craft"));
            case PATTERN_ENCODE_TOOLS -> {
                Rect2i tools = unionWidgets(3, encoding.optionButtons());
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        tools != null ? tools
                                : new Rect2i(leftPos + 173, topPos + imageHeight - meBottomOffset, 178, 80));
            }
            case PATTERN_MULTIPLIERS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + 173, topPos + imageHeight - meBottomOffset, 178, 80),
                    Component.translatable("gui.wcwt.guide.demo.multiplier"));
            case PATTERN_ENCODE_BTN -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    widgetRect(encoding.encodeButton(), 3));
            case MGMT_DISPLAY_AND_COMPACT -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    toolbarRect(ProviderToolbar.Button.DISPLAY_MODE, ProviderToolbar.Button.SHOW_SLOTS),
                    Component.translatable("gui.wcwt.guide.demo.compact_slots"));
            case MGMT_AUTO_UPLOAD_CRAFTING -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    toolbarRect(ProviderToolbar.Button.AUTO_UPLOAD));
            case MGMT_SEARCH_AND_PROVIDERS -> {
                var page = providers.page();
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(practiceRect(
                        new ExtendedPanelLayout.Rect(page.left(), page.top(), page.width() + 14, page.height())));
            }
            case EAEP_PROCESSING_UNIQUE -> {
                int top = providers.toolbar().searchRect().top() - 2;
                int bottom = providers.page().top() + providers.page().height() + 2;
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                        new Rect2i(leftPos + 173, topPos + top, 180, Math.max(48, bottom - top)),
                        Component.translatable("gui.wcwt.guide.demo.unique_upload"));
            }
            case EAEP_MAP_DEMO_1 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    practiceRect(providers.toolbar().searchRect()),
                    Component.translatable("gui.wcwt.guide.demo.map1"));
            case EAEP_MAP_DEMO_2 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    practiceRect(providers.toolbar().mappingRect()),
                    Component.translatable("gui.wcwt.guide.demo.map2"));
            case EAEP_MAP_DEMO_3 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    toolbarRect(ProviderToolbar.Button.ADD_MAPPING),
                    Component.translatable("gui.wcwt.guide.demo.map3"));
            case EAEP_MAP_DEMO_4 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    toolbarRect(ProviderToolbar.Button.DELETE_MAPPING, ProviderToolbar.Button.CANCEL),
                    Component.translatable("gui.wcwt.guide.demo.map4"));
            case REOPEN_GUIDE_AND_EXTENSIONS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    widgetRect(onboardingGuideButton, 3));

            // ─── 扩展面板首次打开专属分章 ───
            case ADV_DIRECTION_EDITOR -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    advancedCodingPanel != null && advancedCodingPanel.isVisible()
                            ? advancedCodingPanel.getBounds() : extendedRightBarRect(),
                    Component.translatable("gui.wcwt.guide.demo.directions"));
            case ADV_BATCH_REPLACE -> {
                Rect2i replaceRect = null;
                if (advancedCodingPanel != null && advancedCodingPanel.isVisible()) {
                    Rect2i in = advancedCodingPanel.getReplaceInputArea();
                    Rect2i out = advancedCodingPanel.getReplaceOutputArea();
                    int x0 = Math.min(in.getX(), out.getX()) - 3;
                    int y0 = Math.min(in.getY(), out.getY()) - 3;
                    int x1 = Math.max(in.getX() + in.getWidth(), out.getX() + out.getWidth()) + 3;
                    int y1 = Math.max(in.getY() + in.getHeight(), out.getY() + out.getHeight()) + 3;
                    replaceRect = new Rect2i(x0, y0, Math.max(20, x1 - x0), Math.max(20, y1 - y0));
                }
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        replaceRect != null ? replaceRect : extendedRightBarRect());
            }
            case ADV_CELL_CONFIG -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    advancedCodingPanel != null && advancedCodingPanel.isVisible()
                            ? advancedCodingPanel.getBounds() : extendedRightBarRect());
            case DRIVE_HEADER_PRIORITY, DRIVE_CELL_SHIFT -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    drivePanel != null && drivePanel.isVisible()
                            ? drivePanel.getBounds() : extendedRightBarRect());
            case DRIVE_WORKBENCH_DRAWER -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    drivePanel != null && drivePanel.isVisible()
                            ? drivePanel.getBounds() : extendedRightBarRect(),
                    Component.translatable("gui.wcwt.guide.demo.drive_workbench"));
            case TOOLKIT_STORAGE, TOOLKIT_HOTBAR -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    Objects.requireNonNullElseGet(toolkit.bounds(), this::extendedRightBarRect));
            case CURIOS_OVERVIEW -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    curiosPanel != null && curiosPanel.isVisible()
                            ? curiosPanel.getBounds() : extendedRightBarRect());
            case COSMETIC_ARMOR_OVERVIEW -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    cosmeticArmorPanel != null && cosmeticArmorPanel.isVisible()
                            ? cosmeticArmorPanel.getBounds() : extendedRightBarRect());
            case TOOLBOX_OVERVIEW -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    toolboxPanel != null && toolboxPanel.isVisible()
                            ? toolboxPanel.getBounds() : extendedRightBarRect());
            case RESONATING_LIGHTNING_OVERVIEW -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    resonatingLightningPatternCodingPanel != null && resonatingLightningPatternCodingPanel.isVisible()
                            ? resonatingLightningPatternCodingPanel.getBounds() : extendedRightBarRect());
        };
    }

    /** The smallest area around all of these buttons, with a small margin. */
    private Rect2i toolbarRect(ProviderToolbar.Button... buttons) {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (var button : buttons) {
            var rect = providers.toolbar().rect(button);
            if (rect != null) {
                left = Math.min(left, rect.left());
                top = Math.min(top, rect.top());
                right = Math.max(right, rect.left() + rect.width());
                bottom = Math.max(bottom, rect.top() + rect.height());
            }
        }
        return practiceRect(new ExtendedPanelLayout.Rect(left, top, right - left, bottom - top));
    }

    @Nullable
    private static Rect2i unionWidgets(int pad, Collection<AbstractWidget> widgetsToUnion) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (var w : widgetsToUnion) {
            if (w != null && w.visible) {
                minX = Math.min(minX, w.getX() - pad);
                minY = Math.min(minY, w.getY() - pad);
                maxX = Math.max(maxX, w.getX() + w.getWidth() + pad);
                maxY = Math.max(maxY, w.getY() + w.getHeight() + pad);
            }
        }
        return (minX < maxX && minY < maxY) ? new Rect2i(minX, minY, maxX - minX, maxY - minY) : null;
    }

    @Nullable
    private static Rect2i widgetRect(@Nullable net.minecraft.client.gui.components.AbstractWidget widget, int pad) {
        if (widget == null || !widget.visible) {
            return null;
        }
        return new Rect2i(widget.getX() - pad, widget.getY() - pad,
                widget.getWidth() + pad * 2, widget.getHeight() + pad * 2);
    }

    private Rect2i extendedRightBarRect() {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        net.minecraft.client.gui.components.AbstractWidget[] candidates = {
                collapseToggleButton, advancedCodingButton, cosmeticArmorButton, curiosButton,
                toolboxButton, toolkitButton, resonatingLightningPatternCodingButton, driveButton
        };
        for (var w : candidates) {
            if (w != null && w.visible) {
                minX = Math.min(minX, w.getX() - 4);
                minY = Math.min(minY, w.getY() - 4);
                maxX = Math.max(maxX, w.getX() + w.getWidth() + 4);
                maxY = Math.max(maxY, w.getY() + w.getHeight() + 4);
            }
        }
        if (minX < maxX && minY < maxY) {
            return new Rect2i(minX, minY, maxX - minX, maxY - minY);
        }
        return new Rect2i(leftPos + imageWidth - 4, topPos, 30, Math.min(imageHeight, 160));
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderCosmeticArmorToggleOverlay(guiGraphics);
        if (drivePanel != null && drivePanel.renderRichTooltip(guiGraphics, mouseX, mouseY)) {
            return;
        }

        var product = encoding.productAt(mouseX, mouseY);
        if (product.isEmpty()) {
            product = workspace.productAt(mouseX, mouseY);
        }
        if (!product.isEmpty()) {
            guiGraphics.renderTooltip(font, product, mouseX, mouseY);
            return;
        }

        var toolkitTooltip = toolkit.tooltip(mouseX, mouseY);
        if (toolkitTooltip != null) {
            guiGraphics.renderTooltip(font, toolkitTooltip, mouseX, mouseY);
            return;
        }

        if (providers.renderTooltip(guiGraphics, mouseX, mouseY)) {
            return;
        }

        var curioToggleSlot = getCurioToggleSlotAt(mouseX, mouseY);
        if (curioToggleSlot != null) {
            guiGraphics.renderTooltip(font, Component.translatable("gui.curios.toggle"), mouseX, mouseY);
            return;
        }

        if (curiosPanel != null
                && curiosPanel.isVisible()
                && hoveredSlot instanceof CurioSlot curioSlot
                && getMenu().getCarried().isEmpty()
                && hoveredSlot.getItem().isEmpty()) {
            guiGraphics.renderTooltip(font, Component.literal(getCurioSlotName(curioSlot)), mouseX, mouseY);
            return;
        }

        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void rememberManagementToolkitOpenState(boolean open) {
        if (!WcwtClientConfig.expandToolkitInManagementArea()) {
            return;
        }
        WcwtClientConfig.setLastManagementToolkitOpen(open);
    }

    private void restoreManagementToolkitOpenStateIfNeeded() {
        if (attemptedRestoreManagementToolkitOpenState || !WcwtClientConfig.expandToolkitInManagementArea()) {
            return;
        }
        attemptedRestoreManagementToolkitOpenState = true;
        var host = menu.getMenuHost();
        if (host == null || !WcwtClientConfig.lastManagementToolkitOpen()) {
            return;
        }
        if (menu.getSyncedExtendedUIType() != IExtendedUIHost.ExtendedUIType.NONE) {
            return;
        }
        host.setCurrentExtendedUI(IExtendedUIHost.ExtendedUIType.TOOLKIT);
        PacketDistributor.sendToServer(new ExtendedUIPacket(menu.containerId, IExtendedUIHost.ExtendedUIType.TOOLKIT));
        updateExtendedUIVisibility();
    }

    private static String getCurioSlotName(CurioSlot slot) {
        String key = "curios.identifier." + slot.getIdentifier();
        if (I18n.exists(key)) {
            return I18n.get(key);
        }
        String identifier = slot.getIdentifier();
        return identifier.isEmpty()
                ? ""
                : Character.toUpperCase(identifier.charAt(0)) + identifier.substring(1).toLowerCase();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (drivePanel != null && drivePanel.isVisible() && drivePanel.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        if (advancedCodingPanel != null && advancedCodingPanel.isVisible()) {
            if (advancedCodingPanel.mouseReleased(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible()
                && resonatingLightningPatternCodingPanel.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (drivePanel != null && drivePanel.isVisible()
                && drivePanel.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (advancedCodingPanel != null && advancedCodingPanel.isVisible()
                && advancedCodingPanel.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible()
                && resonatingLightningPatternCodingPanel.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (onboardingOverlay.isActive()) {
            return onboardingOverlay.mouseScrolled(mouseX, mouseY, scrollY);
        }
        if (drivePanel != null && drivePanel.isVisible() && drivePanel.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (advancedCodingPanel != null && advancedCodingPanel.isVisible()
                && advancedCodingPanel.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (resonatingLightningPatternCodingPanel != null
                && resonatingLightningPatternCodingPanel.isVisible()
                && resonatingLightningPatternCodingPanel.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (patternCache.scrolled(mouseX, mouseY, scrollY) || encoding.scrolled(mouseX, mouseY, scrollY)
                || workspace.scrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (scrollY != 0 && curiosScrollbar != null && curiosScrollbar.isVisible()
                && isMouseOverCuriosPanel(mouseX, mouseY)
                && curiosScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            panelSlotActivityDirty = true;
            return true;
        }
        if (providers.scrolled(mouseX, mouseY, scrollY) || toolkit.scrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

}
