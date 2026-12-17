package com.lhy.wcwt.client;

import appeng.client.gui.Icon;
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
import appeng.client.gui.widgets.ActionButton;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.TabButton;
import appeng.client.gui.widgets.ToggleButton;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.Point;
import appeng.core.localization.ButtonToolTips;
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
import com.lhy.wcwt.compat.ExtendedAePlusUploadCompat;
import com.lhy.wcwt.compat.plus.PlusMappingClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.panels.*;
import com.lhy.wcwt.client.gui.widgets.*;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.EncodePatternPacket;
import com.lhy.wcwt.network.ExtendedUIPacket;
import com.lhy.wcwt.network.ManualAnvilNamePacket;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.lhy.wcwt.network.ManualWorkspaceModePacket;
import com.lhy.wcwt.network.TerminalCollapsePacket;
import com.lhy.wcwt.network.PatternMultiplierPacket;
import com.lhy.wcwt.network.PatternModePacket;
import com.lhy.wcwt.network.PatternSelectionPacket;
import com.lhy.wcwt.network.PatternEncodingOptionPacket;
import com.lhy.wcwt.network.StonecuttingRecipeSelectionPacket;
import com.lhy.wcwt.network.CycleProcessingOutputPacket;
import com.lhy.wcwt.pattern.PatternMultiplier;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeOverlay.Hint;
import com.lhy.wcwt.menu.CurioSlot;
import com.lhy.wcwt.menu.ToolkitSlot;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WcwtActivatableSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.fml.ModList;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.network.PacketDistributor;
import appeng.parts.encoding.EncodingMode;
import org.anti_ad.mc.ipn.api.IPNButton;
import org.anti_ad.mc.ipn.api.IPNGuiHint;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.item.crafting.RecipeHolder;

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
    private static final int MANUAL_STONECUTTER_COLS = 4;
    private static final int MANUAL_STONECUTTER_ROWS = 2;
    private static final int MANUAL_STONECUTTER_CELL_W = 18;
    private static final int MANUAL_STONECUTTER_CELL_H = 20;

    // ─── 可选模组的反射目标（统一走 WcwtReflect，缺失时自动降级，不影响进游戏） ───
    private static final String ESM_SOUND_MUFFLER_COMMON =
            "com.leobeliik.extremesoundmuffler.SoundMufflerCommon";

    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");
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

    /** 4 个样板模式 tab 按钮中**最顶**的那个（modeTabButton3）。扩展按钮 Y 锚到它的顶部。*/
    private TabButton topModeTabButton;
    private TabButton tabCrafting;
    private TabButton tabProcessing;
    private TabButton tabSmithing;
    private TabButton tabStonecutting;
    private EncodingMode patternEncodingMode = EncodingMode.PROCESSING;
    private EncodingMode lastSyncedPatternEncodingMode = EncodingMode.PROCESSING;

    private IconButton manualCraftingButton;
    private IconButton manualSmithingButton;
    private IconButton manualAnvilButton;
    private IconButton manualStonecutterButton;
    private ManualModeTabButton manualTabCrafting;
    private ManualModeTabButton manualTabAnvil;
    private ManualModeTabButton manualTabSmithing;
    private ManualModeTabButton manualTabStonecutting;
    private Scrollbar manualStonecutterScrollbar;
    @Nullable
    private ResourceLocation lastAutoScrolledManualStonecutterRecipeId;
    private EditBox manualAnvilNameField;
    private boolean syncingManualAnvilNameField;
    private @Nullable AbstractWidget clearCraftingGridButton;
    private @Nullable AbstractWidget clearToPlayerInvButton;
    private ActionButton encodePatternButton;
    private ActionButton clearPatternEncodingButton;
    private WcwtProcessingMaterialsMergeButton processingMaterialsMergeButton;
    private ActionButton cycleProcessingOutputButton;
    private ToggleButton patternSubstitutionButton;
    private ToggleButton patternFluidSubstitutionButton;
    private ToggleButton manualPatternSubstitutionButton;
    private ToggleButton manualPatternFluidSubstitutionButton;
    
    // 样板倍增按钮
    private PatternMultiplierButton[] multiplierButtons;
    private PatternMultiplierButton[] collapsedMultiplierButtons;
    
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
    /** 样板缓存区滑块：36槽库存，主界面只显示2行×9列。 */
    private Scrollbar patternCacheScrollbar;
    private Scrollbar patternEncodingScrollbar;
    private Scrollbar stonecuttingPatternScrollbar;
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

    private static final int PATTERN_CACHE_COLS = 9;
    private static final int PATTERN_CACHE_VISIBLE_ROWS = 2;
    private static final int PATTERN_CACHE_SLOT_X = 176;
    private static final int PATTERN_CACHE_SLOT_BOTTOM = 142;
    /** 相对样板缓存区背景的纵向微调（负数 = 整体上移）；槽位绘制与 {@link #isMouseOverPatternCache} 共用。 */
    private static final int PATTERN_CACHE_SLOT_Y_OFFSET = -1;
    private static final int PATTERN_CACHE_SCROLLBAR_HEIGHT = 34;
    private final List<Slot> favoritedRepoSlots = new ArrayList<>();
    private boolean repoSlotsPending;
    private static final int ANVIL_TOO_EXPENSIVE_COST = 40;
    private static final int PLAYER_INVENTORY_SLOT_HIT_SIZE = 18;
    private static final Point HIDDEN_SLOT_POS = new Point(-9999, -9999);
    private static final ResourceLocation CURIOS_INVENTORY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("curios", "textures/gui/curios/inventory.png");
    private static final ResourceLocation AE2_STATES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation WCWT_GUI_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wireless_comprehensive_work_terminal_gui.png");
    private static final ResourceLocation WCWT_EXTENDED_CRAFTING_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_extended_crafting.png");
    private static final ResourceLocation WCWT_STATES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_states.png");
    private static final ResourceLocation TUTORIAL_GUIDE_ICON =
            ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "textures/guis/tutorial_guide_icon.png");
    private static final int SELECTED_PATTERN_BG_U = 32;
    private static final int SELECTED_PATTERN_BG_V = 128;
    private static final int SELECTED_PATTERN_BG_SIZE = 18;
    private static final ResourceLocation AE2_PATTERN_MODES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/pattern_modes.png");
    private static final ResourceLocation WTLIB_ICONS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/wtlib/guis/icons.png");
    private static final int PATTERN_ENCODING_BG_WIDTH = 124;
    private static final int PATTERN_ENCODING_BG_HEIGHT = 66;
    private static final int PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT = -16;
    private static final int PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT = -7;
    private static final int STONECUTTING_RESULT_COLS = 4;
    private static final int STONECUTTING_RESULT_ROWS = 2;
    private static final int STONECUTTING_RESULT_SLOT_W = 20;
    private static final int STONECUTTING_RESULT_SLOT_H = 22;
    private static final int STONECUTTING_RESULT_SRC_X = 124;
    private static final int STONECUTTING_RESULT_SRC_Y = 140;
    
    // 样板选择状态（保留以备后续功能使用）
    private boolean patternSelectionLockedMode = false;
    private int selectedPatternCacheIndex = -1;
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

        patternCacheScrollbar = widgets.addScrollBar("caching_scrollbar", Scrollbar.SMALL);
        patternCacheScrollbar.setHeight(PATTERN_CACHE_SCROLLBAR_HEIGHT);
        patternCacheScrollbar.setCaptureMouseWheel(false);

        patternEncodingScrollbar = widgets.addScrollBar("processingPatternModeScrollbar", Scrollbar.SMALL);
        patternEncodingScrollbar.setRange(0, 24, 3);
        patternEncodingScrollbar.setCaptureMouseWheel(false);

        stonecuttingPatternScrollbar = widgets.addScrollBar("stonecuttingPatternModeScrollbar", Scrollbar.SMALL);
        stonecuttingPatternScrollbar.setRange(0, 0, STONECUTTING_RESULT_COLS);
        stonecuttingPatternScrollbar.setCaptureMouseWheel(false);

        manualStonecutterScrollbar = widgets.addScrollBar("manual_stonecutter_scrollbar", Scrollbar.SMALL);
        manualStonecutterScrollbar.setRange(0, 0, MANUAL_STONECUTTER_ROWS);
        manualStonecutterScrollbar.setHeight(40);
        manualStonecutterScrollbar.setCaptureMouseWheel(false);

        providers = new ProviderListView(this);
        toolkit = new ToolkitView(this);

        curiosScrollbar = widgets.addScrollBar("curios_scrollbar", Scrollbar.SMALL);
        curiosScrollbar.setHeight(CuriosPanel.DEFAULT_SCROLLBAR_HEIGHT);
        curiosScrollbar.setCaptureMouseWheel(false);

        prewarmKeyTypeSelectionScreenHeight();
        craftableIndicatorsChanged = true;

        // 以下所有 widgets.add() 必须在构造函数中完成，确保 populateScreen() 在 init() 中运行时
        // compositeWidgets 已有内容，才能被正确定位显示。（AE2 的约定：composite widget 在构造函数注册）
        manualCraftingButton = new IconButton(0, 0, 8, 8,
                32, 48, 32, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.ae2.CraftingTerminal"),
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.SMITHING))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button0", manualCraftingButton);

        manualSmithingButton = new IconButton(0, 0, 8, 8,
                64, 48, 64, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.smithing"),
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.ANVIL))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button1", manualSmithingButton);

        manualAnvilButton = new IconButton(0, 0, 8, 8,
                48, 48, 48, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.anvil"),
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button2", manualAnvilButton);

        manualStonecutterButton = new IconButton(0, 0, 8, 8,
                80, 48, 80, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.stonecutter"),
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.CRAFTING))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button3", manualStonecutterButton);

        manualTabCrafting = new ManualModeTabButton(32, 48,
                Component.translatable("gui.ae2.CraftingTerminal"),
                () -> menu.getManualWorkspaceMode() == ManualWorkspaceMode.CRAFTING,
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.CRAFTING));
        widgets.add("manual_tab_button0", manualTabCrafting);

        manualTabAnvil = new ManualModeTabButton(48, 48,
                Component.translatable("gui.wcwt.manual_workspace.anvil"),
                () -> menu.getManualWorkspaceMode() == ManualWorkspaceMode.ANVIL,
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.ANVIL));
        widgets.add("manual_tab_button1", manualTabAnvil);

        manualTabSmithing = new ManualModeTabButton(64, 48,
                Component.translatable("gui.wcwt.manual_workspace.smithing"),
                () -> menu.getManualWorkspaceMode() == ManualWorkspaceMode.SMITHING,
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.SMITHING));
        widgets.add("manual_tab_button2", manualTabSmithing);

        manualTabStonecutting = new ManualModeTabButton(80, 48,
                Component.translatable("gui.wcwt.manual_workspace.stonecutter"),
                () -> menu.getManualWorkspaceMode() == ManualWorkspaceMode.STONECUTTER,
                btn -> switchManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER));
        widgets.add("manual_tab_button3", manualTabStonecutting);

        manualAnvilNameField = new TransparentEditBox(font, 0, 0, 88, 12, Component.empty());
        manualAnvilNameField.setCanLoseFocus(true);
        manualAnvilNameField.setTextColor(-1);
        manualAnvilNameField.setTextColorUneditable(-1);
        manualAnvilNameField.setBordered(false);
        manualAnvilNameField.setMaxLength(AnvilMenu.MAX_NAME_LENGTH);
        manualAnvilNameField.setResponder(value -> {
            if (syncingManualAnvilNameField) {
                return;
            }
            if (menu.setManualAnvilName(value)) {
                PacketDistributor.sendToServer(new ManualAnvilNamePacket(value));
            }
        });
        manualAnvilNameField.setFocused(false);
        widgets.add("manual_anvil_name", manualAnvilNameField);

        encodePatternButton = new EncodePatternButton(this::handleEncodePatternButton);
        encodePatternButton.setMessage(Component.translatable("gui.tooltips.ae2.Encode"));
        widgets.add("wcwtEncodePattern", encodePatternButton);

        clearPatternEncodingButton = new ActionButton(appeng.api.config.ActionItems.S_CLOSE, () -> {
            PacketDistributor.sendToServer(new PatternEncodingOptionPacket(
                    PatternEncodingOptionPacket.ACTION_CLEAR, false));
        });
        clearPatternEncodingButton.setHalfSize(true);
        clearPatternEncodingButton.setDisableBackground(true);
        widgets.add("wcwtPatternClearPattern", clearPatternEncodingButton);

        processingMaterialsMergeButton = new WcwtProcessingMaterialsMergeButton(
                Component.translatable("gui.wcwt.processing_merge.on"),
                Component.translatable("gui.wcwt.processing_merge.desc.on"),
                Component.translatable("gui.wcwt.processing_merge.off"),
                Component.translatable("gui.wcwt.processing_merge.desc.off"),
                btn -> PacketDistributor.sendToServer(new PatternEncodingOptionPacket(
                        PatternEncodingOptionPacket.ACTION_PROCESSING_MERGE_MATERIALS,
                        !menu.isProcessingMaterialsMerge())));
        widgets.add("wcwtPatternMergeMaterials", processingMaterialsMergeButton);

        patternSubstitutionButton = createPatternSubstitutionButton();
        widgets.add("wcwtPatternSubstitutions", patternSubstitutionButton);

        patternFluidSubstitutionButton = createPatternFluidSubstitutionButton();
        widgets.add("wcwtPatternFluidSubstitutions", patternFluidSubstitutionButton);

        manualPatternSubstitutionButton = createManualPatternSubstitutionButton();
        widgets.add("wcwtManualPatternSubstitutions", manualPatternSubstitutionButton);

        manualPatternFluidSubstitutionButton = createManualPatternFluidSubstitutionButton();
        widgets.add("wcwtManualPatternFluidSubstitutions", manualPatternFluidSubstitutionButton);

        cycleProcessingOutputButton = new ActionButton(appeng.api.config.ActionItems.S_CYCLE_PROCESSING_OUTPUT,
                () -> {
                    menu.cycleProcessingOutput();
                    PacketDistributor.sendToServer(new CycleProcessingOutputPacket());
                });
        cycleProcessingOutputButton.setHalfSize(true);
        cycleProcessingOutputButton.setDisableBackground(true);
        widgets.add("processingCycleOutput", cycleProcessingOutputButton);

        // 样板模式 tab 按钮（合成 / 处理 / 锻造台 / 切石机）
        tabCrafting = new TabButton(
                appeng.client.gui.Icon.TAB_CRAFTING,
                Component.translatable("gui.ae2.CraftingPattern"),
                btn -> setPatternEncodingMode(EncodingMode.CRAFTING));
        tabCrafting.setStyle(appeng.client.gui.widgets.TabButton.Style.HORIZONTAL);
        widgets.add("modeTabButton0", tabCrafting);
        // JSON: modeTabButton0 bottom:231（最大）→ 距底最远 → **最顶**的样板按钮
        topModeTabButton = tabCrafting;

        tabProcessing = new TabButton(
                appeng.client.gui.Icon.TAB_PROCESSING,
                Component.translatable("gui.ae2.ProcessingPattern"),
                btn -> setPatternEncodingMode(EncodingMode.PROCESSING));
        tabProcessing.setStyle(appeng.client.gui.widgets.TabButton.Style.HORIZONTAL);
        widgets.add("modeTabButton1", tabProcessing);

        tabSmithing = new TabButton(
                appeng.client.gui.Icon.TAB_SMITHING,
                Component.translatable("gui.ae2.SmithingTablePattern"),
                btn -> setPatternEncodingMode(EncodingMode.SMITHING_TABLE));
        tabSmithing.setStyle(appeng.client.gui.widgets.TabButton.Style.HORIZONTAL);
        widgets.add("modeTabButton2", tabSmithing);

        tabStonecutting = new TabButton(
                appeng.client.gui.Icon.TAB_STONECUTTING,
                Component.translatable("gui.ae2.StonecuttingPattern"),
                btn -> setPatternEncodingMode(EncodingMode.STONECUTTING));
        tabStonecutting.setStyle(appeng.client.gui.widgets.TabButton.Style.HORIZONTAL);
        widgets.add("modeTabButton3", tabStonecutting);

        // 样板倍增按钮
        multiplierButtons = new PatternMultiplierButton[8];
        var multiplierTypes = PatternMultiplier.values();
        for (int i = 0; i < multiplierButtons.length; i++) {
            int index = i;
            multiplierButtons[i] = new PatternMultiplierButton(
                    multiplierTypes[i],
                    btn -> onMultiplierButtonClick(multiplierTypes[index]));
            multiplierButtons[i].visible = !collapsedLayout;
            multiplierButtons[i].active = !collapsedLayout;
            widgets.add("Double_button" + i, multiplierButtons[i]);
        }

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

    private ToggleButton createPatternSubstitutionButton() {
        ToggleButton button = new ToggleButton(
                Icon.S_SUBSTITUTION_ENABLED,
                Icon.S_SUBSTITUTION_DISABLED,
                state -> {
                    PacketDistributor.sendToServer(new PatternEncodingOptionPacket(
                            PatternEncodingOptionPacket.ACTION_SUBSTITUTE, state));
                });
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(
                ButtonToolTips.SubstitutionsOn.text(),
                ButtonToolTips.SubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(
                ButtonToolTips.SubstitutionsOff.text(),
                ButtonToolTips.SubstitutionsDescDisabled.text()));
        return button;
    }

    private ToggleButton createPatternFluidSubstitutionButton() {
        ToggleButton button = new ToggleButton(
                Icon.S_FLUID_SUBSTITUTION_ENABLED,
                Icon.S_FLUID_SUBSTITUTION_DISABLED,
                state -> {
                    PacketDistributor.sendToServer(new PatternEncodingOptionPacket(
                            PatternEncodingOptionPacket.ACTION_FLUID_SUBSTITUTE, state));
                });
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(
                ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(
                ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescDisabled.text()));
        return button;
    }

    private ToggleButton createManualPatternSubstitutionButton() {
        ToggleButton button = new ToggleButton(
                Icon.S_SUBSTITUTION_ENABLED,
                Icon.S_SUBSTITUTION_DISABLED,
                state -> {
                    menu.setManualCraftingItemSubstitution(state);
                    PacketDistributor.sendToServer(new PatternModePacket(
                            PatternModePacket.MODE_MANUAL_ITEM_SUBSTITUTION, state));
                });
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(
                ButtonToolTips.SubstitutionsOn.text(),
                ButtonToolTips.SubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(
                ButtonToolTips.SubstitutionsOff.text(),
                ButtonToolTips.SubstitutionsDescDisabled.text()));
        return button;
    }

    private ToggleButton createManualPatternFluidSubstitutionButton() {
        ToggleButton button = new ToggleButton(
                Icon.S_FLUID_SUBSTITUTION_ENABLED,
                Icon.S_FLUID_SUBSTITUTION_DISABLED,
                state -> {
                    menu.setManualCraftingFluidSubstitution(state);
                    PacketDistributor.sendToServer(new PatternModePacket(
                            PatternModePacket.MODE_MANUAL_FLUID_SUBSTITUTION, state));
                });
        button.setHalfSize(true);
        button.setDisableBackground(true);
        button.setTooltipOn(List.of(
                ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescEnabled.text()));
        button.setTooltipOff(List.of(
                ButtonToolTips.FluidSubstitutions.text(),
                ButtonToolTips.FluidSubstitutionsDescDisabled.text()));
        return button;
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
        clearCraftingGridButton = WidgetLookup.widget(widgets, "clearCraftingGrid");
        clearToPlayerInvButton = WidgetLookup.widget(widgets, "clearToPlayerInv");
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
        initCollapsedProcessingMultiplierButtons();
        updateManualWorkspaceUi();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!WcwtPracticeClient.inRoom() && !onboardingOverlay.isActive()
                && !WcwtClientConfig.hasSeenGuideTopic("practice_intro")) {
            openPracticeGuide();
        }
    }

    private void initCollapsedProcessingMultiplierButtons() {
        if (!collapsedLayout) {
            collapsedMultiplierButtons = null;
            return;
        }
        // Left column: =1, /2, /3, /5; Right column: swap, x2, x3, x5 (EAEP-style, self-contained).
        PatternMultiplier[] types = {
                PatternMultiplier.EQUALS_1,
                PatternMultiplier.DIVIDE_2,
                PatternMultiplier.DIVIDE_3,
                PatternMultiplier.DIVIDE_5,
                PatternMultiplier.SWAP,
                PatternMultiplier.TIMES_2,
                PatternMultiplier.TIMES_3,
                PatternMultiplier.TIMES_5
        };
        collapsedMultiplierButtons = new PatternMultiplierButton[types.length];
        for (int i = 0; i < types.length; i++) {
            var type = types[i];
            var btn = new PatternMultiplierButton(type, 8, 8,
                    b -> PacketDistributor.sendToServer(new PatternMultiplierPacket(type, true)));
            btn.visible = false;
            btn.active = false;
            collapsedMultiplierButtons[i] = btn;
            addRenderableWidget(btn);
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
        if (topModeTabButton != null && topModeTabButton.getWidth() > 0) {
            int tabRight = topModeTabButton.getX() + topModeTabButton.getWidth();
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
        this.patternEncodingMode = previous.patternEncodingMode;
        this.lastSyncedPatternEncodingMode = previous.lastSyncedPatternEncodingMode;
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

        // 这些是轻量运行态，保持每帧与当前 UI/选择同步；槽位重排再走下面的脏检查。
        patternSelectionLockedMode = currentUI == IExtendedUIHost.ExtendedUIType.ADVANCED_CODING
                || currentUI == IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING;
        if (!patternSelectionLockedMode) {
            selectedPatternCacheIndex = -1;
        }
        if (patternSelectionLockedMode && host.getSelectedPatternIndex() >= 0) {
            selectedPatternCacheIndex = host.getSelectedPatternIndex();
        }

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
                || (manualAnvilNameField != null && manualAnvilNameField.isFocused())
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
    
    private void onMultiplierButtonClick(PatternMultiplier type) {
        // 发送样板倍增器数据包到服务端
        PacketDistributor.sendToServer(new PatternMultiplierPacket(
                type,
                WcwtClientConfig.patternMultiplierApplyToEditorProcessing()));
    }

    private void handleEncodePatternButton() {
        if (WcwtPracticeClient.inRoom()) {
            setFocused(null);
            var practice = WcwtPracticeClient.state();
            PacketDistributor.sendToServer(new EncodePatternPacket(patternEncodingMode,
                    providers.settings().uploads(), practice.target(), true));
            return;
        }
        if (PlusPresence.available() && Screen.hasShiftDown()) {
            PlusMappingClient.requestReturnLastPattern();
            if (encodePatternButton != null) {
                encodePatternButton.setFocused(false);
            }
            setFocused(null);
            return;
        }
        String searchKey = ExtendedAePlusUploadCompat.consumeLastProviderSearchKey();
        boolean generatedFallbackSearchKey = false;
        if ((searchKey == null || searchKey.isBlank()) && patternEncodingMode != EncodingMode.PROCESSING) {
            searchKey = "crafting";
            generatedFallbackSearchKey = true;
        }
        String resolvedSearchKey = searchKey == null || searchKey.isBlank()
                ? ""
                : ProviderListView.resolveSearch(searchKey);
        boolean upload = providers.settings().uploads();
        if ((upload || WcwtClientConfig.autoFillPatternProviderSearchWhenUploadDisabled())
                && searchKey != null && !searchKey.isBlank() && !generatedFallbackSearchKey) {
            providers.toolbar().setSearchText(searchKey);
        }
        if (encodePatternButton != null) {
            encodePatternButton.setFocused(false);
        }
        setFocused(null);
        boolean effectiveUpload = com.lhy.wcwt.compat.plus.PlusAutoUploadSettingsClient
                .effectiveUploadEnabled(upload);
        logPatternUploadDebug("client encode send mode={}, uploadEnabled={}, searchKey={}, resolvedSearchKey={}, field={}",
                patternEncodingMode, effectiveUpload, searchKey, resolvedSearchKey, providers.toolbar().searchText());
        var request = new EncodePatternPacket(patternEncodingMode, effectiveUpload, resolvedSearchKey,
                WcwtClientConfig.patternUploadFailFallbackToEditor());
        var connection = minecraft.getConnection();
        if (effectiveUpload && connection != null && connection.hasChannel(EncodePatternPacket.Localized.TYPE)) {
            var matches = localizedProviderMatches(resolvedSearchKey);
            if (!matches.isEmpty()) {
                PacketDistributor.sendToServer(new EncodePatternPacket.Localized(request, matches));
                return;
            }
        }
        PacketDistributor.sendToServer(request);
    }

    private List<Component> localizedProviderMatches(String search) {
        if (search.isBlank() || !PlusPresence.available()) {
            return List.of();
        }
        // Send the original name components so the server can compare them across locales.
        return providers.namesLike(search, EncodePatternPacket.Localized.MAX_PROVIDER_MATCHES);
    }

    private void setPatternEncodingMode(EncodingMode mode) {
        patternEncodingMode = mode;
        lastSyncedPatternEncodingMode = mode;
        menu.setPatternEncodingMode(mode);
        updatePatternEncodingModeButtons();
    }

    private void syncPatternEncodingModeFromMenu() {
        EncodingMode syncedMode = menu.getPatternEncodingMode();
        if (syncedMode != lastSyncedPatternEncodingMode) {
            patternEncodingMode = syncedMode;
            lastSyncedPatternEncodingMode = syncedMode;
            updatePatternEncodingModeButtons();
        }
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

    private void updatePatternEncodingModeButtons() {
        if (tabCrafting != null) {
            tabCrafting.setSelected(patternEncodingMode == EncodingMode.CRAFTING);
        }
        if (tabProcessing != null) {
            tabProcessing.setSelected(patternEncodingMode == EncodingMode.PROCESSING);
        }
        if (tabSmithing != null) {
            tabSmithing.setSelected(patternEncodingMode == EncodingMode.SMITHING_TABLE);
        }
        if (tabStonecutting != null) {
            tabStonecutting.setSelected(patternEncodingMode == EncodingMode.STONECUTTING);
        }
    }

    private void updateManualWorkspaceUi() {
        var mode = menu.getManualWorkspaceMode();

        updateManualWorkspaceButtons(mode);
        updateManualCraftingControls(mode);
        updateManualCraftingSlots(mode == ManualWorkspaceMode.CRAFTING);
        updateManualSmithingSlots(mode == ManualWorkspaceMode.SMITHING);
        updateManualAnvilSlots(mode == ManualWorkspaceMode.ANVIL);
        updateManualStonecutterSlots(mode == ManualWorkspaceMode.STONECUTTER);
        updateManualStonecutterScrollbar(mode == ManualWorkspaceMode.STONECUTTER);
        updateManualAnvilField(mode == ManualWorkspaceMode.ANVIL);
    }

    private void switchManualWorkspaceMode(ManualWorkspaceMode mode) {
        menu.setManualWorkspaceMode(mode);
        updateManualWorkspaceUi();
        PacketDistributor.sendToServer(new ManualWorkspaceModePacket(mode.ordinal()));
    }

    private void updateManualWorkspaceButtons(ManualWorkspaceMode mode) {
        if (collapsedLayout) {
            hideManualCycleButton(manualCraftingButton);
            hideManualCycleButton(manualSmithingButton);
            hideManualCycleButton(manualAnvilButton);
            hideManualCycleButton(manualStonecutterButton);
            positionManualTabButton(manualTabCrafting, "manual_tab_button0", 73, imageHeight - 109);
            positionManualTabButton(manualTabAnvil, "manual_tab_button1", 97, imageHeight - 109);
            positionManualTabButton(manualTabSmithing, "manual_tab_button2", 121, imageHeight - 109);
            positionManualTabButton(manualTabStonecutting, "manual_tab_button3", 145, imageHeight - 109);
            return;
        }

        hideManualCycleButton(manualTabCrafting);
        hideManualCycleButton(manualTabAnvil);
        hideManualCycleButton(manualTabSmithing);
        hideManualCycleButton(manualTabStonecutting);

        var first = mainLayout.widget("manual_mode_button0",
                new ExtendedPanelLayout.Rect(154, imageHeight - 214, 8, 8), imageWidth, imageHeight);
        var second = mainLayout.widget("manual_mode_button1",
                new ExtendedPanelLayout.Rect(154, imageHeight - 214, 8, 8), imageWidth, imageHeight);
        var third = mainLayout.widget("manual_mode_button2",
                new ExtendedPanelLayout.Rect(98, imageHeight - 168, 8, 8), imageWidth, imageHeight);
        var fourth = mainLayout.widget("manual_mode_button3",
                new ExtendedPanelLayout.Rect(119, imageHeight - 162, 8, 8), imageWidth, imageHeight);

        if (manualCraftingButton != null) {
            manualCraftingButton.setX(leftPos + first.left());
            manualCraftingButton.setY(topPos + first.top());
            manualCraftingButton.setWidth(first.width());
            manualCraftingButton.setHeight(first.height());
            manualCraftingButton.visible = mode == ManualWorkspaceMode.CRAFTING;
            manualCraftingButton.active = manualCraftingButton.visible;
        }
        if (manualSmithingButton != null) {
            manualSmithingButton.setX(leftPos + second.left());
            manualSmithingButton.setY(topPos + second.top());
            manualSmithingButton.setWidth(second.width());
            manualSmithingButton.setHeight(second.height());
            manualSmithingButton.visible = mode == ManualWorkspaceMode.SMITHING;
            manualSmithingButton.active = manualSmithingButton.visible;
        }
        if (manualAnvilButton != null) {
            manualAnvilButton.setX(leftPos + third.left());
            manualAnvilButton.setY(topPos + third.top());
            manualAnvilButton.setWidth(third.width());
            manualAnvilButton.setHeight(third.height());
            manualAnvilButton.visible = mode == ManualWorkspaceMode.ANVIL;
            manualAnvilButton.active = manualAnvilButton.visible;
        }
        if (manualStonecutterButton != null) {
            manualStonecutterButton.setX(leftPos + fourth.left());
            manualStonecutterButton.setY(topPos + fourth.top());
            manualStonecutterButton.setWidth(fourth.width());
            manualStonecutterButton.setHeight(fourth.height());
            manualStonecutterButton.visible = mode == ManualWorkspaceMode.STONECUTTER;
            manualStonecutterButton.active = manualStonecutterButton.visible;
        }
    }

    private void hideManualCycleButton(@Nullable AbstractWidget button) {
        if (button != null) {
            button.visible = false;
            button.active = false;
        }
    }

    private void positionManualTabButton(@Nullable ManualModeTabButton button, String widgetId,
                                         int fallbackLeft, int fallbackTop) {
        if (button == null) {
            return;
        }
        var rect = mainLayout.widget(widgetId,
                new ExtendedPanelLayout.Rect(fallbackLeft, fallbackTop, 25, 12), imageWidth, imageHeight);
        button.setX(leftPos + rect.left());
        button.setY(topPos + rect.top());
        button.setWidth(rect.width());
        button.setHeight(rect.height());
        button.visible = true;
        button.active = true;
    }

    private void updateManualCraftingControls(ManualWorkspaceMode mode) {
        var clearGridRect = mainLayout.widget("clearCraftingGrid",
                new ExtendedPanelLayout.Rect(134, imageHeight - 214, 8, 8), imageWidth, imageHeight);
        var clearToPlayerRect = mainLayout.widget("clearToPlayerInv",
                new ExtendedPanelLayout.Rect(144, imageHeight - 214, 8, 8), imageWidth, imageHeight);
        var manualPatternSubstitutionsRect = mainLayout.widget("wcwtManualPatternSubstitutions",
                new ExtendedPanelLayout.Rect(134, imageHeight - 204, 8, 8), imageWidth, imageHeight);
        var manualPatternFluidSubstitutionsRect = mainLayout.widget("wcwtManualPatternFluidSubstitutions",
                new ExtendedPanelLayout.Rect(144, imageHeight - 204, 8, 8), imageWidth, imageHeight);
        var clearGridAnvilRect = mainLayout.widget("manual_clearCraftingGrid_anvil",
                new ExtendedPanelLayout.Rect(78, imageHeight - 168, 8, 8), imageWidth, imageHeight);
        var clearToPlayerAnvilRect = mainLayout.widget("manual_clearToPlayerInv_anvil",
                new ExtendedPanelLayout.Rect(88, imageHeight - 168, 8, 8), imageWidth, imageHeight);
        var clearGridStonecutterRect = mainLayout.widget("manual_clearCraftingGrid_stonecutter",
                new ExtendedPanelLayout.Rect(collapsedLayout ? 104 : 99, imageHeight - (collapsedLayout ? 118 : 162), 8, 8), imageWidth, imageHeight);
        var clearToPlayerStonecutterRect = mainLayout.widget("manual_clearToPlayerInv_stonecutter",
                new ExtendedPanelLayout.Rect(collapsedLayout ? 114 : 109, imageHeight - (collapsedLayout ? 118 : 162), 8, 8), imageWidth, imageHeight);
        var activeClearGridRect = switch (mode) {
            case ANVIL -> clearGridAnvilRect;
            case SMITHING -> collapsedLayout ? clearGridAnvilRect : clearGridRect;
            case STONECUTTER -> clearGridStonecutterRect;
            default -> clearGridRect;
        };
        var activeClearToPlayerRect = switch (mode) {
            case ANVIL -> clearToPlayerAnvilRect;
            case SMITHING -> collapsedLayout ? clearToPlayerAnvilRect : clearToPlayerRect;
            case STONECUTTER -> clearToPlayerStonecutterRect;
            default -> clearToPlayerRect;
        };

        if (clearCraftingGridButton != null) {
            clearCraftingGridButton.setX(leftPos + activeClearGridRect.left());
            clearCraftingGridButton.setY(topPos + activeClearGridRect.top());
            clearCraftingGridButton.visible = true;
            clearCraftingGridButton.active = true;
        }
        if (clearToPlayerInvButton != null) {
            clearToPlayerInvButton.setX(leftPos + activeClearToPlayerRect.left());
            clearToPlayerInvButton.setY(topPos + activeClearToPlayerRect.top());
            clearToPlayerInvButton.visible = true;
            clearToPlayerInvButton.active = true;
        }

        boolean showManualPatternOptions = mode == ManualWorkspaceMode.CRAFTING;
        if (manualPatternSubstitutionButton != null) {
            manualPatternSubstitutionButton.setX(leftPos + manualPatternSubstitutionsRect.left());
            manualPatternSubstitutionButton.setY(topPos + manualPatternSubstitutionsRect.top());
            manualPatternSubstitutionButton.visible = showManualPatternOptions;
            manualPatternSubstitutionButton.active = showManualPatternOptions;
            manualPatternSubstitutionButton.setState(menu.isManualCraftingItemSubstitution());
        }
        if (manualPatternFluidSubstitutionButton != null) {
            manualPatternFluidSubstitutionButton.setX(leftPos + manualPatternFluidSubstitutionsRect.left());
            manualPatternFluidSubstitutionButton.setY(topPos + manualPatternFluidSubstitutionsRect.top());
            manualPatternFluidSubstitutionButton.visible = showManualPatternOptions;
            manualPatternFluidSubstitutionButton.active = showManualPatternOptions;
            manualPatternFluidSubstitutionButton.setState(menu.isManualCraftingFluidSubstitution());
        }
    }

    private void updateManualCraftingSlots(boolean visible) {
        var base = mainLayout.slot("CRAFTING_GRID",
                new ExtendedPanelLayout.Rect(79, imageHeight - 214, 18, 18), imageWidth, imageHeight);
        var result = mainLayout.slot("CRAFTING_RESULT",
                new ExtendedPanelLayout.Rect(149, imageHeight - 196, 18, 18), imageWidth, imageHeight);

        var craftingSlots = menu.getSlots(SlotSemantics.CRAFTING_GRID);
        for (int i = 0; i < craftingSlots.size(); i++) {
            if (visible) {
                showSlot(craftingSlots.get(i), base.left() + (i % 3) * 18, base.top() + (i / 3) * 18);
            } else {
                hideSlot(craftingSlots.get(i));
            }
        }

        for (var slot : menu.getSlots(SlotSemantics.CRAFTING_RESULT)) {
            if (visible) {
                showSlot(slot, result.left(), result.top());
            } else {
                hideSlot(slot);
            }
        }
    }

    private void updateManualSmithingSlots(boolean visible) {
        var template = mainLayout.widget("manual_smithing_template_slot",
                new ExtendedPanelLayout.Rect(79, imageHeight - 194, 18, 18), imageWidth, imageHeight);
        var base = mainLayout.widget("manual_smithing_base_slot",
                new ExtendedPanelLayout.Rect(97, imageHeight - 194, 18, 18), imageWidth, imageHeight);
        var addition = mainLayout.widget("manual_smithing_addition_slot",
                new ExtendedPanelLayout.Rect(115, imageHeight - 194, 18, 18), imageWidth, imageHeight);
        var result = mainLayout.widget("manual_smithing_result_slot",
                new ExtendedPanelLayout.Rect(149, imageHeight - 196, 18, 18), imageWidth, imageHeight);
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE, visible, template.left(),
                template.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE, visible, base.left(), base.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION, visible, addition.left(),
                addition.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_RESULT, visible, result.left(), result.top());
    }

    private void updateManualAnvilSlots(boolean visible) {
        var left = mainLayout.widget("manual_anvil_left_slot",
                new ExtendedPanelLayout.Rect(79, imageHeight - 194, 18, 18), imageWidth, imageHeight);
        var right = mainLayout.widget("manual_anvil_right_slot",
                new ExtendedPanelLayout.Rect(115, imageHeight - 194, 18, 18), imageWidth, imageHeight);
        var result = mainLayout.widget("manual_anvil_result_slot",
                new ExtendedPanelLayout.Rect(149, imageHeight - 196, 18, 18), imageWidth, imageHeight);
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, visible, left.left(), left.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT, visible, right.left(), right.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT, visible, result.left(), result.top());
    }

    private void updateManualStonecutterSlots(boolean visible) {
        int slotBottom = collapsedLayout ? 130 : 174;
        var input = mainLayout.widget("manual_stonecutter_input_slot",
                new ExtendedPanelLayout.Rect(81, imageHeight - slotBottom, 16, 16), imageWidth, imageHeight);
        var result = mainLayout.widget("manual_stonecutter_result_slot",
                new ExtendedPanelLayout.Rect(129, imageHeight - slotBottom, 16, 16), imageWidth, imageHeight);
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, visible, input.left(), input.top());
        updateSingleSemanticSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT, visible, result.left(), result.top());
    }

    private void updateManualStonecutterScrollbar(boolean visible) {
        if (manualStonecutterScrollbar == null) {
            return;
        }
        int rows = visible
                ? (menu.getManualStonecutterRecipes().size() + MANUAL_STONECUTTER_COLS - 1) / MANUAL_STONECUTTER_COLS
                : 0;
        manualStonecutterScrollbar.setRange(0, Math.max(0, rows - MANUAL_STONECUTTER_ROWS), MANUAL_STONECUTTER_ROWS);
        var rect = mainLayout.widget("manual_stonecutter_scrollbar",
                new ExtendedPanelLayout.Rect(155, imageHeight - (collapsedLayout ? 173 : 217), 6, 40),
                imageWidth, imageHeight);
        manualStonecutterScrollbar.setPosition(new Point(rect.left(), rect.top()));
        manualStonecutterScrollbar.setHeight(Math.max(16, rect.height()));
        manualStonecutterScrollbar.setVisible(visible && rows > MANUAL_STONECUTTER_ROWS);
        if (visible) {
            ResourceLocation selectedId = menu.getManualStonecutterRecipeId();
            if (selectedId != null && !selectedId.equals(lastAutoScrolledManualStonecutterRecipeId)) {
                lastAutoScrolledManualStonecutterRecipeId = selectedId;
                var recipes = menu.getManualStonecutterRecipes();
                for (int i = 0; i < recipes.size(); i++) {
                    if (recipes.get(i).id().equals(selectedId)) {
                        int selectedRow = i / MANUAL_STONECUTTER_COLS;
                        int scroll = manualStonecutterScrollbar.getCurrentScroll();
                        if (selectedRow < scroll) {
                            manualStonecutterScrollbar.setCurrentScroll(selectedRow);
                        } else if (selectedRow >= scroll + MANUAL_STONECUTTER_ROWS) {
                            manualStonecutterScrollbar.setCurrentScroll(
                                    Math.min(Math.max(0, rows - MANUAL_STONECUTTER_ROWS),
                                            selectedRow - MANUAL_STONECUTTER_ROWS + 1));
                        }
                        break;
                    }
                }
            } else if (selectedId == null) {
                lastAutoScrolledManualStonecutterRecipeId = null;
            }
        }
    }

    private void updateSingleSemanticSlot(appeng.menu.SlotSemantic semantic, boolean visible, int x, int y) {
        for (var slot : menu.getSlots(semantic)) {
            if (visible) {
                showSlot(slot, x, y);
            } else {
                hideSlot(slot);
            }
        }
    }

    private void updateManualAnvilField(boolean visible) {
        if (manualAnvilNameField == null) {
            return;
        }
        var rect = mainLayout.widget("manual_anvil_name",
                new ExtendedPanelLayout.Rect(78, imageHeight - 213, 88, 12), imageWidth, imageHeight);
        manualAnvilNameField.setX(leftPos + rect.left());
        manualAnvilNameField.setY(topPos + rect.top());
        manualAnvilNameField.setWidth(rect.width());
        manualAnvilNameField.setHeight(rect.height());
        manualAnvilNameField.setVisible(visible);
        manualAnvilNameField.active = visible;
        if (!visible) {
            manualAnvilNameField.setFocused(false);
            if (getFocused() == manualAnvilNameField) {
                setFocused(null);
            }
            return;
        }
        if (!manualAnvilNameField.isFocused()
                && !Objects.equals(manualAnvilNameField.getValue(), menu.getManualAnvilName())) {
            syncingManualAnvilNameField = true;
            try {
                manualAnvilNameField.setValue(menu.getManualAnvilName());
            } finally {
                syncingManualAnvilNameField = false;
            }
        }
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
        if (multiplierButtons != null) {
            for (var btn : multiplierButtons) {
                if (btn != null) {
                    btn.visible = !collapsedLayout;
                    btn.active = !collapsedLayout;
                }
            }
        }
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
        syncPatternEncodingModeFromMenu();
        updateExtendedUIVisibility();
        updatePanelSlotActivity();
        toolkit.update();
        updateManualWorkspaceUi();
        updatePatternEncodingModeButtons();
        updatePatternEncodingSlots();
        updatePatternCacheSlots();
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

    /** 样板缓存区可见槽第一行左上角的 GUI Y（不含 {@link #topPos}）。 */
    private int patternCacheSlotsOriginY() {
        return imageHeight - PATTERN_CACHE_SLOT_BOTTOM + PATTERN_CACHE_SLOT_Y_OFFSET;
    }

    private void updatePatternCacheSlots() {
        var slots = getPatternCacheSlots();
        if (collapsedLayout) {
            if (patternCacheScrollbar != null) {
                patternCacheScrollbar.setVisible(false);
            }
            for (var slot : slots) {
                if (slot instanceof appeng.menu.slot.AppEngSlot appEngSlot) {
                    appEngSlot.setActive(false);
                }
                slot.x = HIDDEN_SLOT_POS.getX();
                slot.y = HIDDEN_SLOT_POS.getY();
            }
            return;
        }
        int totalRows = (slots.size() + PATTERN_CACHE_COLS - 1) / PATTERN_CACHE_COLS;
        int maxScroll = Math.max(0, totalRows - PATTERN_CACHE_VISIBLE_ROWS);
        if (patternCacheScrollbar != null) {
            patternCacheScrollbar.setRange(0, maxScroll, 1);
            patternCacheScrollbar.setVisible(maxScroll > 0);
        }

        int firstSlot = (patternCacheScrollbar != null ? patternCacheScrollbar.getCurrentScroll() : 0)
                * PATTERN_CACHE_COLS;
        int slotY = patternCacheSlotsOriginY();
        int visibleSlots = PATTERN_CACHE_COLS * PATTERN_CACHE_VISIBLE_ROWS;

        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            boolean visible = i >= firstSlot && i < firstSlot + visibleSlots;
            if (slot instanceof appeng.menu.slot.AppEngSlot appEngSlot) {
                appEngSlot.setActive(visible);
            }
            if (visible) {
                int visibleIndex = i - firstSlot;
                slot.x = PATTERN_CACHE_SLOT_X + (visibleIndex % PATTERN_CACHE_COLS) * 18;
                slot.y = slotY + (visibleIndex / PATTERN_CACHE_COLS) * 18;
            } else {
                slot.x = HIDDEN_SLOT_POS.getX();
                slot.y = HIDDEN_SLOT_POS.getY();
            }
        }
    }

    private void updatePatternEncodingSlots() {
        boolean processingVisible = patternEncodingMode == EncodingMode.PROCESSING;
        var processingInputSlots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS);
        var processingOutputSlots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS);
        int maxScroll = Math.max(0, processingInputSlots.size() / 3 - 3);
        if (patternEncodingScrollbar != null) {
            patternEncodingScrollbar.setRange(0, maxScroll, 3);
            patternEncodingScrollbar.setVisible(processingVisible && maxScroll > 0);
        }
        if (stonecuttingPatternScrollbar != null) {
            // Only the stonecutting mode shows the list; computing it in other modes scanned every recipe per frame.
            int rows = patternEncodingMode == EncodingMode.STONECUTTING
                    ? (menu.getStonecuttingRecipes().size() + STONECUTTING_RESULT_COLS - 1) / STONECUTTING_RESULT_COLS
                    : 0;
            stonecuttingPatternScrollbar.setRange(0, Math.max(0, rows - STONECUTTING_RESULT_ROWS), STONECUTTING_RESULT_ROWS);
            var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                    new ExtendedPanelLayout.Rect(185, imageHeight - 213, 18, 18), imageWidth, imageHeight);
            stonecuttingPatternScrollbar.setPosition(new Point(
                    inputBase.left() + PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT + 109,
                    inputBase.top() + PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT + 11));
            stonecuttingPatternScrollbar.setHeight(44);
            stonecuttingPatternScrollbar.setVisible(patternEncodingMode == EncodingMode.STONECUTTING
                    && rows > STONECUTTING_RESULT_ROWS);
        }

        int scroll = processingVisible && patternEncodingScrollbar != null
                ? patternEncodingScrollbar.getCurrentScroll()
                : 0;
        menu.updatePatternPreviewIfInputsChanged(patternEncodingMode);
        updatePatternCraftingSlots(menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID),
                patternEncodingMode == EncodingMode.CRAFTING);
        updatePatternProcessingInputSlots(processingInputSlots, processingVisible, scroll);
        updatePatternEncodingOutputSlots(processingOutputSlots, processingVisible, scroll);
        updatePatternSmithingSlots(patternEncodingMode == EncodingMode.SMITHING_TABLE);
        updatePatternStonecuttingSlot(patternEncodingMode == EncodingMode.STONECUTTING);
        updatePatternEncodingPreviewSlot(menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PREVIEW), processingVisible);
        updateEncodedPatternSlot();
        if (encodePatternButton != null) {
            encodePatternButton.visible = true;
        }
        updatePatternEncodingOptionButtons();
        boolean showCollapsedMultipliers = collapsedLayout && patternEncodingMode == EncodingMode.PROCESSING;
        if (cycleProcessingOutputButton != null) {
            cycleProcessingOutputButton.visible = !showCollapsedMultipliers && menu.canCycleProcessingOutputs();
            var bg = getPatternEncodingBackgroundOrigin();
            cycleProcessingOutputButton.setX(leftPos + bg.left() + 90);
            cycleProcessingOutputButton.setY(topPos + bg.top() + 6);
        }
        if (collapsedMultiplierButtons != null) {
            var outBase = mainLayout.slot("PROCESSING_OUTPUTS",
                    new ExtendedPanelLayout.Rect(277, imageHeight - 170, 16, 16), imageWidth, imageHeight);
            int shiftedOutX = outBase.left() - 4;
            int leftColX = leftPos + shiftedOutX - 11;
            int rightColX = leftPos + shiftedOutX + 18;
            int baseY = topPos + outBase.top() + 4;
            for (int i = 0; i < collapsedMultiplierButtons.length; i++) {
                var btn = collapsedMultiplierButtons[i];
                if (btn == null) {
                    continue;
                }
                int col = i / 4;
                int row = i % 4;
                btn.setX(col == 0 ? leftColX : rightColX);
                btn.setY(baseY + row * 13);
                btn.visible = showCollapsedMultipliers;
                btn.active = showCollapsedMultipliers;
            }
        }
    }

    private void updatePatternEncodingOptionButtons() {
        var bg = getPatternEncodingBackgroundOrigin();
        int buttonX = leftPos + bg.left();
        int buttonY = topPos + bg.top();

        boolean showClear = patternEncodingMode == EncodingMode.CRAFTING
                || patternEncodingMode == EncodingMode.PROCESSING
                || patternEncodingMode == EncodingMode.SMITHING_TABLE;
        if (clearPatternEncodingButton != null) {
            clearPatternEncodingButton.visible = showClear;
            clearPatternEncodingButton.setX(buttonX + switch (patternEncodingMode) {
                case CRAFTING -> 62;
                case PROCESSING -> 71;
                case SMITHING_TABLE -> 6;
                case STONECUTTING -> 0;
            });
            clearPatternEncodingButton.setY(buttonY + switch (patternEncodingMode) {
                case CRAFTING, PROCESSING -> 6;
                case SMITHING_TABLE -> 14;
                case STONECUTTING -> 0;
            });
        }

        if (processingMaterialsMergeButton != null) {
            boolean showMerge = patternEncodingMode == EncodingMode.PROCESSING;
            processingMaterialsMergeButton.visible = showMerge;
            processingMaterialsMergeButton.active = showMerge;
            processingMaterialsMergeButton.setMergeEnabled(menu.isProcessingMaterialsMerge());
            if (showMerge && clearPatternEncodingButton != null && clearPatternEncodingButton.visible) {
                if (collapsedLayout) {
                    processingMaterialsMergeButton.setX(clearPatternEncodingButton.getX());
                    processingMaterialsMergeButton.setY(clearPatternEncodingButton.getY() + 10);
                } else {
                    processingMaterialsMergeButton.setX(clearPatternEncodingButton.getX() + 10);
                    processingMaterialsMergeButton.setY(clearPatternEncodingButton.getY());
                }
            }
        }

        boolean showItemSubstitutions = patternEncodingMode == EncodingMode.CRAFTING
                || patternEncodingMode == EncodingMode.SMITHING_TABLE;
        if (patternSubstitutionButton != null) {
            patternSubstitutionButton.visible = showItemSubstitutions;
            patternSubstitutionButton.active = showItemSubstitutions;
            patternSubstitutionButton.setState(menu.isPatternSubstitute());
            patternSubstitutionButton.setX(buttonX + (patternEncodingMode == EncodingMode.CRAFTING ? 72 : 16));
            patternSubstitutionButton.setY(buttonY + (patternEncodingMode == EncodingMode.CRAFTING ? 6 : 14));
        }

        boolean showFluidSubstitutions = patternEncodingMode == EncodingMode.CRAFTING;
        if (patternFluidSubstitutionButton != null) {
            patternFluidSubstitutionButton.visible = showFluidSubstitutions;
            patternFluidSubstitutionButton.active = showFluidSubstitutions;
            patternFluidSubstitutionButton.setState(menu.isPatternFluidSubstitute());
            patternFluidSubstitutionButton.setX(buttonX + 82);
            patternFluidSubstitutionButton.setY(buttonY + 6);
        }
    }

    private ExtendedPanelLayout.Rect getPatternEncodingBackgroundOrigin() {
        var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(185, imageHeight - 213, 18, 18), imageWidth, imageHeight);
        return new ExtendedPanelLayout.Rect(
                inputBase.left() + PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT,
                inputBase.top() + PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT,
                PATTERN_ENCODING_BG_WIDTH,
                PATTERN_ENCODING_BG_HEIGHT);
    }

    private void updateEncodedPatternSlot() {
        var encodedPatternRect = mainLayout.slot("ENCODED_PATTERN",
                new ExtendedPanelLayout.Rect(308, imageHeight - 197, 16, 16), imageWidth, imageHeight);
        for (Slot slot : menu.getSlots(SlotSemantics.ENCODED_PATTERN)) {
            if (slot instanceof AppEngSlot appEngSlot) {
                appEngSlot.setActive(true);
            }
            slot.x = encodedPatternRect.left();
            slot.y = encodedPatternRect.top();
        }
    }

    private static void logPatternUploadDebug(String message, Object... args) {
        if (DEBUG_PATTERN_UPLOAD) {
            WcwtMod.LOGGER.info("WCWT pattern upload debug: " + message, args);
        }
    }

    private void updatePatternCraftingSlots(List<Slot> slots, boolean visible) {
        var base = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(192, imageHeight - 216, 18, 18), imageWidth, imageHeight);
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            setPatternEncodingSlotActive(slot, visible);
            if (visible) {
                slot.x = base.left() - 9 + (i % 3) * 18;
                slot.y = base.top() + (i / 3) * 18;
            } else {
                hidePatternEncodingSlot(slot);
            }
        }
    }

    private void updatePatternProcessingInputSlots(List<Slot> slots, boolean visible, int scroll) {
        var base = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(192, imageHeight - 216, 18, 18), imageWidth, imageHeight);
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            int effectiveRow = (i / 3) - scroll;
            boolean show = visible && effectiveRow >= 0 && effectiveRow < 3;
            setPatternEncodingSlotActive(slot, show);
            if (show) {
                slot.x = base.left() + (i % 3) * 18;
                slot.y = base.top() + effectiveRow * 18;
            } else {
                hidePatternEncodingSlot(slot);
            }
        }
    }

    private void updatePatternEncodingOutputSlots(List<Slot> slots, boolean visible, int scroll) {
        var base = mainLayout.slot("PROCESSING_OUTPUTS",
                new ExtendedPanelLayout.Rect(270, imageHeight - 216, 18, 18), imageWidth, imageHeight);
        int outputX = collapsedLayout ? base.left() - 4 : base.left();
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            int effectiveRow = i - scroll;
            boolean slotVisible = visible && effectiveRow >= 0 && effectiveRow < 3;
            if (slot instanceof AppEngSlot appEngSlot) {
                appEngSlot.setActive(slotVisible);
            }
            if (slotVisible) {
                slot.x = outputX;
                slot.y = base.top() + effectiveRow * 18;
            } else {
                hidePatternEncodingSlot(slot);
            }
        }
    }

    private void updatePatternSmithingSlots(boolean visible) {
        var slots = List.of(
                menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE),
                menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE),
                menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION));
        var base = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(192, imageHeight - 216, 18, 18), imageWidth, imageHeight);
        int[] xOffsets = { -9, 9, 27 };
        int y = base.top() + 18;
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isEmpty()) {
                continue;
            }
            var slot = slots.get(i).get(0);
            setPatternEncodingSlotActive(slot, visible);
            if (visible) {
                slot.x = base.left() + xOffsets[i];
                slot.y = y;
            } else {
                hidePatternEncodingSlot(slot);
            }
        }
    }

    private void updatePatternStonecuttingSlot(boolean visible) {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT);
        if (slots.isEmpty()) {
            return;
        }
        var base = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(192, imageHeight - 216, 18, 18), imageWidth, imageHeight);
        var slot = slots.get(0);
        setPatternEncodingSlotActive(slot, visible);
        if (visible) {
            slot.x = base.left() - 9;
            slot.y = base.top() + 18;
        } else {
            hidePatternEncodingSlot(slot);
        }
    }

    private void updatePatternEncodingPreviewSlot(List<Slot> slots, boolean processingVisible) {
        if (slots.isEmpty()) {
            return;
        }

        var slot = slots.get(0);
        boolean visible = !processingVisible && patternEncodingMode != EncodingMode.STONECUTTING;
        if (slot instanceof AppEngSlot appEngSlot) {
            appEngSlot.setActive(visible);
        }
        if (visible) {
            var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                    new ExtendedPanelLayout.Rect(192, imageHeight - 216, 18, 18), imageWidth, imageHeight);
            var outputBase = mainLayout.slot("PROCESSING_OUTPUTS",
                    new ExtendedPanelLayout.Rect(277, imageHeight - 216, 18, 18), imageWidth, imageHeight);
            if (patternEncodingMode == EncodingMode.CRAFTING) {
                var craftingResult = mainLayout.widget("pattern_crafting_result_slot",
                        new ExtendedPanelLayout.Rect(275, imageHeight - 195, 18, 18), imageWidth, imageHeight);
                slot.x = craftingResult.left();
                slot.y = craftingResult.top();
            } else {
                slot.x = outputBase.left();
                slot.y = inputBase.top() + 18;
            }
        } else {
            hidePatternEncodingSlot(slot);
        }
    }

    private void setPatternEncodingSlotActive(Slot slot, boolean active) {
        setSlotActive(slot, active);
    }

    private void hidePatternEncodingSlot(Slot slot) {
        hideSlot(slot);
    }

    private void setSlotActive(Slot slot, boolean active) {
        if (slot instanceof AppEngSlot appEngSlot) {
            appEngSlot.setActive(active);
        } else if (slot instanceof WcwtActivatableSlot activatableSlot) {
            activatableSlot.setWcwtActive(active);
        }
    }

    private void hideSlot(Slot slot) {
        setSlotActive(slot, false);
        slot.x = HIDDEN_SLOT_POS.getX();
        slot.y = HIDDEN_SLOT_POS.getY();
    }

    private void showSlot(Slot slot, int x, int y) {
        setSlotActive(slot, true);
        slot.x = x;
        slot.y = y;
    }

    void setPanelSlotsHidden(appeng.menu.SlotSemantic semantic, boolean hidden) {
        setSlotsHidden(semantic, hidden);
        for (var slot : menu.getSlots(semantic)) {
            setSlotActive(slot, !hidden);
            if (hidden) {
                slot.x = HIDDEN_SLOT_POS.getX();
                slot.y = HIDDEN_SLOT_POS.getY();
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
                hideSlot(slot);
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
            showSlot(slot, x, y);
        }
    }

    private void hideToolboxSlots() {
        for (var slot : menu.getSlots(SlotSemantics.TOOLBOX)) {
            hideSlot(slot);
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
            showSlot(slot, x, y);
        }
    }

    private void updateCurioSlots() {
        var slots = getCurioSlots();
        boolean curiosOpen = curiosPanel != null && curiosPanel.isVisible();
        if (!curiosOpen || curiosPanel == null) {
            for (var slot : slots) {
                hideSlot(slot);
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
                showSlot(slot, x, y);
            } else {
                hideSlot(slot);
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
                showSlot(slot, x, y);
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
        int cacheIndex = getPatternCacheSlotIndex(slot);
        boolean selectedCollapsedEdit = collapsedLayout && patternSelectionLockedMode
                && semantic == SlotSemantics.ENCODED_PATTERN && slot.hasItem();
        if (selectedCollapsedEdit
                || (!collapsedLayout && patternSelectionLockedMode && cacheIndex >= 0 && slot.hasItem()
                        && cacheIndex == selectedPatternCacheIndex)) {
            guiGraphics.blit(WCWT_STATES_TEXTURE,
                    slot.x - 1, slot.y - 1,
                    SELECTED_PATTERN_BG_U, SELECTED_PATTERN_BG_V,
                    SELECTED_PATTERN_BG_SIZE, SELECTED_PATTERN_BG_SIZE,
                    256, 256);
        }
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

    private int getPatternCacheSlotIndex(Slot slot) {
        return getPatternCacheSlots().indexOf(slot);
    }

    private List<Slot> getPatternCacheSlots() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
    }

    private List<Slot> getCurioSlots() {
        return menu.getSlots(WcwtSlotSemantics.AE_CURIOS);
    }

    private boolean isMouseOverPatternCache(double mouseX, double mouseY) {
        if (collapsedLayout) {
            return false;
        }
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        int slotY = patternCacheSlotsOriginY();
        return relX >= PATTERN_CACHE_SLOT_X
                && relX < PATTERN_CACHE_SLOT_X + PATTERN_CACHE_COLS * 18 + 12
                && relY >= slotY
                && relY < slotY + PATTERN_CACHE_VISIBLE_ROWS * 18;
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
        renderManualWorkspaceBackground(guiGraphics, offsetX, offsetY);
        renderPatternEncodingBackground(guiGraphics, offsetX, offsetY);
        toolkit.renderBackground(guiGraphics);
    }

    private void renderManualWorkspaceBackground(GuiGraphics guiGraphics, int offsetX, int offsetY) {
        var mode = menu.getManualWorkspaceMode();
        if (mode == ManualWorkspaceMode.CRAFTING) {
            return;
        }
        if (mode == ManualWorkspaceMode.STONECUTTER) {
            var rect = mainLayout.widget("manual_stonecutter_background",
                    new ExtendedPanelLayout.Rect(78, imageHeight - (collapsedLayout ? 174 : 218), 88, 61),
                    imageWidth, imageHeight);
            guiGraphics.blit(WCWT_EXTENDED_CRAFTING_TEXTURE,
                    offsetX + rect.left(), offsetY + rect.top(),
                    0, 118, rect.width(), rect.height(), 256, 256);
            renderManualStonecutterCandidates(guiGraphics, offsetX, offsetY);
            return;
        }

        var rect = mainLayout.widget("manual_workspace_background",
                new ExtendedPanelLayout.Rect(78, imageHeight - 213, 88, 58), imageWidth, imageHeight);
        int srcY = mode == ManualWorkspaceMode.SMITHING ? 0 : 59;
        int renderHeight = Math.min(rect.height(), 58);
        guiGraphics.blit(WCWT_EXTENDED_CRAFTING_TEXTURE,
                offsetX + rect.left(), offsetY + rect.top(),
                0, srcY, rect.width(), renderHeight, 256, 256);
    }

    private void renderManualStonecutterCandidates(GuiGraphics guiGraphics, int offsetX, int offsetY) {
        var recipes = menu.getManualStonecutterRecipes();
        if (recipes.isEmpty()) {
            return;
        }
        int scroll = manualStonecutterScrollbar == null ? 0 : manualStonecutterScrollbar.getCurrentScroll();
        int startIndex = scroll * MANUAL_STONECUTTER_COLS;
        int endIndex = Math.min(recipes.size(), startIndex + MANUAL_STONECUTTER_COLS * MANUAL_STONECUTTER_ROWS);
        ResourceLocation selectedRecipe = menu.getManualStonecutterRecipeId();
        int relMouseX = (int) Math.round(this.minecraft.mouseHandler.xpos()
                * this.minecraft.getWindow().getGuiScaledWidth() / this.minecraft.getWindow().getScreenWidth())
                - leftPos;
        int relMouseY = (int) Math.round(this.minecraft.mouseHandler.ypos()
                * this.minecraft.getWindow().getGuiScaledHeight() / this.minecraft.getWindow().getScreenHeight())
                - topPos;

        var area = getManualStonecutterCandidatesRect();
        for (int i = startIndex; i < endIndex; i++) {
            var bounds = getManualStonecutterCandidateBounds(area, i - startIndex);
            var recipe = recipes.get(i);
            boolean hover = inRect(relMouseX, relMouseY, bounds);
            boolean selected = selectedRecipe != null && selectedRecipe.equals(recipe.id());
            int srcY = STONECUTTING_RESULT_SRC_Y + (selected ? STONECUTTING_RESULT_SLOT_H
                    : hover ? STONECUTTING_RESULT_SLOT_H * 2 : 0);
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE,
                    offsetX + bounds.left(), offsetY + bounds.top(),
                    bounds.width(), bounds.height(),
                    STONECUTTING_RESULT_SRC_X, srcY,
                    STONECUTTING_RESULT_SLOT_W, STONECUTTING_RESULT_SLOT_H,
                    256, 256);

            ItemStack result = recipe.value().getResultItem(menu.getPlayer().registryAccess());
            int itemY = offsetY + bounds.top() + (selected || hover ? 3 : 2);
            guiGraphics.renderItem(result, offsetX + bounds.left() + 1, itemY);
            guiGraphics.renderItemDecorations(font, result, offsetX + bounds.left() + 1, itemY);
        }
    }

    private ExtendedPanelLayout.Rect getManualStonecutterCandidatesRect() {
        return mainLayout.widget("manual_stonecutter_candidates",
                new ExtendedPanelLayout.Rect(79, imageHeight - (collapsedLayout ? 173 : 217), 72, 40),
                imageWidth, imageHeight);
    }

    private ExtendedPanelLayout.Rect getManualStonecutterCandidateBounds(ExtendedPanelLayout.Rect area, int index) {
        int col = index % MANUAL_STONECUTTER_COLS;
        int row = index / MANUAL_STONECUTTER_COLS;
        return new ExtendedPanelLayout.Rect(
                area.left() + col * MANUAL_STONECUTTER_CELL_W,
                area.top() + row * MANUAL_STONECUTTER_CELL_H,
                MANUAL_STONECUTTER_CELL_W,
                MANUAL_STONECUTTER_CELL_H);
    }

    @Nullable
    private RecipeHolder<StonecutterRecipe> getManualStonecutterRecipeAt(int relX, int relY) {
        if (menu.getManualWorkspaceMode() != ManualWorkspaceMode.STONECUTTER) {
            return null;
        }
        var recipes = menu.getManualStonecutterRecipes();
        if (recipes.isEmpty()) {
            return null;
        }
        var area = getManualStonecutterCandidatesRect();
        int scroll = manualStonecutterScrollbar == null ? 0 : manualStonecutterScrollbar.getCurrentScroll();
        int startIndex = scroll * MANUAL_STONECUTTER_COLS;
        int endIndex = Math.min(recipes.size(), startIndex + MANUAL_STONECUTTER_COLS * MANUAL_STONECUTTER_ROWS);
        for (int i = startIndex; i < endIndex; i++) {
            if (inRect(relX, relY, getManualStonecutterCandidateBounds(area, i - startIndex))) {
                return recipes.get(i);
            }
        }
        return null;
    }

    private boolean isMouseOverManualStonecutter(double mouseX, double mouseY) {
        if (menu.getManualWorkspaceMode() != ManualWorkspaceMode.STONECUTTER) {
            return false;
        }
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        var bg = mainLayout.widget("manual_stonecutter_background",
                new ExtendedPanelLayout.Rect(78, imageHeight - (collapsedLayout ? 174 : 218), 88, 61),
                imageWidth, imageHeight);
        return inRect(relX, relY, bg);
    }

    private void renderPatternEncodingBackground(GuiGraphics guiGraphics, int offsetX, int offsetY) {
        var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(185, imageHeight - 213, 18, 18), imageWidth, imageHeight);
        int srcX = patternEncodingMode == EncodingMode.SMITHING_TABLE ? 128 : 0;
        int srcY = switch (patternEncodingMode) {
            case CRAFTING -> 0;
            case PROCESSING -> 70;
            case SMITHING_TABLE -> 70;
            case STONECUTTING -> 140;
        };
        int topCrop = collapsedLayout ? 2 : 0;
        int bgX = offsetX + inputBase.left() + PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT;
        int bgY = offsetY + inputBase.top() + PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT + topCrop;
        int drawH = PATTERN_ENCODING_BG_HEIGHT - topCrop;
        if (collapsedLayout && patternEncodingMode == EncodingMode.PROCESSING) {
            // Shift the processing output column 4px left so two 8x8 multiplier columns fit cleanly on both sides.
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE, bgX, bgY, srcX, srcY + topCrop, 96, drawH, 256, 256);
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE, bgX + 96, bgY, srcX + 100, srcY + topCrop, 18, drawH, 256, 256);
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE, bgX + 114, bgY, srcX + 118, srcY + topCrop, 6, drawH, 256, 256);
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE, bgX + 120, bgY, srcX + 120, srcY + topCrop, 4, drawH, 256, 256);
        } else {
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE,
                    bgX, bgY, srcX, srcY + topCrop, PATTERN_ENCODING_BG_WIDTH, drawH, 256, 256);
        }
        if (patternEncodingMode == EncodingMode.STONECUTTING) {
            renderStonecuttingResults(guiGraphics, offsetX, offsetY, inputBase);
        }
    }

    private void renderStonecuttingResults(GuiGraphics guiGraphics, int offsetX, int offsetY,
                                           ExtendedPanelLayout.Rect inputBase) {
        var recipes = menu.getStonecuttingRecipes();
        int scroll = stonecuttingPatternScrollbar == null ? 0 : stonecuttingPatternScrollbar.getCurrentScroll();
        int startIndex = scroll * STONECUTTING_RESULT_COLS;
        int endIndex = Math.min(recipes.size(), startIndex + STONECUTTING_RESULT_COLS * STONECUTTING_RESULT_ROWS);
        ResourceLocation selectedRecipe = menu.getStonecuttingRecipeId();
        int relMouseX = (int) Math.round(this.minecraft.mouseHandler.xpos()
                * this.minecraft.getWindow().getGuiScaledWidth() / this.minecraft.getWindow().getScreenWidth())
                - leftPos;
        int relMouseY = (int) Math.round(this.minecraft.mouseHandler.ypos()
                * this.minecraft.getWindow().getGuiScaledHeight() / this.minecraft.getWindow().getScreenHeight())
                - topPos;

        for (int i = startIndex; i < endIndex; i++) {
            var bounds = getStonecuttingRecipeBounds(inputBase, i - startIndex);
            var recipe = recipes.get(i);
            boolean hover = inRect(relMouseX, relMouseY, bounds);
            boolean selected = selectedRecipe != null && selectedRecipe.equals(recipe.id());
            int srcY = STONECUTTING_RESULT_SRC_Y + (selected ? STONECUTTING_RESULT_SLOT_H
                    : hover ? STONECUTTING_RESULT_SLOT_H * 2 : 0);
            guiGraphics.blit(AE2_PATTERN_MODES_TEXTURE,
                    offsetX + bounds.left(), offsetY + bounds.top(),
                    STONECUTTING_RESULT_SRC_X, srcY, STONECUTTING_RESULT_SLOT_W, STONECUTTING_RESULT_SLOT_H,
                    256, 256);

            ItemStack result = recipe.value().getResultItem(menu.getPlayer().registryAccess());
            int itemY = offsetY + bounds.top() + (selected || hover ? 3 : 2);
            guiGraphics.renderItem(result, offsetX + bounds.left() + 2, itemY);
            guiGraphics.renderItemDecorations(font, result, offsetX + bounds.left() + 2, itemY);
        }
    }

    private ExtendedPanelLayout.Rect getStonecuttingRecipeBounds(ExtendedPanelLayout.Rect inputBase, int index) {
        int bgLeft = inputBase.left() + PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT;
        int bgTop = inputBase.top() + PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT;
        int col = index % STONECUTTING_RESULT_COLS;
        int row = index / STONECUTTING_RESULT_COLS;
        return new ExtendedPanelLayout.Rect(
                bgLeft + 26 + col * STONECUTTING_RESULT_SLOT_W,
                bgTop + 12 + row * STONECUTTING_RESULT_SLOT_H,
                STONECUTTING_RESULT_SLOT_W,
                STONECUTTING_RESULT_SLOT_H);
    }

    @Nullable
    private RecipeHolder<StonecutterRecipe> getStonecuttingRecipeAt(int relX, int relY) {
        if (patternEncodingMode != EncodingMode.STONECUTTING) {
            return null;
        }

        var recipes = menu.getStonecuttingRecipes();
        if (recipes.isEmpty()) {
            return null;
        }

        var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(185, imageHeight - 213, 18, 18), imageWidth, imageHeight);
        int scroll = stonecuttingPatternScrollbar == null ? 0 : stonecuttingPatternScrollbar.getCurrentScroll();
        int startIndex = scroll * STONECUTTING_RESULT_COLS;
        int endIndex = Math.min(recipes.size(), startIndex + STONECUTTING_RESULT_COLS * STONECUTTING_RESULT_ROWS);
        for (int i = startIndex; i < endIndex; i++) {
            if (inRect(relX, relY, getStonecuttingRecipeBounds(inputBase, i - startIndex))) {
                return recipes.get(i);
            }
        }
        return null;
    }

    @Override
    public void drawFG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        finishRepoSlots(guiGraphics);
        super.drawFG(guiGraphics, offsetX, offsetY, mouseX, mouseY);
        renderManualAnvilCost(guiGraphics);
        providers.render(guiGraphics, mouseX, mouseY);
    }

    private void renderManualAnvilCost(GuiGraphics guiGraphics) {
        if (menu.getManualWorkspaceMode() != ManualWorkspaceMode.ANVIL) {
            return;
        }
        int cost = menu.getManualAnvilCost();
        if (cost <= 0) {
            return;
        }

        boolean hasResult = hasManualAnvilResult();
        boolean mayPickup = mayPickupManualAnvilResult();
        boolean tooExpensive = !hasResult && cost >= ANVIL_TOO_EXPENSIVE_COST
                && (minecraft == null || minecraft.player == null || !minecraft.player.getAbilities().instabuild);
        if (!tooExpensive && !hasResult) {
            return;
        }
        Component text = tooExpensive
                ? Component.translatable("container.repair.expensive")
                : Component.translatable("container.repair.cost", cost);
        int color = (tooExpensive || !mayPickup) ? 0xFF6060 : 0x80FF20;
        var rect = mainLayout.widget("manual_anvil_cost",
                new ExtendedPanelLayout.Rect(79, imageHeight - 194, 0, 0), imageWidth, imageHeight);
        WcwtTextRendering.drawString(guiGraphics, font, text, rect.left(), rect.top(), color, true);
    }

    private boolean hasManualAnvilResult() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT).stream()
                .anyMatch(slot -> !slot.getItem().isEmpty());
    }

    private boolean mayPickupManualAnvilResult() {
        if (minecraft == null || minecraft.player == null) {
            return false;
        }
        return menu.getSlots(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT).stream()
                .anyMatch(slot -> slot.mayPickup(minecraft.player));
    }

    private void dispatchManualWorkspaceResultClick(Slot slot, int mouseButton) {
        InventoryAction action;
        if (hasShiftDown()) {
            action = InventoryAction.CRAFT_SHIFT;
        } else if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_SPACE)) {
            action = InventoryAction.CRAFT_ALL;
        } else {
            action = mouseButton == 1 ? InventoryAction.CRAFT_STACK : InventoryAction.CRAFT_ITEM;
        }
        PacketDistributor.sendToServer(new InventoryActionPacket(action, slot.index, 0));
    }

    @Override
    protected void slotClicked(Slot slot, int slotIdx, int mouseButton, ClickType clickType) {
        if (menu.isManualWorkspaceResultSlot(slot) && (mouseButton == 0 || mouseButton == 1)) {
            dispatchManualWorkspaceResultClick(slot, mouseButton);
            return;
        }
        if (patternSelectionLockedMode) {
            int cacheIndex = getPatternCacheSlotIndex(slot);
            if (cacheIndex >= 0) {
                if (mouseButton == 0 && clickType == ClickType.PICKUP && slot != null && slot.hasItem()) {
                    selectedPatternCacheIndex = cacheIndex;
                    PacketDistributor.sendToServer(new PatternSelectionPacket(cacheIndex));
                }
                return; // 高级编码 UI 打开时锁定缓存槽，禁止拿走/放入样板。
            }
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

        if (button == 0 || button == 1) {
            var manualResultSlot = getSlotAt(mouseX, mouseY);
            if (menu.isManualWorkspaceResultSlot(manualResultSlot)) {
                dispatchManualWorkspaceResultClick(manualResultSlot, button);
                return true;
            }
        }

        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        if (button == 1 && providers.toolbar().rightClicked(mouseX, mouseY)) {
            return true;
        }
        // Select the visible provider slot before the standard container click updates its state.
        if (button == 0 || button == 1) {
            providers.beforeClick(mouseX, mouseY);
        }
        if (button == 0 && handleManualAnvilNameFieldClick(mouseX, mouseY)) {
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
        if (button == 0 && handleStonecuttingRecipeClick(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && handleManualStonecutterRecipeClick(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && providers.quickInsert(getPlayerInventorySlotAt(mouseX, mouseY))) {
            return true;
        }
        if (button == 0 && patternSelectionLockedMode) {
            var cacheSlots = getPatternCacheSlots();
            for (int i = 0; i < cacheSlots.size(); i++) {
                var slot = cacheSlots.get(i);
                if (slot != null && slot.getItem() != null
                        && relX >= slot.x && relX < slot.x + 16
                        && relY >= slot.y && relY < slot.y + 16) {
                    menu.selectPatternForAdvancedCoding(i);
                    selectedPatternCacheIndex = i;
                    PacketDistributor.sendToServer(new PatternSelectionPacket(i));
                    return true;
                }
            }
        }
        
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        return handled;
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

    private boolean handleManualAnvilNameFieldClick(double mouseX, double mouseY) {
        if (manualAnvilNameField == null || !manualAnvilNameField.isVisible()) {
            return false;
        }

        if (!manualAnvilNameField.isMouseOver(mouseX, mouseY)) {
            manualAnvilNameField.setFocused(false);
            if (getFocused() == manualAnvilNameField) {
                setFocused(null);
            }
            return false;
        }

        setFocused(manualAnvilNameField);
        return manualAnvilNameField.mouseClicked(mouseX, mouseY, 0);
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
        if (manualAnvilNameField != null && manualAnvilNameField.isVisible() && manualAnvilNameField.isFocused()) {
            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER
                    || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER
                    || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                manualAnvilNameField.setFocused(false);
                if (getFocused() == manualAnvilNameField) {
                    setFocused(null);
                }
                return true;
            }
            manualAnvilNameField.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (WcwtKeybindings.TOGGLE_FAVORITE_ITEM.matches(keyCode, scanCode) && toggleFavoriteForHoveredRepoSlot()) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean handleStonecuttingRecipeClick(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        var recipe = getStonecuttingRecipeAt(relX, relY);
        if (recipe == null) {
            return false;
        }

        PacketDistributor.sendToServer(new StonecuttingRecipeSelectionPacket(recipe.id()));
        menu.setStonecuttingRecipeId(recipe.id());
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0F));
        return true;
    }

    private boolean handleManualStonecutterRecipeClick(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        var recipe = getManualStonecutterRecipeAt(relX, relY);
        if (recipe == null) {
            return false;
        }

        PacketDistributor.sendToServer(new ManualStonecutterRecipePacket(recipe.id()));
        menu.setManualStonecutterRecipeId(recipe.id());
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0F));
        return true;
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
            case ENCODE_IRON, ENCODE_GOLD -> new Hint("action.encode_upload", widgetRect(encodePatternButton, 2),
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
        if (patternEncodingMode != EncodingMode.PROCESSING) {
            return new Hint("action.processing", widgetRect(tabProcessing, 2));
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
            return new Hint("action.encode", widgetRect(encodePatternButton, 2));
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
                Rect2i tabs = collapsedLayout
                        ? unionWidgets(3, manualTabCrafting, manualTabAnvil, manualTabSmithing, manualTabStonecutting)
                        : unionWidgets(3, manualCraftingButton, manualSmithingButton, manualAnvilButton, manualStonecutterButton);
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        tabs != null ? tabs
                                : new Rect2i(leftPos + 5, topPos + imageHeight - meBottomOffset, 166, collapsedLayout ? 88 : 80));
            }
            case MANUAL_WORKBENCH_SUBS -> {
                Rect2i subs = unionWidgets(3, manualPatternSubstitutionButton, manualPatternFluidSubstitutionButton);
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        subs != null ? subs
                                : new Rect2i(leftPos + 126, topPos + imageHeight - (collapsedLayout ? 132 : 182), 24, 24));
            }
            case MANUAL_BULK_CRAFT -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + 5, topPos + imageHeight - meBottomOffset, 166, collapsedLayout ? 88 : 80),
                    Component.translatable("gui.wcwt.guide.demo.bulk_craft"));
            case PATTERN_ENCODE_TOOLS -> {
                Rect2i tools = unionWidgets(3, clearPatternEncodingButton, processingMaterialsMergeButton,
                        cycleProcessingOutputButton, patternSubstitutionButton, patternFluidSubstitutionButton);
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                        tools != null ? tools
                                : new Rect2i(leftPos + 173, topPos + imageHeight - meBottomOffset, 178, 80));
            }
            case PATTERN_MULTIPLIERS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + 173, topPos + imageHeight - meBottomOffset, 178, 80),
                    Component.translatable("gui.wcwt.guide.demo.multiplier"));
            case PATTERN_ENCODE_BTN -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    widgetRect(encodePatternButton, 3));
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
    private static Rect2i unionWidgets(int pad, net.minecraft.client.gui.components.AbstractWidget... widgetsToUnion) {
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

        ItemStack stonecuttingStack = getStonecuttingResultUnderMouse(mouseX, mouseY);
        if (!stonecuttingStack.isEmpty()) {
            guiGraphics.renderTooltip(font, stonecuttingStack, mouseX, mouseY);
            return;
        }

        ItemStack manualStonecutterStack = getManualStonecutterResultUnderMouse(mouseX, mouseY);
        if (!manualStonecutterStack.isEmpty()) {
            guiGraphics.renderTooltip(font, manualStonecutterStack, mouseX, mouseY);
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

    private ItemStack getStonecuttingResultUnderMouse(int mouseX, int mouseY) {
        var recipe = getStonecuttingRecipeAt(mouseX - leftPos, mouseY - topPos);
        if (recipe == null || Minecraft.getInstance().level == null) {
            return ItemStack.EMPTY;
        }
        return recipe.value().getResultItem(Minecraft.getInstance().level.registryAccess()).copy();
    }

    private ItemStack getManualStonecutterResultUnderMouse(int mouseX, int mouseY) {
        var recipe = getManualStonecutterRecipeAt(mouseX - leftPos, mouseY - topPos);
        if (recipe == null || Minecraft.getInstance().level == null) {
            return ItemStack.EMPTY;
        }
        return recipe.value().getResultItem(Minecraft.getInstance().level.registryAccess()).copy();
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
        if (scrollY != 0 && patternCacheScrollbar != null && patternCacheScrollbar.isVisible()
                && isMouseOverPatternCache(mouseX, mouseY)
                && patternCacheScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            return true;
        }
        if (scrollY != 0 && patternEncodingScrollbar != null && patternEncodingScrollbar.isVisible()
                && isMouseOverPatternEncoding(mouseX, mouseY)
                && patternEncodingScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            return true;
        }
        if (scrollY != 0 && stonecuttingPatternScrollbar != null && stonecuttingPatternScrollbar.isVisible()
                && isMouseOverPatternEncoding(mouseX, mouseY)
                && stonecuttingPatternScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            return true;
        }
        if (scrollY != 0 && manualStonecutterScrollbar != null && manualStonecutterScrollbar.isVisible()
                && isMouseOverManualStonecutter(mouseX, mouseY)
                && manualStonecutterScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            return true;
        }
        if (scrollY != 0 && curiosScrollbar != null && curiosScrollbar.isVisible()
                && isMouseOverCuriosPanel(mouseX, mouseY)
                && curiosScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            panelSlotActivityDirty = true;
            return true;
        }
        if (scrollY != 0 && (providers.scrolled(mouseX, mouseY, scrollY) || toolkit.scrolled(mouseX, mouseY, scrollY))) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean isMouseOverPatternEncoding(double mouseX, double mouseY) {
        var inputBase = mainLayout.slot("PROCESSING_INPUTS",
                new ExtendedPanelLayout.Rect(185, imageHeight - 213, 18, 18), imageWidth, imageHeight);
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        int x = inputBase.left() + PATTERN_ENCODING_BG_X_OFFSET_FROM_INPUT;
        int y = inputBase.top() + PATTERN_ENCODING_BG_Y_OFFSET_FROM_INPUT;
        return relX >= x && relX < x + PATTERN_ENCODING_BG_WIDTH
                && relY >= y && relY < y + PATTERN_ENCODING_BG_HEIGHT;
    }

}
