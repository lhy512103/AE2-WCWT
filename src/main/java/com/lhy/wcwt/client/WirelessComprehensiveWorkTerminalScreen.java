package com.lhy.wcwt.client;

import appeng.client.gui.Icon;
import appeng.client.gui.ICompositeWidget;
import appeng.client.gui.Tooltip;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.ClientDisplaySlot;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.client.gui.me.items.CraftingTermScreen;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.network.ServerboundPacket;
import appeng.client.gui.NumberEntryType;
import appeng.core.network.serverbound.InventoryActionPacket;
import appeng.helpers.InventoryAction;
import appeng.menu.slot.AppEngSlot;
import appeng.client.gui.widgets.ActionButton;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.AECheckbox;
import appeng.client.gui.widgets.TabButton;
import appeng.client.gui.widgets.ToggleButton;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.gui.widgets.NumberEntryWidget;
import appeng.client.Point;
import appeng.core.localization.ButtonToolTips;
import de.mari_023.ae2wtlib.api.AE2wtlibComponents;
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
import com.lhy.wcwt.compat.JecSearchCompat;
import com.lhy.wcwt.compat.jei.WcwtJeiBookmarkKeys;
import com.lhy.wcwt.compat.extendedae.ExtendedAeHighlight;
import com.lhy.wcwt.compat.extendedae.ExtendedAePresence;
import com.lhy.wcwt.compat.plus.PlusMappingClient;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.compat.reflect.WcwtMagnetReflect;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.helpers.WcwtWirelessFeatures;
import com.lhy.wcwt.client.gui.WcwtTextRendering;
import com.lhy.wcwt.client.gui.WcwtGuiItemBatch;
import com.lhy.wcwt.client.gui.WcwtSlotBatch;
import com.lhy.wcwt.client.gui.panels.*;
import com.lhy.wcwt.client.gui.widgets.*;
import com.lhy.wcwt.client.gui.widgets.IconButton;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.EncodePatternPacket;
import com.lhy.wcwt.network.ExtendedUIPacket;
import com.lhy.wcwt.network.ManualAnvilNamePacket;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.lhy.wcwt.network.ManualWorkspaceModePacket;
import com.lhy.wcwt.network.TerminalCollapsePacket;
import com.lhy.wcwt.network.PatternMultiplierPacket;
import com.lhy.wcwt.network.PatternModePacket;
import com.lhy.wcwt.network.PatternManagementActionPacket;
import com.lhy.wcwt.network.PatternManagementUploadSettingPacket;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.lhy.wcwt.network.PatternSelectionPacket;
import com.lhy.wcwt.network.PatternEncodingOptionPacket;
import com.lhy.wcwt.network.StonecuttingRecipeSelectionPacket;
import com.lhy.wcwt.network.ToolkitNetworkToolDepositPacket;
import com.lhy.wcwt.network.ToolkitMemorySlotPacket;
import com.lhy.wcwt.network.CycleProcessingOutputPacket;
import com.lhy.wcwt.network.WirelessSettingsPacket;
import com.lhy.wcwt.network.WcwtPracticePacket;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeStep;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeOverlay.Hint;
import com.lhy.wcwt.util.PatternUploadMetadata;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu.WcwtActivatableSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.fml.ModList;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.network.PacketDistributor;
import appeng.parts.encoding.EncodingMode;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import org.anti_ad.mc.ipn.api.IPNButton;
import org.anti_ad.mc.ipn.api.IPNGuiHint;
import org.anti_ad.mc.ipn.api.IPNIgnore;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.google.common.primitives.Longs;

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
                "com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu$ToolkitSlot",
                "com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu$WcwtCurioSlot",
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
    private static final String EAEP_JEI_RUNTIME_COMPAT =
            "com.extendedae_plus.compat.jei.JeiRuntimeCompat";
    private static final String EAEP_JEI_RUNTIME_PROXY =
            "com.extendedae_plus.integration.jei.JeiRuntimeProxy";

    private static final boolean DEBUG_PERF = Boolean.getBoolean("wcwt.debug.perf");
    private static final boolean DEBUG_SLOT_HIT = Boolean.getBoolean("wcwt.debug.slotHit");
    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");
    private static final int JEI_TOP_NAVIGATION = 28;
    private static final int JEI_BOTTOM_SEARCH = 28;
    private static final int JEI_RESERVED_COLUMNS_PX = 2 * 18 + 12;
    /**
     * 诊断「工具包界面关闭时存取延迟极高」用：每秒聚合一次每帧驱动服务端同步的几个动作的触发次数，
     * 同时打印工具包面板状态，方便对比开/关时哪个动作在每帧翻转。开关：-Dwcwt.debug.frameSync=true
     */
    private static final boolean DEBUG_FRAME_SYNC = Boolean.getBoolean("wcwt.debug.frameSync");
    private static final long PERF_LOG_THRESHOLD_NS = 1_000_000L;
    private static final long PATTERN_PROVIDER_REFRESH_DEBOUNCE_MS = 180L;
    private static final long PATTERN_PROVIDER_SUBSCRIPTION_KEEPALIVE_MS = 3_000L;
    private static final Component PATTERN_MANAGEMENT_ADD_TEXT =
            Component.translatable("gui.wcwt.pattern_management.add_mapping");
    private static final Component PATTERN_MANAGEMENT_RELOAD_TEXT =
            Component.translatable("gui.wcwt.pattern_management.reload_mapping");
    private static final Component PATTERN_MANAGEMENT_DELETE_TEXT =
            Component.translatable("gui.wcwt.pattern_management.delete_mapping");
    private static final Component PATTERN_MANAGEMENT_CANCEL_TEXT =
            Component.translatable("gui.wcwt.pattern_management.cancel");

    // === DEBUG_FRAME_SYNC 计数器（仅诊断用，每秒 flush 一次） ===
    private long frameSyncWindowStartMs;
    private int frameSyncFrames;
    private int frameSyncProviderListRequests;
    private int frameSyncProviderSlotPacketSends;
    private int frameSyncProviderSlotRebuilds;
    private int frameSyncRepoUpdateViews;
    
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
    private ViewCellsToggleButton viewCellsToggleButton;
    private boolean viewCellsVisible = WcwtClientConfig.lastViewCellsPanelVisible();
    private @Nullable ViewCellsVisibilityWidget viewCellsVisibilityWidget;
    private @Nullable Renderable viewCellsOverlayRenderable;
    private @Nullable Renderable toolkitMemoryOverlayRenderable;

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
    private WcwtPracticePacket.State appliedPracticeState;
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
    private @Nullable List<com.lhy.wcwt.network.DriveListPacket.Drive> lastDriveList;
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
    /** 工具包界面滑块：工具按 6 列、9 行分页显示。 */
    private Scrollbar toolkitScrollbar;
    /** 谐振过载编码器面板内的过载条目滑块由面板自身维护，这里只需要终端里的实体槽定位。 */
    /** 样板管理区滑块：按供应器行滚动。 */
    private Scrollbar patternManagementScrollbar;
    private EditBox patternManageSearchField;
    private EditBox patternManageMappingField;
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
    private boolean lastToolkitPanelOpen;
    private boolean lastToolkitInManagementArea;
    private boolean lastToolboxPanelOpen;
    private boolean lastCellUpgradesPanelVisible;
    private int lastCuriosSlotScroll = Integer.MIN_VALUE;
    private int lastToolkitSlotScroll = Integer.MIN_VALUE;
    private int lastManagementToolkitSlotScroll = Integer.MIN_VALUE;
    private boolean patternProviderSlotLayoutDirty = true;
    private boolean lastPatternProviderSlotsInToolkitArea;
    private int lastPatternProviderSlotScroll = Integer.MIN_VALUE;
    private int lastPatternProviderRowCount = -1;
    private int patternManagementLayoutWidth = -1;
    private int patternManagementLayoutHeight = -1;
    private int cachedPatternManagementMaxScroll = -1;
    private int lastPatternManagementScrollbarRange = -1;
    private ExtendedPanelLayout.Rect lastPatternManagementScrollbarRect;
    private final List<PatternProviderListPacket.Entry> patternProviders = new ArrayList<>();
    private List<PatternProviderSearchEntry> sortedPatternProviders;
    private final List<PatternManagementRow> patternManagementRows = new ArrayList<>();
    private final Map<PatternManagementSlotKey, WirelessComprehensiveWorkTerminalMenu.PatternProviderSlot>
            visiblePatternProviderSlots = new HashMap<>();
    private final Set<PatternManagementSlotKey> patternManagementSearchHighlightSlots = new HashSet<>();
    private long selectedPatternProviderId = -1;
    private int selectedPatternProviderSlot = -1;
    private long focusedPatternProviderId = -1;
    private int focusedPatternProviderSlot = -1;
    private long focusedPatternProviderUntilMs;
    private boolean requestedPatternProviders;
    private long lastPatternProviderRefreshRequestMs;
    private long lastPatternProviderSubscriptionRequestMs;
    private String resolvedPatternManagementSearchText = "";
    private List<PatternProviderSlotSyncPacket.Mapping> lastPatternProviderSlotSync = List.of();
    private boolean forcePatternProviderSlotSnapshot;
    private final Inventory playerInventory;
    private final boolean collapsedLayout;
    private @Nullable String pendingInitialPatternManageSearch;
    private @Nullable String pendingInitialPatternManageMapping;
    private final ExtendedPanelLayout mainLayout;
    private final ExtendedPanelLayout managementToolkitLayout = ExtendedPanelLayout.load("wcwt_management_toolkit.json");
    private ExtendedPanelLayout.Rect patternManagementPage =
            new ExtendedPanelLayout.Rect(176, 210, 160, 71);
    private ExtendedPanelLayout.Rect patternManagementScrollbarRect =
            new ExtendedPanelLayout.Rect(343, 210, 12, 71);
    private ExtendedPanelLayout.Rect pinnedRowOverlayRect =
            new ExtendedPanelLayout.Rect(7, 272, 324, 18);
    private ExtendedPanelLayout.Rect managementToolkitBackgroundRect =
            new ExtendedPanelLayout.Rect(176, 210, 162, 72);
    private ExtendedPanelLayout.Rect managementToolkitSlotRect =
            new ExtendedPanelLayout.Rect(177, 211, 16, 16);
    private ExtendedPanelLayout.Rect managementToolkitScrollbarRect =
            new ExtendedPanelLayout.Rect(343, 221, 12, 60);
    private ExtendedPanelLayout.Rect toolkitMemoryButton =
            new ExtendedPanelLayout.Rect(0, 0, 12, 12);
    private ExtendedPanelLayout.Rect managementToolkitMemoryButton =
            new ExtendedPanelLayout.Rect(343, 209, 12, 12);
    private ExtendedPanelLayout.Rect patternManagementAddButton =
            new ExtendedPanelLayout.Rect(291, 185, 30, 11);
    private ExtendedPanelLayout.Rect patternManagementReloadButton =
            new ExtendedPanelLayout.Rect(322, 185, 30, 11);
    private ExtendedPanelLayout.Rect patternManagementDeleteButton =
            new ExtendedPanelLayout.Rect(291, 196, 30, 11);
    private ExtendedPanelLayout.Rect patternManagementCancelButton =
            new ExtendedPanelLayout.Rect(322, 196, 30, 11);
    private ExtendedPanelLayout.Rect patternManagementUploadButton =
            new ExtendedPanelLayout.Rect(285, 2, 14, 15);
    private ExtendedPanelLayout.Rect patternManagementUiButton =
            new ExtendedPanelLayout.Rect(306, 2, 14, 15);
    private ExtendedPanelLayout.Rect patternManagementHighlightButton =
            new ExtendedPanelLayout.Rect(338, 4, 5, 10);
    private ExtendedPanelLayout.Rect patternManagementDisplayModeButton =
            new ExtendedPanelLayout.Rect(175, 194, 12, 12);
    private ExtendedPanelLayout.Rect patternManagementDisplaySlotsButton =
            new ExtendedPanelLayout.Rect(189, 194, 12, 12);
    private ExtendedPanelLayout.Rect patternManagementAutoUploadButton =
            new ExtendedPanelLayout.Rect(203, 194, 12, 12);
    private ExtendedPanelLayout.Rect patternManagementSearchFieldRect =
            new ExtendedPanelLayout.Rect(230, 185, 60, 12);
    private ExtendedPanelLayout.Rect patternManagementMappingFieldRect =
            new ExtendedPanelLayout.Rect(230, 196, 60, 12);
    private ExtendedPanelLayout.Rect patternManagementSearchModeButton =
            new ExtendedPanelLayout.Rect(217, 194, 12, 12);
    private ExtendedPanelLayout.Rect batchItemReplacementButton =
            new ExtendedPanelLayout.Rect(163, 158, 12, 12);
    private ExtendedPanelLayout.Rect batchFluidReplacementButton =
            new ExtendedPanelLayout.Rect(163, 176, 12, 12);
    private PatternManagementDisplayMode patternManagementDisplayMode = PatternManagementDisplayMode.VISIBLE;
    private PatternManagementSearchMode patternManagementSearchMode = PatternManagementSearchMode.IN_OUT;
    private boolean patternManagementShowSlots = true;
    private boolean patternManagementUploadEnabled = true;
    private @Nullable Boolean pendingPatternManagementUploadEnabled;
    private @Nullable PatternManagementDisplayMode pendingPatternManagementDisplayMode;
    private @Nullable Boolean pendingPatternManagementShowSlots;
    private @Nullable PatternManagementSearchMode pendingPatternManagementSearchMode;
    private boolean batchItemSubstitutions;
    private boolean batchFluidSubstitutions;
    private boolean toolkitMemoryMode;

    private static final int PATTERN_CACHE_COLS = 9;
    private static final int PATTERN_CACHE_VISIBLE_ROWS = 2;
    private static final int PATTERN_CACHE_SLOT_X = 176;
    private static final int PATTERN_CACHE_SLOT_BOTTOM = 142;
    /** 相对样板缓存区背景的纵向微调（负数 = 整体上移）；槽位绘制与 {@link #isMouseOverPatternCache} 共用。 */
    private static final int PATTERN_CACHE_SLOT_Y_OFFSET = -1;
    private static final int PATTERN_CACHE_SCROLLBAR_HEIGHT = 34;
    private static final int PATTERN_MANAGEMENT_SLOT_ROW_H = 18;
    private static final int PATTERN_MANAGEMENT_HEADER_ROW_H = 18;
    /** 样板管理列表中，单个供应器每行最多显示的样板槽列数。 */
    private static final int PATTERN_MANAGEMENT_COLS = 9;
    private final WcwtGuiItemBatch patternManagementItemBatch = new WcwtGuiItemBatch();
    private final List<Slot> favoritedRepoSlots = new ArrayList<>();
    private boolean repoSlotsPending;
    private final ItemStack[] patternManagementRowIcons = new ItemStack[PATTERN_MANAGEMENT_COLS];
    private final boolean[] patternManagementBatchedIcons = new boolean[PATTERN_MANAGEMENT_COLS];
    /** 样板槽底图为 {@code wcwt_management.png} 单格 18×18（{@link #PATTERN_MANAGEMENT_SLOT_BG_SIZE}）。 */
    private static final int PATTERN_MANAGEMENT_SLOT_BG_SIZE = 18;
    /** 悬停 / 点击 / 高亮判定区域：16×16，居中落在底图内。 */
    private static final int PATTERN_MANAGEMENT_SLOT_HIT_SIZE = 16;
    /** {@link #PATTERN_MANAGEMENT_SLOT_HIT_SIZE}×{@link #PATTERN_MANAGEMENT_SLOT_HIT_SIZE} 在 {@link #PATTERN_MANAGEMENT_SLOT_BG_SIZE} 槽内的边距。 */
    private static final int PATTERN_MANAGEMENT_SLOT_HIT_INSET =
            (PATTERN_MANAGEMENT_SLOT_BG_SIZE - PATTERN_MANAGEMENT_SLOT_HIT_SIZE) / 2;
    /** 判定区相对「居中」位置整体向左平移的像素（仅 X）。 */
    private static final int PATTERN_MANAGEMENT_SLOT_HIT_X_OFFSET = -1;
    private static final int PATTERN_MANAGEMENT_SLOT_STEP = 18;
    /** 压缩占位槽的槽数量角标缩放系数（字形 8px → 6px，视觉减小 2px）。 */
    private static final float PATTERN_MANAGEMENT_BADGE_SCALE = 6.0F / 8.0F;
    private static final int PATTERN_MANAGEMENT_HEADER_ICON_SIZE = 8;
    private static final int PATTERN_MANAGEMENT_HEADER_Y_OFFSET = 0;
    private static final int PATTERN_MANAGEMENT_SLOT_Y_OFFSET = 0;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_W = 5;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_H = 10;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_SRC_W = 6;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_SRC_H = 11;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_U = 48;
    private static final int PATTERN_MANAGEMENT_HIGHLIGHT_ICON_V = 32;
    private static final int BUTTON_PRESS_OFFSET_Y = 1;
    private static final int TOOLKIT_MEMORY_TOGGLE_OFF_U = 0;
    private static final int TOOLKIT_MEMORY_TOGGLE_ON_U = 16;
    private static final int TOOLKIT_MEMORY_TOGGLE_V = 48;
    private static final int TOOLKIT_MEMORY_TOGGLE_SOURCE_SIZE = 16;
    private static final int ANVIL_TOO_EXPENSIVE_COST = 40;
    private static final long FOCUSED_PATTERN_FLASH_PERIOD_MS = 480L;
    private static final long PATTERN_MANAGEMENT_SEARCH_HIGHLIGHT_PERIOD_MS = 4000L;
    private static final int PATTERN_MANAGEMENT_SEARCH_MATCH_ALPHA = 0xA0;
    private static final int PATTERN_MANAGEMENT_SEARCH_MATCH_BG_ALPHA = 0x3C;
    private static final boolean DEBUG_REPO = Boolean.getBoolean("wcwt.debug.repo");
    private static final int PLAYER_INVENTORY_SLOT_HIT_SIZE = 18;
    private static final float TOOLKIT_MEMORY_GHOST_ALPHA = 0.38F;
    private static final Point HIDDEN_SLOT_POS = new Point(-9999, -9999);
    private static final ResourceLocation CURIOS_INVENTORY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("curios", "textures/gui/curios/inventory.png");
    private static final ResourceLocation EAE_ICONS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("extendedae", "textures/guis/nicons.png");
    private static final ResourceLocation AE2_STATES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");
    private static final ResourceLocation AE2_CHECKBOX_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/checkbox.png");
    private static final ResourceLocation WCWT_GUI_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wireless_comprehensive_work_terminal_gui.png");
    private static final ResourceLocation WCWT_PATTERN_MANAGEMENT_HIDDEN_BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/background1.png");
    private static final ResourceLocation WCWT_EXTENDED_CRAFTING_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_extended_crafting.png");
    private static final ResourceLocation WCWT_MANAGEMENT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_management.png");
    private static final ResourceLocation WCWT_TOOLS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/wcwt/wcwt_tools.png");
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
    private static final int AE2_RADIO_UNCHECKED_U = 28;
    private static final int AE2_RADIO_UNCHECKED_V = 0;
    private static final int AE2_RADIO_UNCHECKED_FOCUS_U = 42;
    private static final int AE2_RADIO_UNCHECKED_FOCUS_V = 0;
    private static final int AE2_RADIO_CHECKED_FOCUS_U = 42;
    private static final int AE2_RADIO_CHECKED_FOCUS_V = 14;
    private static final int AE2_RADIO_SIZE = 14;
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
    private boolean advancedCodingMode = false; // 是否处于高级编码模式
    private boolean patternSelectionLockedMode = false;
    private int selectedPatternCacheIndex = -1;
    private int lastDebugRepoColumns = -1;
    private int lastDebugRepoSlots = -1;
    private int lastDebugRepoVisibleEntries = -1;
    private boolean lastDebugRepoConnected;
    private boolean lastObservedLinkConnected;
    private boolean observedLinkConnectionOnce;
    private @Nullable Slot lastAeNetworkToolkitDoubleClickSlot;
    private long lastAeNetworkToolkitDoubleClickMs;
    private final Set<AEKey> craftableIndicatorKeys = new HashSet<>();
    private ItemStack lastEncodedPatternForUploadSync = ItemStack.EMPTY;
    private @Nullable String lastEncodedPatternUploadSearchText;
    private boolean attemptedRestoreManagementToolkitOpenState;
    private boolean rebuildingFavoriteRepoView;
    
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
        viewCellsToggleButton = addToLeftToolbar(new ViewCellsToggleButton(
                () -> viewCellsVisible,
                btn -> toggleViewCellsPanel()));
        if (isWutHost(menu)) {
            addToLeftToolbar(cycleTerminalButton());
        }
        installViewCellsVisibilityWidget();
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

        refreshPatternManagementLayout();

        patternManagementScrollbar = widgets.addScrollBar("manage_scrollbar", Scrollbar.SMALL);
        patternManagementScrollbar.setHeight(patternManagementPage.height());
        patternManagementScrollbar.setCaptureMouseWheel(false);

        curiosScrollbar = widgets.addScrollBar("curios_scrollbar", Scrollbar.SMALL);
        curiosScrollbar.setHeight(CuriosPanel.DEFAULT_SCROLLBAR_HEIGHT);
        curiosScrollbar.setCaptureMouseWheel(false);

        toolkitScrollbar = widgets.addScrollBar("toolkit_scrollbar", Scrollbar.SMALL);
        toolkitScrollbar.setHeight(ToolkitPanel.DEFAULT_SCROLLBAR_HEIGHT);
        toolkitScrollbar.setCaptureMouseWheel(false);
        syncPatternManagementSettingsFromMenu();
        prewarmKeyTypeSelectionScreenHeight();
        rebuildCraftableIndicatorCache();

        // 以下所有 widgets.add() 必须在构造函数中完成，确保 populateScreen() 在 init() 中运行时
        // compositeWidgets 已有内容，才能被正确定位显示。（AE2 的约定：composite widget 在构造函数注册）
        manualCraftingButton = new IconButton(0, 0, 8, 8,
                32, 48, 32, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.ae2.CraftingTerminal"),
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button0", manualCraftingButton);

        manualSmithingButton = new IconButton(0, 0, 8, 8,
                64, 48, 64, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.smithing"),
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button1", manualSmithingButton);

        manualAnvilButton = new IconButton(0, 0, 8, 8,
                48, 48, 48, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.anvil"),
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button2", manualAnvilButton);

        manualStonecutterButton = new IconButton(0, 0, 8, 8,
                80, 48, 80, 48, 9, 7,
                WCWT_STATES_TEXTURE,
                Component.translatable("gui.wcwt.manual_workspace.stonecutter"),
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING))
                .drawIconOverToolbarBackground()
                .disableHoverPressOffset();
        widgets.add("manual_mode_button3", manualStonecutterButton);

        manualTabCrafting = new ManualModeTabButton(32, 48,
                Component.translatable("gui.ae2.CraftingTerminal"),
                () -> menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING,
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING));
        widgets.add("manual_tab_button0", manualTabCrafting);

        manualTabAnvil = new ManualModeTabButton(48, 48,
                Component.translatable("gui.wcwt.manual_workspace.anvil"),
                () -> menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL,
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL));
        widgets.add("manual_tab_button1", manualTabAnvil);

        manualTabSmithing = new ManualModeTabButton(64, 48,
                Component.translatable("gui.wcwt.manual_workspace.smithing"),
                () -> menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING,
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING));
        widgets.add("manual_tab_button2", manualTabSmithing);

        manualTabStonecutting = new ManualModeTabButton(80, 48,
                Component.translatable("gui.wcwt.manual_workspace.stonecutter"),
                () -> menu.getManualWorkspaceMode() == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER,
                btn -> switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER));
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
        var multiplierTypes = PatternMultiplierButton.MultiplierType.values();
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

        installViewCellsVisibilityWidget();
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
        switchToScreen(new WcwtWirelessTerminalSettingsSubScreen(this));
    }

    private void toggleViewCellsPanel() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        viewCellsVisible = !viewCellsVisible;
        WcwtClientConfig.setLastViewCellsPanelVisible(viewCellsVisible);
        updateViewCellsPanelVisibility();
    }

    private void updateViewCellsPanelVisibility() {
        if (viewCellsVisibilityWidget != null) {
            viewCellsVisibilityWidget.setVisible(viewCellsVisible);
        }
        setSemanticSlotsHidden(SlotSemantics.VIEW_CELL, !viewCellsVisible);
        if (viewCellsToggleButton != null) {
            viewCellsToggleButton.setMessage(Component.translatable(viewCellsVisible
                    ? "gui.wcwt.view_cells.visible"
                    : "gui.wcwt.view_cells.hidden"));
        }
    }

    @SuppressWarnings("unchecked")
    private void installViewCellsVisibilityWidget() {
        var fieldValue = WcwtReflect
                .findDeclaredField(appeng.client.gui.WidgetContainer.class, "compositeWidgets")
                .flatMap(field -> WcwtReflect.readField(widgets, field))
                .orElse(null);
        if (!(fieldValue instanceof Map<?, ?> rawMap)) {
            hideViewCellsToggle();
            return;
        }
        Map<String, ICompositeWidget> compositeWidgets = (Map<String, ICompositeWidget>) rawMap;
        ICompositeWidget viewCells = compositeWidgets.get("viewCells");
        if (viewCells == null) {
            hideViewCellsToggle();
            return;
        }
        if (!(viewCells instanceof ViewCellsVisibilityWidget)) {
            viewCellsVisibilityWidget = new ViewCellsVisibilityWidget(viewCells, () -> viewCellsVisible);
            compositeWidgets.put("viewCells", viewCellsVisibilityWidget);
        } else {
            viewCellsVisibilityWidget = (ViewCellsVisibilityWidget) viewCells;
        }
        moveCompositeWidgetToEnd(compositeWidgets, "viewCells");
    }

    private void hideViewCellsToggle() {
        if (viewCellsToggleButton != null) {
            viewCellsToggleButton.visible = false;
            viewCellsToggleButton.active = false;
        }
    }

    private static void moveCompositeWidgetToEnd(Map<String, ICompositeWidget> widgets, String id) {
        ICompositeWidget widget = widgets.remove(id);
        if (widget != null) {
            widgets.put(id, widget);
        }
    }

    private void installViewCellsOverlayRenderable() {
        if (viewCellsOverlayRenderable != null) {
            renderables.remove(viewCellsOverlayRenderable);
        }
        viewCellsOverlayRenderable = this::renderViewCellsOverlay;
        renderables.add(viewCellsOverlayRenderable);
    }

    private void installToolkitMemoryOverlayRenderable() {
        if (toolkitMemoryOverlayRenderable != null) {
            renderables.remove(toolkitMemoryOverlayRenderable);
        }
        toolkitMemoryOverlayRenderable = this::renderToolkitMemoryOverlay;
        renderables.add(toolkitMemoryOverlayRenderable);
    }

    private void renderViewCellsOverlay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (viewCellsVisibilityWidget == null || !viewCellsVisibilityWidget.isVisible()) {
            return;
        }

        viewCellsVisibilityWidget.drawOverlay(guiGraphics, new Rect2i(leftPos, topPos, imageWidth, imageHeight),
                new Point(mouseX - leftPos, mouseY - topPos));
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(leftPos, topPos, 0);
        try {
            for (Slot slot : menu.getSlots(SlotSemantics.VIEW_CELL)) {
                if (!slot.isActive()) {
                    continue;
                }
                renderSlot(guiGraphics, slot);
                if (isHovering(slot, mouseX, mouseY)) {
                    renderSlotHighlight(guiGraphics, slot, mouseX, mouseY, partialTick);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static class WcwtWirelessTerminalSettingsSubScreen
            extends appeng.client.gui.AESubScreen<WirelessComprehensiveWorkTerminalMenu, WirelessComprehensiveWorkTerminalScreen> {
        private static final int SETTINGS_WIDTH = 200;
        private static final int SETTINGS_PAD_X = 10;
        private static final int SETTINGS_CONTENT_TOP = 25;
        private static final int SETTINGS_ROW_GAP = 2;
        private static final int SETTINGS_SECTION_GAP = 6;
        private static final int SETTINGS_HEADER_H = 12;
        private static final int SETTINGS_BOTTOM_PAD = 8;
        private static final int SETTINGS_CHECK_H = 14;

        private final AECheckbox pickBlock = widgets.addCheckbox("pickBlock",
                Component.translatable("gui.ae2wtlib.pick_block.text"), this::changeVisibility);
        private final AECheckbox craftIfMissing = widgets.addCheckbox("craftIfMissing",
                Component.translatable("gui.ae2wtlib.craft_if_missing.text"), this::save);
        private final AECheckbox restock = widgets.addCheckbox("restock",
                Component.translatable("gui.ae2wtlib.restock.text"), this::save);
        private final AECheckbox magnet = widgets.addCheckbox("magnet",
                Component.translatable("gui.ae2wtlib.magnet.text"), this::save);
        private final AECheckbox pickupToME = widgets.addCheckbox("pickupToME",
                Component.translatable("gui.ae2wtlib.pickup_to_me.text"), this::save);
        private final AECheckbox patternUploadFailFallbackToEditor = widgets.addCheckbox(
                "patternUploadFailFallbackToEditor",
                Component.translatable("wcwt.config.patternUploadFailFallbackToEditor"),
                this::saveClientSettings);
        private final AECheckbox autoFillPatternProviderSearchOnRecipeTransfer = widgets.addCheckbox(
                "autoFillPatternProviderSearchOnRecipeTransfer",
                Component.translatable("wcwt.config.autoFillPatternProviderSearchOnRecipeTransfer"),
                this::saveClientSettings);
        private final AECheckbox patternMultiplierApplyToEditorProcessing = widgets.addCheckbox(
                "patternMultiplierApplyToEditorProcessing",
                Component.translatable("wcwt.config.patternMultiplierApplyToEditorProcessing"),
                this::saveClientSettings);
        private final AECheckbox autoSwitchManualWorkspaceOnRecipeTransfer = widgets.addCheckbox(
                "autoSwitchManualWorkspaceOnRecipeTransfer",
                Component.translatable("wcwt.config.autoSwitchManualWorkspaceOnRecipeTransfer"),
                this::saveClientSettings);
        private final AECheckbox expandToolkitInManagementArea = widgets.addCheckbox(
                "expandToolkitInManagementArea",
                Component.translatable("wcwt.config.expandToolkitInManagementArea"),
                this::saveClientSettings);
        private final AECheckbox showToolkitHotbars = widgets.addCheckbox(
                "showToolkitHotbars",
                Component.translatable("wcwt.config.showToolkitHotbars"),
                this::saveClientSettings);
        private int magnetTitleY = 73;
        private int otherTitleY = 114;

        WcwtWirelessTerminalSettingsSubScreen(WirelessComprehensiveWorkTerminalScreen parent) {
            super(parent, "/screens/wcwt/wireless_terminal_settings.json");
            widgets.add("back", new TabButton(Icon.BACK, getMenu().getHost().getMainMenuIcon().getHoverName(),
                    btn -> returnToParent()));

            ItemStack stack = stack();
            pickBlock.setSelected(stack.getOrDefault(AE2wtlibComponents.PICK_BLOCK, false));
            craftIfMissing.setSelected(stack.getOrDefault(AE2wtlibComponents.CRAFT_IF_MISSING, false));
            craftIfMissing.active = pickBlock.isSelected();
            restock.setSelected(stack.getOrDefault(AE2wtlibComponents.RESTOCK, false));
            magnet.setSelected(readMagnetSetting(stack, "magnet"));
            pickupToME.setSelected(readMagnetSetting(stack, "pickupToME"));
            patternUploadFailFallbackToEditor.setSelected(WcwtClientConfig.patternUploadFailFallbackToEditor());
            autoFillPatternProviderSearchOnRecipeTransfer
                    .setSelected(WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer());
            patternMultiplierApplyToEditorProcessing
                    .setSelected(WcwtClientConfig.patternMultiplierApplyToEditorProcessing());
            autoSwitchManualWorkspaceOnRecipeTransfer
                    .setSelected(WcwtClientConfig.autoSwitchManualWorkspaceOnRecipeTransfer());
            expandToolkitInManagementArea.setSelected(WcwtClientConfig.expandToolkitInManagementArea());
            showToolkitHotbars.setSelected(WcwtClientConfig.showToolkitHotbars());
            refreshMagnetSettingsAvailability(stack);
        }

        private void refreshMagnetSettingsAvailability(ItemStack terminal) {
            boolean hasMagnetCard = !terminal.isEmpty() && WcwtWirelessFeatures.hasMagnetCardInstalled(terminal);
            magnet.active = hasMagnetCard;
            pickupToME.active = hasMagnetCard;
        }

        @Override
        protected void init() {
            resizeToContent();
            super.init();
            layoutSettings(true);
            setSlotsHidden(SlotSemantics.TOOLBOX, true);
            refreshMagnetSettingsAvailability(stack());
        }

        @Override
        public void drawFG(GuiGraphics guiGraphics, int offsetX, int offsetY, int mouseX, int mouseY) {
            int color = getStyle().getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
            guiGraphics.drawString(font, Component.translatable("gui.ae2wtlib.magnet_settings_title"),
                    8, magnetTitleY, color, false);
            guiGraphics.drawString(font, Component.translatable("gui.wcwt.wireless_settings.other_settings_title"),
                    8, otherTitleY, color, false);
        }

        private void resizeToContent() {
            int height = layoutSettings(false);
            imageWidth = SETTINGS_WIDTH;
            imageHeight = height;
            var generated = getStyle().getGeneratedBackground();
            if (generated != null) {
                generated.setWidth(SETTINGS_WIDTH);
                generated.setHeight(height);
            }
        }

        private int layoutSettings(boolean apply) {
            int checkWidth = SETTINGS_WIDTH - SETTINGS_PAD_X * 2;
            int x = (apply ? leftPos : 0) + SETTINGS_PAD_X;
            int y = SETTINGS_CONTENT_TOP;
            y = placeCheckbox(pickBlock, x, y, checkWidth, apply);
            y = placeCheckbox(craftIfMissing, x, y, checkWidth, apply);
            y = placeCheckbox(restock, x, y, checkWidth, apply);
            y += SETTINGS_SECTION_GAP;
            magnetTitleY = y;
            y += SETTINGS_HEADER_H;
            y = placeCheckbox(magnet, x, y, checkWidth, apply);
            y = placeCheckbox(pickupToME, x, y, checkWidth, apply);
            y += SETTINGS_SECTION_GAP;
            otherTitleY = y;
            y += SETTINGS_HEADER_H;
            y = placeCheckbox(patternUploadFailFallbackToEditor, x, y, checkWidth, apply);
            y = placeCheckbox(autoFillPatternProviderSearchOnRecipeTransfer, x, y, checkWidth, apply);
            y = placeCheckbox(patternMultiplierApplyToEditorProcessing, x, y, checkWidth, apply);
            y = placeCheckbox(autoSwitchManualWorkspaceOnRecipeTransfer, x, y, checkWidth, apply);
            y = placeCheckbox(expandToolkitInManagementArea, x, y, checkWidth, apply);
            y = placeCheckbox(showToolkitHotbars, x, y, checkWidth, apply);
            return y + SETTINGS_BOTTOM_PAD;
        }

        private int placeCheckbox(AECheckbox box, int x, int y, int width, boolean apply) {
            int height = checkboxRowHeight(box, width);
            if (apply) {
                box.setX(x);
                box.setY(topPos + y);
                box.setWidth(width);
                box.setHeight(height);
            }
            return y + height + SETTINGS_ROW_GAP;
        }

        private static int checkboxRowHeight(AECheckbox box, int width) {
            int lines = Minecraft.getInstance().font.split(box.getMessage(), Math.max(1, width - 22)).size();
            return lines <= 1 ? SETTINGS_CHECK_H : 2 + lines * 9;
        }

        private ItemStack stack() {
            return getMenu().getMenuHost() == null ? ItemStack.EMPTY : getMenu().getMenuHost().getItemStack();
        }

        private void changeVisibility() {
            craftIfMissing.active = pickBlock.isSelected();
            save();
        }

        private void save() {
            PacketDistributor.sendToServer(new WirelessSettingsPacket(
                    pickBlock.isSelected(), restock.isSelected(), magnet.isSelected(), pickupToME.isSelected(),
                    craftIfMissing.isSelected()));
        }

        private void saveClientSettings() {
            WcwtClientConfig.PATTERN_UPLOAD_FAIL_FALLBACK_TO_EDITOR
                    .set(patternUploadFailFallbackToEditor.isSelected());
            WcwtClientConfig.AUTO_FILL_PATTERN_PROVIDER_SEARCH_ON_RECIPE_TRANSFER
                    .set(autoFillPatternProviderSearchOnRecipeTransfer.isSelected());
            WcwtClientConfig.PATTERN_MULTIPLIER_APPLY_TO_EDITOR_PROCESSING
                    .set(patternMultiplierApplyToEditorProcessing.isSelected());
            WcwtClientConfig.AUTO_SWITCH_MANUAL_WORKSPACE_ON_RECIPE_TRANSFER
                    .set(autoSwitchManualWorkspaceOnRecipeTransfer.isSelected());
            WcwtClientConfig.EXPAND_TOOLKIT_IN_MANAGEMENT_AREA
                    .set(expandToolkitInManagementArea.isSelected());
            WcwtClientConfig.SHOW_TOOLKIT_HOTBARS
                    .set(showToolkitHotbars.isSelected());
            WcwtClientConfig.SPEC.save();
        }

        private static boolean readMagnetSetting(ItemStack stack, String methodName) {
            return WcwtMagnetReflect.readSetting(stack, methodName);
        }
    }

    @Override
    public void init() {
        patternSearchTextCache.clear();
        patternSearchTextsByStack.clear();
        sortedPatternProviders = null;
        patternManagementLayoutWidth = -1;
        lastPatternManagementScrollbarRange = -1;
        lastPatternManagementScrollbarRect = null;
        super.init();
        refreshPatternManagementLayout();
        relayoutPatternManagementTextFields();
        rebuildCraftableIndicatorCache();
        syncRepoRowSize();
        clearCraftingGridButton = resolveWidgetById("clearCraftingGrid");
        clearToPlayerInvButton = resolveWidgetById("clearToPlayerInv");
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
        installViewCellsVisibilityWidget();
        updateViewCellsPanelVisibility();
        installViewCellsOverlayRenderable();
        installToolkitMemoryOverlayRenderable();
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
        PatternMultiplierButton.MultiplierType[] types = {
                PatternMultiplierButton.MultiplierType.EQUALS_1,
                PatternMultiplierButton.MultiplierType.DIVIDE_2,
                PatternMultiplierButton.MultiplierType.DIVIDE_3,
                PatternMultiplierButton.MultiplierType.DIVIDE_5,
                PatternMultiplierButton.MultiplierType.SWAP,
                PatternMultiplierButton.MultiplierType.TIMES_2,
                PatternMultiplierButton.MultiplierType.TIMES_3,
                PatternMultiplierButton.MultiplierType.TIMES_5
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

        if (DEBUG_REPO) {
            logRepoViewState("syncRepoRowSize", columns);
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
            rebuildCraftableIndicatorCache();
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
        if (DEBUG_FRAME_SYNC) {
            frameSyncRepoUpdateViews++;
        }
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

    private void rebuildCraftableIndicatorCache() {
        craftableIndicatorKeys.clear();
        if (!repo.isEnabled()) {
            return;
        }

        for (var entry : repo.getAllEntries()) {
            if (entry.isCraftable()) {
                craftableIndicatorKeys.add(entry.getWhat());
            }
        }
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
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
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
        this.patternProviders.clear();
        this.patternProviders.addAll(previous.patternProviders);
        this.selectedPatternProviderId = previous.selectedPatternProviderId;
        this.selectedPatternProviderSlot = previous.selectedPatternProviderSlot;
        this.patternEncodingMode = previous.patternEncodingMode;
        this.lastSyncedPatternEncodingMode = previous.lastSyncedPatternEncodingMode;
        this.viewCellsVisible = previous.viewCellsVisible;
        this.toolkitMemoryMode = previous.toolkitMemoryMode;
        this.batchItemSubstitutions = previous.batchItemSubstitutions;
        this.batchFluidSubstitutions = previous.batchFluidSubstitutions;
        this.requestedPatternProviders = previous.requestedPatternProviders;
        this.pendingInitialPatternManageSearch = previous.patternManageSearchField != null
                ? previous.patternManageSearchField.getValue()
                : previous.pendingInitialPatternManageSearch;
        this.pendingInitialPatternManageMapping = previous.patternManageMappingField != null
                ? previous.patternManageMappingField.getValue()
                : previous.pendingInitialPatternManageMapping;
        this.resolvedPatternManagementSearchText = previous.resolvedPatternManagementSearchText;
        this.onboardingOriginalCollapsed = previous.onboardingOriginalCollapsed;
        this.onboardingSavedSearch = previous.onboardingSavedSearch;
        this.onboardingSavedMapping = previous.onboardingSavedMapping;
        this.onboardingMappingDemoActive = previous.onboardingMappingDemoActive;
        this.onboardingOverlay.restoreSnapshot(previous.onboardingOverlay.captureSnapshot());
        if (!repoEntries.isEmpty()) {
            this.repo.setEnabled(menu.getLinkStatus().connected());
            this.repo.handleUpdate(true, repoEntries);
            rebuildCraftableIndicatorCache();
        }
        rebuildPatternManagementRows();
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
            patternProviderSlotLayoutDirty = true;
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
        if (lastDriveList != null) {
            drivePanel.setDrives(lastDriveList);
        }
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
        addRelativeOverflowZone(zones, viewCellsVisibilityWidget != null && viewCellsVisibilityWidget.isVisible()
                ? viewCellsVisibilityWidget.getBounds() : null);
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

    private static final class ViewCellsVisibilityWidget implements ICompositeWidget {
        private final ICompositeWidget delegate;
        private final java.util.function.BooleanSupplier visible;

        private ViewCellsVisibilityWidget(ICompositeWidget delegate, java.util.function.BooleanSupplier visible) {
            this.delegate = delegate;
            this.visible = visible;
        }

        @Override
        public boolean isVisible() {
            return visible.getAsBoolean() && delegate.isVisible();
        }

        private void setVisible(boolean ignored) {
        }

        @Override
        public void setPosition(Point position) {
            delegate.setPosition(position);
        }

        @Override
        public void setSize(int width, int height) {
            delegate.setSize(width, height);
        }

        @Override
        public Rect2i getBounds() {
            return isVisible() ? delegate.getBounds() : new Rect2i(0, 0, 0, 0);
        }

        @Override
        public void addExclusionZones(List<Rect2i> exclusionZones, Rect2i screenBounds) {
            if (isVisible()) {
                delegate.addExclusionZones(exclusionZones, screenBounds);
            }
        }

        @Override
        public void populateScreen(java.util.function.Consumer<AbstractWidget> addWidget,
                                   Rect2i bounds,
                                   appeng.client.gui.AEBaseScreen<?> screen) {
            delegate.populateScreen(addWidget, bounds, screen);
        }

        @Override
        public void tick() {
            if (isVisible()) {
                delegate.tick();
            }
        }

        @Override
        public void updateBeforeRender() {
            if (isVisible()) {
                delegate.updateBeforeRender();
            }
        }

        @Override
        public void drawBackgroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        }

        private void drawOverlay(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
            if (isVisible()) {
                delegate.drawBackgroundLayer(guiGraphics, bounds, mouse);
                delegate.drawForegroundLayer(guiGraphics, bounds, mouse);
            }
        }

        @Override
        public void drawForegroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        }

        @Override
        public boolean onMouseDown(Point mousePos, int button) {
            return isVisible() && delegate.onMouseDown(mousePos, button);
        }

        @Override
        public boolean wantsAllMouseDownEvents() {
            return isVisible() && delegate.wantsAllMouseDownEvents();
        }

        @Override
        public boolean onMouseUp(Point mousePos, int button) {
            return isVisible() && delegate.onMouseUp(mousePos, button);
        }

        @Override
        public boolean wantsAllMouseUpEvents() {
            return isVisible() && delegate.wantsAllMouseUpEvents();
        }

        @Override
        public boolean onMouseDrag(Point mousePos, int button) {
            return isVisible() && delegate.onMouseDrag(mousePos, button);
        }

        @Override
        public boolean onMouseWheel(Point mousePos, double delta) {
            return isVisible() && delegate.onMouseWheel(mousePos, delta);
        }

        @Override
        public boolean wantsAllMouseWheelEvents() {
            return isVisible() && delegate.wantsAllMouseWheelEvents();
        }

        @Override
        public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
            return isVisible() ? delegate.getTooltip(mouseX, mouseY) : null;
        }
    }
    
    private void toggleExtendedUI(IExtendedUIHost.ExtendedUIType type) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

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
        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();

        // 这些是轻量运行态，保持每帧与当前 UI/选择同步；槽位重排再走下面的脏检查。
        advancedCodingMode = (currentUI == IExtendedUIHost.ExtendedUIType.ADVANCED_CODING);
        patternSelectionLockedMode = advancedCodingMode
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
        if (favoriteItemsButton != null) {
            favoriteItemsButton.visible = true;
            favoriteItemsButton.active = favoriteItemsButton.visible;
        }
        if (viewCellsToggleButton != null) {
            viewCellsToggleButton.visible = viewCellsVisibilityWidget != null;
            viewCellsToggleButton.active = viewCellsToggleButton.visible;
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
        patternProviderSlotLayoutDirty = true;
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
                || (patternManageSearchField != null && patternManageSearchField.isFocused())
                || (patternManageMappingField != null && patternManageMappingField.isFocused())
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
    
    private void onMultiplierButtonClick(PatternMultiplierButton.MultiplierType type) {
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
                    patternManagementUploadEnabled, practice.target(), true));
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
                : resolveClientProviderSearchText(searchKey);
        if (!resolvedSearchKey.isBlank()) {
            resolvedPatternManagementSearchText = resolvedSearchKey;
        }
        if ((patternManagementUploadEnabled
                || WcwtClientConfig.autoFillPatternProviderSearchWhenUploadDisabled())
                && searchKey != null && !searchKey.isBlank()
                && patternManageSearchField != null && !generatedFallbackSearchKey) {
            patternManageSearchField.setValue(searchKey);
        }
        if (encodePatternButton != null) {
            encodePatternButton.setFocused(false);
        }
        setFocused(null);
        boolean effectiveUpload = com.lhy.wcwt.compat.plus.PlusAutoUploadSettingsClient
                .effectiveUploadEnabled(patternManagementUploadEnabled);
        logPatternUploadDebug("client encode send mode={}, uploadEnabled={}, searchKey={}, resolvedSearchKey={}, field={}, resolvedField={}",
                patternEncodingMode, effectiveUpload, searchKey, resolvedSearchKey,
                currentPatternManagementSearchText(), resolvedPatternManagementSearchText);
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
        return patternProviders.stream()
                .map(entry -> entry.group().name())
                .filter(name -> JecSearchCompat.contains(name.getString(), search))
                .distinct()
                .limit(EncodePatternPacket.Localized.MAX_PROVIDER_MATCHES)
                .toList();
    }

    private String resolveClientProviderSearchText(@Nullable String rawKey) {
        if (rawKey == null) {
            return "";
        }
        String normalized = rawKey.trim();
        if (normalized.isEmpty()) {
            return "";
        }
        if (WcwtPracticeClient.inRoom()) {
            return WcwtPracticeClient.resolveSearch(normalized);
        }
        String resolved = ExtendedAePlusUploadCompat.resolveProviderSearchKey(normalized);
        return resolved == null || resolved.isBlank() ? normalized : resolved.trim();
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

    /**
     * EA+ 风格：将 JEI 当前指向的配料/书签（含配方书签）名称写入 ME 终端搜索框，并同步样板管理搜索框。
     * 快捷键由 {@link ModClientSetup} 在 {@code ScreenEvent.KeyPressed.Pre} 中监听，与 EA+「填充搜索」键位一致。
     */
    public boolean fillProviderSearchFromJeiIngredient() {
        String name = resolveJeiHoveredSearchName();
        if (name == null || name.isBlank()) {
            name = resolveJeiRuntimeHoveredName();
        }
        if (name == null || name.isBlank()) {
            name = resolveLocalHoveredSearchName();
        }
        if (name == null || name.isBlank()) {
            return false;
        }
        applyJeiNameToMeTerminalSearch(name);
        if (WcwtClientConfig.fillSearchHotkeySyncPatternManagement()
                && patternManageSearchField != null) {
            patternManageSearchField.setValue(name);
        }
        return true;
    }

    @Nullable
    private String resolveJeiRuntimeHoveredName() {
        if (!net.neoforged.fml.ModList.get().isLoaded("jei")) {
            return null;
        }
        return JeiHover.get();
    }

    private static final class JeiHover {
        @Nullable
        static String get() {
            return WcwtJeiBookmarkKeys.getHoveredIngredientDisplayName();
        }
    }

    @Nullable
    private String resolveLocalHoveredSearchName() {
        if (hoveredSlot instanceof RepoSlot repoSlot) {
            GridInventoryEntry entry = repoSlot.getEntry();
            if (entry != null && entry.getWhat() != null) {
                String name = entry.getWhat().getDisplayName().getString();
                return name == null || name.isBlank() ? null : name;
            }
        }
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            String name = hoveredSlot.getItem().getHoverName().getString();
            return name == null || name.isBlank() ? null : name;
        }
        return null;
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

    @Nullable
    private String resolveJeiHoveredSearchName() {
        String runtimeClass;
        if (WcwtReflect.findClass("extendedae_plus", EAEP_JEI_RUNTIME_COMPAT).isPresent()
                && WcwtReflect.invokeStatic("extendedae_plus", EAEP_JEI_RUNTIME_COMPAT, "getRuntime").isPresent()) {
            runtimeClass = EAEP_JEI_RUNTIME_COMPAT;
        } else if (WcwtReflect.findClass("extendedae_plus", EAEP_JEI_RUNTIME_PROXY).isPresent()
                && WcwtReflect.invokeStatic("extendedae_plus", EAEP_JEI_RUNTIME_PROXY, "get").isPresent()) {
            runtimeClass = EAEP_JEI_RUNTIME_PROXY;
        } else {
            return null;
        }
        String fromIngredient = WcwtReflect
                .invokeStatic("extendedae_plus", runtimeClass, "getIngredientUnderMouse")
                .flatMap(value -> Optional.ofNullable(unwrapOptional(value)))
                .flatMap(ingredient -> WcwtReflect.invokeStatic("extendedae_plus", runtimeClass,
                        "getTypedIngredientDisplayName", new Class<?>[]{Object.class}, ingredient))
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(text -> !text.isBlank())
                .orElse(null);
        if (fromIngredient != null) {
            return fromIngredient;
        }
        return WcwtReflect
                .invokeStatic("extendedae_plus", runtimeClass, "getRecipeBookmarkUnderMouse")
                .flatMap(value -> Optional.ofNullable(unwrapOptional(value)))
                .map(this::searchNameFromRecipeBookmark)
                .filter(name -> !name.isBlank())
                .orElse(null);
    }

    @Nullable
    private static Object unwrapOptional(@Nullable Object value) {
        return value instanceof Optional<?> optional ? optional.orElse(null) : null;
    }

    @Nullable
    private String searchNameFromRecipeBookmark(Object recipeBookmark) {
        try {
            Object holderOpt = WcwtReflect.findMethod(recipeBookmark.getClass(), "getRecipe")
                    .flatMap(method -> WcwtReflect.invoke(recipeBookmark, method))
                    .orElse(null);
            Object recipeBase = null;
            if (holderOpt instanceof Optional<?> ho && ho.isPresent()) {
                Object holder = ho.get();
                recipeBase = holder;
                Object value = WcwtReflect.findMethod(holder.getClass(), "value")
                        .flatMap(method -> WcwtReflect.invoke(holder, method))
                        .orElse(null);
                if (value instanceof Recipe<?> r) {
                    recipeBase = r;
                }
            }
            if (recipeBase instanceof Recipe<?> recipe) {
                String mapped = ExtendedAePlusUploadCompat.mapRecipeTypeToSearchKey(recipe);
                if (mapped != null && !mapped.isBlank()) {
                    return mapped;
                }
            }
            String derived = ExtendedAePlusUploadCompat.deriveSearchKeyFromUnknownRecipe(recipeBookmark);
            if (derived != null && !derived.isBlank()) {
                return derived;
            }
        } catch (Throwable ignored) {
        }
        return recipeBookmarkFallbackHoverName(recipeBookmark);
    }

    @Nullable
    private static String recipeBookmarkFallbackHoverName(Object recipeBookmark) {
        try {
            Object holderOpt = WcwtReflect.findMethod(recipeBookmark.getClass(), "getRecipe")
                    .flatMap(method -> WcwtReflect.invoke(recipeBookmark, method))
                    .orElse(null);
            if (!(holderOpt instanceof Optional<?> ho) || ho.isEmpty()) {
                return null;
            }
            Object holder = ho.get();
            Recipe<?> recipe = null;
            if (holder instanceof RecipeHolder<?> rh) {
                recipe = rh.value();
            } else if (holder instanceof Recipe<?> r) {
                recipe = r;
            }
            if (recipe == null) {
                return null;
            }
            var mc = Minecraft.getInstance();
            var level = mc.level;
            if (level == null) {
                return null;
            }
            var stack = recipe.getResultItem(level.registryAccess());
            if (!stack.isEmpty()) {
                return stack.getHoverName().getString();
            }
        } catch (Throwable ignored) {
        }
        return null;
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
        updateManualCraftingSlots(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING);
        updateManualSmithingSlots(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING);
        updateManualAnvilSlots(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL);
        updateManualStonecutterSlots(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER);
        updateManualStonecutterScrollbar(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER);
        updateManualAnvilField(mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL);
    }

    private void switchManualWorkspaceMode(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode mode) {
        menu.setManualWorkspaceMode(mode);
        updateManualWorkspaceUi();
        PacketDistributor.sendToServer(new ManualWorkspaceModePacket(mode.ordinal()));
    }

    private void updateManualWorkspaceButtons(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode mode) {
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
            manualCraftingButton.visible = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING;
            manualCraftingButton.active = manualCraftingButton.visible;
        }
        if (manualSmithingButton != null) {
            manualSmithingButton.setX(leftPos + second.left());
            manualSmithingButton.setY(topPos + second.top());
            manualSmithingButton.setWidth(second.width());
            manualSmithingButton.setHeight(second.height());
            manualSmithingButton.visible = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING;
            manualSmithingButton.active = manualSmithingButton.visible;
        }
        if (manualAnvilButton != null) {
            manualAnvilButton.setX(leftPos + third.left());
            manualAnvilButton.setY(topPos + third.top());
            manualAnvilButton.setWidth(third.width());
            manualAnvilButton.setHeight(third.height());
            manualAnvilButton.visible = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL;
            manualAnvilButton.active = manualAnvilButton.visible;
        }
        if (manualStonecutterButton != null) {
            manualStonecutterButton.setX(leftPos + fourth.left());
            manualStonecutterButton.setY(topPos + fourth.top());
            manualStonecutterButton.setWidth(fourth.width());
            manualStonecutterButton.setHeight(fourth.height());
            manualStonecutterButton.visible = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER;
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

    private void updateManualCraftingControls(WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode mode) {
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

        boolean showManualPatternOptions = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING;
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

    private static final class TransparentEditBox extends EditBox {
        private TransparentEditBox(net.minecraft.client.gui.Font font, int x, int y, int width, int height,
                                   Component message) {
            super(font, x, y, width, height, message);
            setBordered(false);
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            if (isVisible()) {
                super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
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
        var deferredProviderList = menu.takeDeferredClientPatternProviderList();
        if (deferredProviderList != null) {
            updatePatternProviders(deferredProviderList.entries(), deferredProviderList.resolvedSearchText());
        }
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
        if (DEBUG_FRAME_SYNC) {
            recordFrameSyncTick();
        }
        WcwtFavorites.ensureLoaded();
        refreshRepoViewAfterTransientReconnect();
        restoreManagementToolkitOpenStateIfNeeded();
        boolean syncedPatternManagementUploadEnabled = menu.isPatternManagementUploadEnabled();
        var syncedPatternManagementDisplayMode = patternManagementDisplayModeFromOrdinal(menu.getPatternManagementDisplayMode());
        boolean syncedPatternManagementShowSlots = menu.isPatternManagementShowSlots();
        var syncedPatternManagementSearchMode = patternManagementSearchModeFromOrdinal(menu.getPatternManagementSearchMode());
        var previousPatternManagementDisplayMode = patternManagementDisplayMode;
        boolean previousPatternManagementShowSlots = patternManagementShowSlots;
        var previousPatternManagementSearchMode = patternManagementSearchMode;
        if (pendingPatternManagementDisplayMode != null) {
            if (pendingPatternManagementDisplayMode == syncedPatternManagementDisplayMode) {
                pendingPatternManagementDisplayMode = null;
                patternManagementDisplayMode = syncedPatternManagementDisplayMode;
            } else {
                patternManagementDisplayMode = pendingPatternManagementDisplayMode;
            }
        } else {
            patternManagementDisplayMode = syncedPatternManagementDisplayMode;
        }
        if (pendingPatternManagementShowSlots != null) {
            if (pendingPatternManagementShowSlots == syncedPatternManagementShowSlots) {
                pendingPatternManagementShowSlots = null;
                patternManagementShowSlots = syncedPatternManagementShowSlots;
            } else {
                patternManagementShowSlots = pendingPatternManagementShowSlots;
            }
        } else {
            patternManagementShowSlots = syncedPatternManagementShowSlots;
        }
        if (pendingPatternManagementSearchMode != null) {
            if (pendingPatternManagementSearchMode == syncedPatternManagementSearchMode) {
                pendingPatternManagementSearchMode = null;
                patternManagementSearchMode = syncedPatternManagementSearchMode;
            } else {
                patternManagementSearchMode = pendingPatternManagementSearchMode;
            }
        } else {
            patternManagementSearchMode = syncedPatternManagementSearchMode;
        }
        if (pendingPatternManagementUploadEnabled != null) {
            if (pendingPatternManagementUploadEnabled == syncedPatternManagementUploadEnabled) {
                pendingPatternManagementUploadEnabled = null;
                patternManagementUploadEnabled = syncedPatternManagementUploadEnabled;
            } else {
                patternManagementUploadEnabled = pendingPatternManagementUploadEnabled;
            }
        } else {
            patternManagementUploadEnabled = syncedPatternManagementUploadEnabled;
        }
        if (previousPatternManagementDisplayMode != patternManagementDisplayMode
                || previousPatternManagementShowSlots != patternManagementShowSlots
                || previousPatternManagementSearchMode != patternManagementSearchMode) {
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
        }
        if (magnetCardMenuButton != null && firstFrameOfTick) {
            // Reads the upgrade inventory off the item, so once per tick rather than once per frame.
            var host = menu.getMenuHost();
            boolean hasMagnet = host != null && WcwtWirelessFeatures.hasMagnetCardInstalled(host.getItemStack());
            magnetCardMenuButton.visible = hasMagnet;
            magnetCardMenuButton.active = hasMagnet;
        }
        updateKeyTypeFilterButtons();
        syncPatternEncodingModeFromMenu();
        requestPatternProvidersIfNeeded();
        updateExtendedUIVisibility();
        updatePanelSlotActivity();
        updateManualWorkspaceUi();
        updatePatternEncodingModeButtons();
        updatePatternEncodingSlots();
        syncPatternManagementSearchFromEncodedPatternSlot();
        String transferredSearch = menu.takeTransferredProviderSearchKey();
        if (WcwtPracticeClient.inRoom()) {
            syncPracticeSearch();
        } else if (patternManageSearchField != null && transferredSearch != null
                && WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer()
                && (patternManagementUploadEnabled || WcwtClientConfig.autoFillPatternProviderSearchWhenUploadDisabled())) {
            patternManageSearchField.setValue(transferredSearch);
        }
        updatePatternCacheSlots();
        updatePatternManagement();
        updatePatternProviderSlots();
        if (DEBUG_REPO) {
            logRepoViewState("updateBeforeRender", -1);
        }
    }

    private void refreshRepoViewAfterTransientReconnect() {
        boolean connected = menu.getLinkStatus().connected();
        if (!observedLinkConnectionOnce) {
            observedLinkConnectionOnce = true;
            lastObservedLinkConnected = connected;
            if (DEBUG_REPO) {
                WcwtMod.LOGGER.info(
                        "WCWT repo debug: link init connected={} linkStatus={}",
                        connected,
                        menu.getLinkStatus());
            }
            return;
        }
        if (DEBUG_REPO && lastObservedLinkConnected != connected) {
            WcwtMod.LOGGER.info(
                    "WCWT repo debug: link transition prevConnected={} connected={} linkStatus={}",
                    lastObservedLinkConnected,
                    connected,
                    menu.getLinkStatus());
            logRepoViewState("linkTransitionBeforeRefresh", -1);
        }
        if (!lastObservedLinkConnected && connected) {
            repo.updateView();
            if (DEBUG_REPO) {
                logRepoViewState("transientReconnectRepoRefresh", -1);
            }
        }
        lastObservedLinkConnected = connected;
    }

    private void syncPatternManagementSettingsFromMenu() {
        patternManagementDisplayMode = patternManagementDisplayModeFromOrdinal(menu.getPatternManagementDisplayMode());
        patternManagementShowSlots = menu.isPatternManagementShowSlots();
        patternManagementUploadEnabled = menu.isPatternManagementUploadEnabled();
        patternManagementSearchMode = patternManagementSearchModeFromOrdinal(menu.getPatternManagementSearchMode());
        pendingPatternManagementDisplayMode = null;
        pendingPatternManagementShowSlots = null;
        pendingPatternManagementUploadEnabled = null;
        pendingPatternManagementSearchMode = null;
    }

    private void sendPatternManagementSettings() {
        pendingPatternManagementDisplayMode = patternManagementDisplayMode;
        pendingPatternManagementShowSlots = patternManagementShowSlots;
        pendingPatternManagementUploadEnabled = patternManagementUploadEnabled;
        pendingPatternManagementSearchMode = patternManagementSearchMode;
        PacketDistributor.sendToServer(new PatternManagementUploadSettingPacket(
                patternManagementUploadEnabled,
                patternManagementDisplayMode.ordinal(),
                patternManagementShowSlots,
                patternManagementSearchMode.ordinal()));
    }

    private static PatternManagementDisplayMode patternManagementDisplayModeFromOrdinal(int ordinal) {
        var values = PatternManagementDisplayMode.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : PatternManagementDisplayMode.VISIBLE;
    }

    private static PatternManagementSearchMode patternManagementSearchModeFromOrdinal(int ordinal) {
        var values = PatternManagementSearchMode.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : PatternManagementSearchMode.IN_OUT;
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

    private void requestPatternProvidersIfNeeded() {
        if (!requestedPatternProviders) {
            requestedPatternProviders = true;
            lastPatternProviderRefreshRequestMs = System.currentTimeMillis();
            lastPatternProviderSubscriptionRequestMs = lastPatternProviderRefreshRequestMs;
            requestPatternProviderList(true);
        }
    }

    private void recordFrameSyncTick() {
        long now = System.currentTimeMillis();
        frameSyncFrames++;
        if (frameSyncWindowStartMs == 0L) {
            frameSyncWindowStartMs = now;
            return;
        }
        if (now - frameSyncWindowStartMs < 1_000L) {
            return;
        }
        boolean toolkitPanelOpen = toolkitPanel != null && toolkitPanel.isVisible();
        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();
        WcwtMod.LOGGER.info(
                "WCWT frameSync(1s): frames={}, providerListRequests={}, providerSlotPacketSends={}, providerSlotRebuilds={}, repoUpdateViews={}, toolkitPanelOpen={}, toolkitInManagementArea={}, patternManagementActive={}, providers={}, mgmtRows={}",
                frameSyncFrames,
                frameSyncProviderListRequests,
                frameSyncProviderSlotPacketSends,
                frameSyncProviderSlotRebuilds,
                frameSyncRepoUpdateViews,
                toolkitPanelOpen,
                toolkitInManagementArea,
                isPatternManagementActive(),
                patternProviders.size(),
                patternManagementRows.size());
        frameSyncWindowStartMs = now;
        frameSyncFrames = 0;
        frameSyncProviderListRequests = 0;
        frameSyncProviderSlotPacketSends = 0;
        frameSyncProviderSlotRebuilds = 0;
        frameSyncRepoUpdateViews = 0;
    }

    private void refreshPatternProviders() {
        long now = System.currentTimeMillis();
        if (now - lastPatternProviderRefreshRequestMs < PATTERN_PROVIDER_REFRESH_DEBOUNCE_MS) {
            return;
        }
        boolean forceSnapshot = !requestedPatternProviders;
        requestedPatternProviders = true;
        lastPatternProviderRefreshRequestMs = now;
        lastPatternProviderSubscriptionRequestMs = now;
        requestPatternProviderList(forceSnapshot);
    }

    private void keepPatternProviderSubscriptionAlive() {
        if (!requestedPatternProviders || !isPatternManagementActive()) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastPatternProviderSubscriptionRequestMs < PATTERN_PROVIDER_SUBSCRIPTION_KEEPALIVE_MS) {
            return;
        }

        lastPatternProviderSubscriptionRequestMs = now;
        requestPatternProviderList(false);
    }

    private void onPatternManagementSearchChanged() {
        resolvedPatternManagementSearchTextForRequest();
        rebuildPatternManagementRows();
        patternProviderSlotLayoutDirty = true;
        refreshPatternProviders();
    }

    private void requestPatternProviderList(boolean forceSnapshot) {
        if (DEBUG_FRAME_SYNC) {
            frameSyncProviderListRequests++;
        }
        String previousSearch = resolvedPatternManagementSearchText;
        String resolvedSearch = resolvedPatternManagementSearchTextForRequest();
        var connection = Minecraft.getInstance().getConnection();
        if (!resolvedSearch.equals(previousSearch)) {
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
        }
        if (!forceSnapshot && connection != null && connection.hasChannel(PatternProviderListPacket.Refresh.TYPE)) {
            PacketDistributor.sendToServer(new PatternProviderListPacket.Refresh(menu.containerId));
        } else {
            PacketDistributor.sendToServer(new PatternProviderListPacket.Request(true, resolvedSearch));
        }
    }

    private String currentPatternManagementSearchText() {
        return patternManageSearchField != null ? patternManageSearchField.getValue() : "";
    }

    private String resolvedPatternManagementSearchTextForRequest() {
        String resolved = resolveClientProviderSearchText(currentPatternManagementSearchText());
        resolvedPatternManagementSearchText = resolved;
        return resolved;
    }

    public void updateDriveList(List<com.lhy.wcwt.network.DriveListPacket.Drive> drives) {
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
        switchToScreen(new com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen(this, pos, priority, value -> {
            if (lastDriveList != null) {
                var updated = new ArrayList<com.lhy.wcwt.network.DriveListPacket.Drive>(lastDriveList.size());
                for (var drive : lastDriveList) {
                    if (drive.pos() == pos) {
                        updated.add(new com.lhy.wcwt.network.DriveListPacket.Drive(
                                drive.pos(), drive.name(), drive.dimension(), value,
                                drive.ecoDrive(), drive.blockIcon(), drive.cells()));
                    } else {
                        updated.add(drive);
                    }
                }
                updateDriveList(updated);
            }
        }));
    }

    public void updatePatternProviders(List<PatternProviderListPacket.Entry> entries, String resolvedSearchText) {
        long startNs = DEBUG_PERF ? System.nanoTime() : 0L;
        patternProviders.clear();
        patternProviders.addAll(entries);
        sortedPatternProviders = null;
        patternSearchTextsByStack.clear();
        String incomingResolvedSearchText = resolvedSearchText == null ? "" : resolvedSearchText.trim();
        if (WcwtPracticeClient.inRoom()) {
            resolvedPatternManagementSearchText = resolveClientProviderSearchText(currentPatternManagementSearchText());
        } else if (!incomingResolvedSearchText.isEmpty() || currentPatternManagementSearchText().trim().isEmpty()) {
            resolvedPatternManagementSearchText = incomingResolvedSearchText;
        }
        logPatternUploadDebug("client provider list received entries={}, searchField={}, resolvedSearchText={}, storedResolved={}",
                entries.size(), currentPatternManagementSearchText(), resolvedSearchText, resolvedPatternManagementSearchText);
        selectedPatternProviderId = patternProviders.stream().anyMatch(entry -> entry.providerId() == selectedPatternProviderId)
                ? selectedPatternProviderId : -1;
        selectedPatternProviderSlot = selectedPatternProviderId >= 0 ? selectedPatternProviderSlot : -1;
        focusedPatternProviderId = patternProviders.stream().anyMatch(entry -> entry.providerId() == focusedPatternProviderId)
                ? focusedPatternProviderId : -1;
        focusedPatternProviderSlot = focusedPatternProviderId >= 0 ? focusedPatternProviderSlot : -1;
        rebuildPatternManagementRows();
        forcePatternProviderSlotSnapshot = true;
        patternProviderSlotLayoutDirty = true;
        if (DEBUG_PERF) {
            long totalNs = System.nanoTime() - startNs;
            if (totalNs >= PERF_LOG_THRESHOLD_NS) {
                WcwtMod.LOGGER.info(
                        "WCWT perf: updatePatternProviders entries={}, totalMs={}, selectedProvider={}, focusedProvider={}",
                        entries.size(),
                        String.format(java.util.Locale.ROOT, "%.3f", totalNs / 1_000_000.0D),
                        selectedPatternProviderId,
                        focusedPatternProviderId);
            }
        }
    }

    public void focusPatternProviderSlot(long providerId, int slot) {
        focusedPatternProviderId = providerId;
        focusedPatternProviderSlot = slot;
        focusedPatternProviderUntilMs = System.currentTimeMillis() + 5000L;
        selectedPatternProviderId = providerId;
        selectedPatternProviderSlot = slot;
        scrollPatternManagementToProvider(providerId, slot);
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

    private void syncPatternManagementSearchFromEncodedPatternSlot() {
        Slot encodedPatternSlot = getEncodedPatternSlot();
        ItemStack encodedPattern = encodedPatternSlot != null ? encodedPatternSlot.getItem() : ItemStack.EMPTY;
        String uploadSearchText = PatternUploadMetadata.getProviderSearchText(encodedPattern);
        boolean changed = !ItemStack.isSameItemSameComponents(lastEncodedPatternForUploadSync, encodedPattern)
                || !Objects.equals(lastEncodedPatternUploadSearchText, uploadSearchText);
        if (!changed) {
            return;
        }

        lastEncodedPatternForUploadSync = encodedPattern.isEmpty() ? ItemStack.EMPTY : encodedPattern.copy();
        lastEncodedPatternUploadSearchText = uploadSearchText;
        if (uploadSearchText == null || uploadSearchText.isBlank() || patternManageSearchField == null) {
            return;
        }

        String currentSearch = patternManageSearchField.getValue();
        if (!uploadSearchText.equals(currentSearch)
                && !uploadSearchText.equals(resolveClientProviderSearchText(currentSearch))) {
            patternManageSearchField.setValue(uploadSearchText);
            patternProviderSlotLayoutDirty = true;
        }
        syncSelectedPatternProviderFromSearch(uploadSearchText);
    }

    @Nullable
    private Slot getEncodedPatternSlot() {
        for (Slot slot : menu.getSlots(SlotSemantics.ENCODED_PATTERN)) {
            return slot;
        }
        return null;
    }

    private void syncSelectedPatternProviderFromSearch(String uploadSearchText) {
        String normalizedQuery = uploadSearchText.trim();
        if (normalizedQuery.isEmpty()) {
            return;
        }
        var matchingEntries = findPatternProvidersBySearch(normalizedQuery);
        if (matchingEntries.isEmpty()) {
            String resolved = resolveClientProviderSearchText(normalizedQuery);
            if (!resolved.isEmpty() && !resolved.equals(normalizedQuery)) {
                matchingEntries = findPatternProvidersBySearch(resolved);
            }
        }
        var distinctNames = matchingEntries.stream()
                .map(this::providerDisplayText)
                .distinct()
                .toList();
        if (distinctNames.size() != 1 || matchingEntries.isEmpty()) {
            return;
        }
        long providerId = matchingEntries.get(0).providerId();
        if (selectedPatternProviderId != providerId) {
            selectedPatternProviderId = providerId;
            selectedPatternProviderSlot = -1;
        }
    }

    private List<PatternProviderListPacket.Entry> findPatternProvidersBySearch(String query) {
        return patternProviders.stream()
                .filter(entry -> JecSearchCompat.contains(providerDisplayText(entry), query))
                .toList();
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

    private @Nullable AbstractWidget resolveWidgetById(String id) {
        return WcwtReflect.findDeclaredField(appeng.client.gui.WidgetContainer.class, "widgets")
                .flatMap(field -> WcwtReflect.readField(widgets, field))
                .filter(Map.class::isInstance)
                .map(value -> (Map<?, ?>) value)
                .map(map -> map.get(id))
                .filter(AbstractWidget.class::isInstance)
                .map(AbstractWidget.class::cast)
                .orElse(null);
    }

    private void setSemanticSlotsHidden(appeng.menu.SlotSemantic semantic, boolean hidden) {
        setSlotsHidden(semantic, hidden);
        for (var slot : menu.getSlots(semantic)) {
            setSlotActive(slot, !hidden);
            if (hidden) {
                slot.x = HIDDEN_SLOT_POS.getX();
                slot.y = HIDDEN_SLOT_POS.getY();
            }
        }
    }

    /** Translated names of each encoded pattern seen in the management list, bounded; cleared when the screen (re)initialises. */
    private final Map<AEItemKey, PatternSearchText> patternSearchTextCache = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<AEItemKey, PatternSearchText> eldest) {
            return size() > 4096;
        }
    };
    private final Map<ItemStack, PatternSearchText> patternSearchTextsByStack = new IdentityHashMap<>();

    private void rebuildPatternManagementRows() {
        long startNs = DEBUG_PERF ? System.nanoTime() : 0L;
        cachedPatternManagementMaxScroll = -1;
        patternManagementRows.clear();
        patternManagementSearchHighlightSlots.clear();
        String rawFilter = patternManageSearchField != null ? patternManageSearchField.getValue().trim() : "";
        String resolvedFilter = resolvedPatternManagementSearchText.trim();
        String filter = (!resolvedFilter.isEmpty() ? resolvedFilter : rawFilter).toLowerCase(Locale.ROOT);
        Map<PatternContainerGroup, List<PatternProviderListPacket.Entry>> providersByGroup = new LinkedHashMap<>();
        boolean compactEmptySlots = WcwtClientConfig.patternManagementAutoCompactEmptySlots();
        for (var provider : sortedPatternProviders()) {
            var entry = provider.entry();
            if (isPatternProviderVisibleInManagement(entry)
                    && (filter.isEmpty() || patternProviderMatches(provider, filter))) {
                providersByGroup.computeIfAbsent(entry.group(), ignored -> new ArrayList<>()).add(entry);
            }
        }
        providersByGroup.forEach((group, entries) -> {
            patternManagementRows.add(new PatternManagementHeaderRow(group, entries));
            if (patternManagementShowSlots) {
                for (var entry : entries) {
                    List<Integer> displayedSlots = new ArrayList<>();
                    if (compactEmptySlots) {
                        for (int slot = 0; slot < entry.inventorySize(); slot++) {
                            if (entry.slots().containsKey(slot) && !entry.slots().get(slot).isEmpty()) {
                                displayedSlots.add(slot);
                            }
                        }
                        if (entry.inventorySize() > entry.slots().size()) {
                            displayedSlots.add(-1);
                        }
                    } else {
                        for (int slot = 0; slot < entry.inventorySize(); slot++) {
                            displayedSlots.add(slot);
                        }
                    }
                    for (int offset = 0; offset < displayedSlots.size(); offset += PATTERN_MANAGEMENT_COLS) {
                        patternManagementRows.add(new PatternManagementSlotsRow(entry,
                                List.copyOf(displayedSlots.subList(offset,
                                        Math.min(displayedSlots.size(), offset + PATTERN_MANAGEMENT_COLS)))));
                    }
                }
            }
        });
        if (DEBUG_PERF) {
            long totalNs = System.nanoTime() - startNs;
            if (totalNs >= PERF_LOG_THRESHOLD_NS || !filter.isEmpty()) {
                WcwtMod.LOGGER.info(
                        "WCWT perf: rebuildPatternManagementRows totalMs={}, providers={}, rows={}, filterEmpty={}, filterLen={}, showSlots={}, displayMode={}, searchMode={}",
                        String.format(java.util.Locale.ROOT, "%.3f", totalNs / 1_000_000.0D),
                        patternProviders.size(),
                        patternManagementRows.size(),
                        filter.isEmpty(),
                        filter.length(),
                        patternManagementShowSlots,
                        patternManagementDisplayMode,
                        patternManagementSearchMode);
            }
        }
    }

    private boolean isPatternProviderVisibleInManagement(PatternProviderListPacket.Entry entry) {
        return switch (patternManagementDisplayMode) {
            case ALL, VISIBLE -> true;
            case NOT_FULL -> entry.slots().size() < entry.inventorySize();
            case WITH_PATTERNS -> !entry.slots().isEmpty();
        };
    }

    private boolean isExtendedUiCardInstalledUncached(IExtendedUIHost.ExtendedUIType type) {
        var host = menu.getMenuHost();
        if (host == null) {
            return false;
        }
        var card = switch (type) {
            case ADVANCED_CODING -> com.lhy.wcwt.init.ModItems.ADVANCED_CODING_CARD.get();
            case COSMETIC_ARMOR -> com.lhy.wcwt.init.ModItems.COSMETIC_ARMOR_CARD.get();
            case CURIOS -> com.lhy.wcwt.init.ModItems.CURIOS_CARD.get();
            case TOOL_SLOTS_BOX -> com.lhy.wcwt.init.ModItems.TOOL_SLOTS_BOX_CARD.get();
            case TOOLKIT -> com.lhy.wcwt.init.ModItems.TOOLKIT_CARD.get();
            case RESONATING_LIGHTNING_PATTERN_CODING ->
                    com.lhy.wcwt.init.ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD.get();
            case DRIVE -> com.lhy.wcwt.init.ModItems.DRIVE_CARD.get();
            case NONE -> null;
        };
        if (card == null) {
            return false;
        }
        return host.getUpgrades().isInstalled(card);
    }

    private List<PatternProviderSearchEntry> sortedPatternProviders() {
        if (sortedPatternProviders == null) {
            sortedPatternProviders = patternProviders.stream()
                    .map(entry -> new PatternProviderSearchEntry(entry, new PatternSearchName(providerDisplayText(entry))))
                    .sorted(Comparator.comparing(provider -> provider.name().lowerCase()))
                    .toList();
        }
        return sortedPatternProviders;
    }

    private String providerDisplayText(PatternProviderListPacket.Entry entry) {
        String mappedName = entry.mappedDisplayName();
        if (mappedName != null && !mappedName.isBlank()) {
            return mappedName;
        }
        return entry.group().name().getString();
    }

    private boolean patternProviderMatches(PatternProviderSearchEntry provider, String filter) {
        if (provider.name().matches(filter)) {
            return true;
        }
        var entry = provider.entry();
        boolean matched = false;
        for (var slotEntry : entry.slots().int2ObjectEntrySet()) {
            if (patternStackMatches(slotEntry.getValue(), filter)) {
                patternManagementSearchHighlightSlots.add(new PatternManagementSlotKey(entry.providerId(), slotEntry.getIntKey()));
                matched = true;
            }
        }
        return matched;
    }

    private boolean patternStackMatches(ItemStack stack, String filter) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return JecSearchCompat.contains(stack.getHoverName().getString(), filter);
        }
        // A snapshot's stack instances are stable on every keystroke. The component key reuses
        // decoded names across snapshots and distinguishes patterns even when their hashes collide.
        var searchText = patternSearchTextsByStack.computeIfAbsent(stack, pattern -> {
            var key = AEItemKey.of(pattern);
            return key == null ? decodePatternSearchText(pattern, level)
                    : patternSearchTextCache.computeIfAbsent(key, ignored -> decodePatternSearchText(pattern, level));
        });
        if (searchText == PatternSearchText.NOT_A_PATTERN) {
            return JecSearchCompat.contains(stack.getHoverName().getString(), filter);
        }
        if (patternManagementSearchMode.searchOutputs()) {
            for (var output : searchText.outputs()) {
                if (output.matches(filter)) {
                    return true;
                }
            }
        }
        if (patternManagementSearchMode.searchInputs()) {
            for (var input : searchText.inputs()) {
                if (input.matches(filter)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static PatternSearchText decodePatternSearchText(ItemStack stack, net.minecraft.world.level.Level level) {
        var details = appeng.api.crafting.PatternDetailsHelper.decodePattern(stack, level);
        if (details == null) {
            return PatternSearchText.NOT_A_PATTERN;
        }
        List<PatternSearchName> outputs = new ArrayList<>();
        for (var output : details.getOutputs()) {
            outputs.add(new PatternSearchName(output.what().getDisplayName().getString()));
        }
        List<PatternSearchName> inputs = new ArrayList<>();
        for (var input : details.getInputs()) {
            for (var candidate : input.getPossibleInputs()) {
                inputs.add(new PatternSearchName(candidate.what().getDisplayName().getString()));
            }
        }
        return new PatternSearchText(List.copyOf(outputs), List.copyOf(inputs));
    }

    private record PatternProviderSearchEntry(PatternProviderListPacket.Entry entry, PatternSearchName name) {
    }

    private record PatternSearchName(String original, String lowerCase) {
        private PatternSearchName(String original) {
            this(original, original.toLowerCase(Locale.ROOT));
        }

        private boolean matches(String lowerCaseQuery) {
            return JecSearchCompat.containsNormalized(original, lowerCase, lowerCaseQuery);
        }
    }

    private record PatternSearchText(List<PatternSearchName> outputs, List<PatternSearchName> inputs) {
        private static final PatternSearchText NOT_A_PATTERN = new PatternSearchText(List.of(), List.of());
    }

    private void updatePatternManagement() {
        refreshPatternManagementLayout();
        keepPatternProviderSubscriptionAlive();
        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();
        if (toolkitInManagementArea) {
            int columns = getManagementToolkitColumns();
            int totalRows = (getToolkitSlots().size() + columns - 1) / columns;
            updatePatternManagementScrollbar(managementToolkitScrollbarRect, managementToolkitScrollbarRect.height(),
                    Math.max(0, totalRows - getManagementToolkitVisibleRows()));
        } else {
            updatePatternManagementScrollbar(patternManagementScrollbarRect, patternManagementPage.height(),
                    patternManagementMaxScroll());
        }
    }

    private void updatePatternManagementScrollbar(ExtendedPanelLayout.Rect scrollbarRect, int height, int maxScroll) {
        if (patternManagementScrollbar == null) {
            return;
        }
        if (lastPatternManagementScrollbarRect != scrollbarRect) {
            patternManagementScrollbar.setHeight(height);
            patternManagementScrollbar.setPosition(new Point(scrollbarRect.left(), scrollbarRect.top()));
            lastPatternManagementScrollbarRect = scrollbarRect;
        }
        if (lastPatternManagementScrollbarRange != maxScroll) {
            patternManagementScrollbar.setRange(0, maxScroll, 1);
            patternManagementScrollbar.setVisible(maxScroll > 0);
            lastPatternManagementScrollbarRange = maxScroll;
        }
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

    private void updatePatternProviderSlots() {
        var slots = menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROVIDER);
        if (slots.isEmpty()) {
            return;
        }

        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        boolean stateChanged = patternProviderSlotLayoutDirty
                || lastPatternProviderSlotsInToolkitArea != toolkitInManagementArea
                || lastPatternProviderSlotScroll != scroll
                || lastPatternProviderRowCount != patternManagementRows.size()
                || forcePatternProviderSlotSnapshot;
        if (!stateChanged) {
            return;
        }
        if (DEBUG_FRAME_SYNC) {
            frameSyncProviderSlotRebuilds++;
        }
        visiblePatternProviderSlots.clear();
        if (toolkitInManagementArea) {
            updatePatternProviderSlotsHidden(slots);
            syncPatternProviderSlotMappings(List.of());
            forcePatternProviderSlotSnapshot = false;
            patternProviderSlotLayoutDirty = false;
            lastPatternProviderSlotsInToolkitArea = true;
            lastPatternProviderSlotScroll = scroll;
            lastPatternProviderRowCount = patternManagementRows.size();
            return;
        }

        List<PatternProviderSlotSyncPacket.Mapping> mappings = new ArrayList<>(slots.size());
        int visibleRows = patternManagementVisibleRowCount(scroll);
        int visibleSlotIndex = 0;
        int rowStart = patternManagementListTop();
        int listBottom = rowStart + patternManagementListHeight();

        for (int rowOffset = 0; rowOffset < visibleRows; rowOffset++) {
            int rowIndex = scroll + rowOffset;
            if (rowIndex < 0 || rowIndex >= patternManagementRows.size()) {
                break;
            }
            int rowY = patternManagementRowY(scroll, rowOffset);
            if (rowY >= listBottom) {
                break;
            }
            var row = patternManagementRows.get(rowIndex);
            if (!(row instanceof PatternManagementSlotsRow slotsRow)) {
                continue;
            }
            for (int col = 0; col < slotsRow.slots().size(); col++) {
                if (visibleSlotIndex >= slots.size()) {
                    break;
                }
                int mappingIndex = visibleSlotIndex;
                int slotX = patternManagementPage.left() + col * PATTERN_MANAGEMENT_SLOT_STEP;
                int slotY = rowY + PATTERN_MANAGEMENT_SLOT_Y_OFFSET;
                int providerSlot = slotsRow.slots().get(col);
                PatternProviderListPacket.Entry entry = slotsRow.entry();
                int mappedProviderSlot = providerSlot;
                var stack = providerSlot < 0 ? ItemStack.EMPTY
                        : entry.slots().getOrDefault(providerSlot, ItemStack.EMPTY);
                if (providerSlot < 0) {
                    // 压缩占位槽：映射到该供应器的第一个空槽，使其可以像普通空槽一样放入样板。
                    mappedProviderSlot = firstEmptyProviderSlot(entry);
                }
                var slot = slots.get(visibleSlotIndex++);
                if (slot instanceof WirelessComprehensiveWorkTerminalMenu.PatternProviderSlot providerSlotSlot) {
                    if (mappedProviderSlot < 0) {
                        providerSlotSlot.clearMapping();
                    } else {
                        providerSlotSlot.setMapping(entry.providerId(), mappedProviderSlot);
                        visiblePatternProviderSlots.put(
                                new PatternManagementSlotKey(entry.providerId(), mappedProviderSlot), providerSlotSlot);
                    }
                    if (forcePatternProviderSlotSnapshot) {
                        providerSlotSlot.forceClientDisplayStack(stack);
                    } else {
                        providerSlotSlot.setClientDisplayStack(stack);
                    }
                }
                showSlot(slot, slotX, slotY);
                mappings.add(new PatternProviderSlotSyncPacket.Mapping(mappingIndex, entry.providerId(), mappedProviderSlot));
            }
        }

        for (int i = visibleSlotIndex; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot instanceof WirelessComprehensiveWorkTerminalMenu.PatternProviderSlot providerSlot) {
                providerSlot.clearMapping();
            }
            hideSlot(slot);
        }
        syncPatternProviderSlotMappings(mappings);
        forcePatternProviderSlotSnapshot = false;
        patternProviderSlotLayoutDirty = false;
        lastPatternProviderSlotsInToolkitArea = false;
        lastPatternProviderSlotScroll = scroll;
        lastPatternProviderRowCount = patternManagementRows.size();
    }

    private void updatePatternProviderSlotsHidden(List<Slot> slots) {
        for (Slot slot : slots) {
            if (slot instanceof WirelessComprehensiveWorkTerminalMenu.PatternProviderSlot providerSlot) {
                providerSlot.clearMapping();
            }
            hideSlot(slot);
        }
    }

    private static int firstEmptyProviderSlot(PatternProviderListPacket.Entry entry) {
        for (int i = 0; i < entry.inventorySize(); i++) {
            if (!entry.slots().containsKey(i)) {
                return i;
            }
        }
        return -1;
    }

    private void syncPatternProviderSlotMappings(List<PatternProviderSlotSyncPacket.Mapping> mappings) {
        if (mappings.equals(lastPatternProviderSlotSync)) {
            return;
        }
        if (DEBUG_FRAME_SYNC) {
            frameSyncProviderSlotPacketSends++;
        }
        lastPatternProviderSlotSync = List.copyOf(mappings);
        PacketDistributor.sendToServer(new PatternProviderSlotSyncPacket(menu.containerId, mappings));
    }

    private boolean isPatternManagementActive() {
        if (isToolkitExpandedInManagementArea()) {
            return true;
        }
        return patternManagementUploadEnabled
                || (patternManageSearchField != null && patternManageSearchField.isFocused())
                || selectedPatternProviderId >= 0
                || !patternProviders.isEmpty();
    }

    private void refreshPatternManagementLayout() {
        if (patternManagementLayoutWidth == imageWidth && patternManagementLayoutHeight == imageHeight) {
            return;
        }
        patternManagementLayoutWidth = imageWidth;
        patternManagementLayoutHeight = imageHeight;
        cachedPatternManagementMaxScroll = -1;
        lastPatternManagementScrollbarRect = null;
        patternManagementPage = mainLayout.widget("management_page", patternManagementPage, imageWidth, imageHeight);
        patternManagementScrollbarRect = mainLayout.widget("manage_scrollbar", patternManagementScrollbarRect,
                imageWidth, imageHeight);
        pinnedRowOverlayRect = mainLayout.widget("pinned_row_overlay", pinnedRowOverlayRect, imageWidth, imageHeight);
        managementToolkitBackgroundRect = managementToolkitLayout.widget("management_toolkit_background",
                managementToolkitBackgroundRect, imageWidth, imageHeight);
        managementToolkitSlotRect = managementToolkitLayout.slot("management_toolkit_slots", managementToolkitSlotRect,
                imageWidth, imageHeight);
        managementToolkitScrollbarRect = managementToolkitLayout.widget("management_toolkit_scrollbar",
                managementToolkitScrollbarRect, imageWidth, imageHeight);
        managementToolkitMemoryButton = managementToolkitLayout.widget("management_toolkit_memory",
                managementToolkitMemoryButton, imageWidth, imageHeight);
        patternManagementAddButton = mainLayout.widget("increase_mapping", patternManagementAddButton, imageWidth, imageHeight);
        patternManagementReloadButton = mainLayout.widget("heavy_load_mapping", patternManagementReloadButton, imageWidth, imageHeight);
        patternManagementDeleteButton = mainLayout.widget("delete_mapping", patternManagementDeleteButton, imageWidth, imageHeight);
        patternManagementCancelButton = mainLayout.widget("manage_cancel", patternManagementCancelButton, imageWidth, imageHeight);
        patternManagementUploadButton = mainLayout.widget("manage_upload_pattern", patternManagementUploadButton, imageWidth, imageHeight);
        patternManagementUiButton = mainLayout.widget("manage_open_ui", patternManagementUiButton, imageWidth, imageHeight);
        patternManagementHighlightButton = mainLayout.widget("manage_highlight_provider", patternManagementHighlightButton, imageWidth, imageHeight);
        patternManagementDisplayModeButton = mainLayout.widget("manage_display_mode", patternManagementDisplayModeButton, imageWidth, imageHeight);
        patternManagementDisplaySlotsButton = mainLayout.widget("manage_displays_slots", patternManagementDisplaySlotsButton, imageWidth, imageHeight);
        patternManagementAutoUploadButton = mainLayout.widget("manage_output_mode", patternManagementAutoUploadButton, imageWidth, imageHeight);
        patternManagementSearchModeButton = mainLayout.widget("automatic_upload", patternManagementSearchModeButton, imageWidth, imageHeight);
        patternManagementSearchFieldRect = mainLayout.widget("manage_search", patternManagementSearchFieldRect,
                imageWidth, imageHeight);
        patternManagementMappingFieldRect = mainLayout.widget("manage_mapping", patternManagementMappingFieldRect,
                imageWidth, imageHeight);
        batchItemReplacementButton = mainLayout.widget("pattern_Replace1", batchItemReplacementButton, imageWidth, imageHeight);
        batchFluidReplacementButton = mainLayout.widget("pattern_Replace2", batchFluidReplacementButton, imageWidth, imageHeight);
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
        boolean toolkitOpen = toolkitPanel != null && toolkitPanel.isVisible();
        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();
        boolean toolboxOpen = toolboxPanel != null && toolboxPanel.isVisible();
        int curiosScroll = curiosScrollbar != null ? curiosScrollbar.getCurrentScroll() : 0;
        int toolkitScroll = toolkitScrollbar != null ? toolkitScrollbar.getCurrentScroll() : 0;
        int managementToolkitScroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        boolean showCellUpgrades = panelOpen && hasVisibleCellUpgradeSlot();

        boolean stateChanged = panelSlotActivityDirty
                || lastAdvancedPanelOpen != panelOpen
                || lastResonatingPanelOpen != rlpcOpen
                || lastCosmeticPanelOpen != cosmeticOpen
                || lastCuriosPanelOpen != curiosOpen
                || lastToolkitPanelOpen != toolkitOpen
                || lastToolkitInManagementArea != toolkitInManagementArea
                || lastToolboxPanelOpen != toolboxOpen
                || lastCellUpgradesPanelVisible != showCellUpgrades
                || (curiosOpen && lastCuriosSlotScroll != curiosScroll)
                || ((toolkitOpen || toolkitInManagementArea)
                        && lastToolkitSlotScroll != toolkitScroll)
                || (toolkitInManagementArea && lastManagementToolkitSlotScroll != managementToolkitScroll);
        if (!stateChanged) {
            return;
        }

        if (lastAdvancedPanelOpen != panelOpen || panelSlotActivityDirty) {
            for (var semantic : PANEL_SLOT_SEMANTICS) {
                setSemanticSlotsHidden(semantic, !panelOpen);
            }
        }
        if (lastResonatingPanelOpen != rlpcOpen || panelSlotActivityDirty) {
            for (var semantic : RLPC_PANEL_SLOT_SEMANTICS) {
                setSemanticSlotsHidden(semantic, !rlpcOpen);
            }
        }

        if (lastCosmeticPanelOpen != cosmeticOpen || panelSlotActivityDirty) {
            for (var semantic : COSMETIC_ARMOR_SLOT_SEMANTICS) {
                setSemanticSlotsHidden(semantic, !cosmeticOpen);
            }
        }
        if (cosmeticOpen) {
            positionCosmeticArmorSlots();
        }

        if (lastCuriosPanelOpen != curiosOpen || panelSlotActivityDirty || (curiosOpen && lastCuriosSlotScroll != curiosScroll)) {
            setSemanticSlotsHidden(WcwtSlotSemantics.AE_CURIOS, !curiosOpen);
            if (curiosScrollbar != null) {
                curiosScrollbar.setVisible(curiosOpen);
            }
            updateCurioSlots();
        }

        if (lastToolkitPanelOpen != toolkitOpen
                || lastToolkitInManagementArea != toolkitInManagementArea
                || panelSlotActivityDirty
                || ((toolkitOpen || toolkitInManagementArea)
                        && (lastToolkitSlotScroll != toolkitScroll
                        || lastManagementToolkitSlotScroll != managementToolkitScroll))) {
            setSemanticSlotsHidden(WcwtSlotSemantics.WCWT_TOOLKIT, !(toolkitOpen || toolkitInManagementArea));
            if (toolkitScrollbar != null) {
                toolkitScrollbar.setVisible(toolkitOpen);
            }
            updateToolkitSlots();
            patternProviderSlotLayoutDirty = true;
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
            setSemanticSlotsHidden(com.lhy.wcwt.menu.WcwtSlotSemantics.WCWT_CELL_UPGRADE, true);
        }
        lastAdvancedPanelOpen = panelOpen;
        lastResonatingPanelOpen = rlpcOpen;
        lastCosmeticPanelOpen = cosmeticOpen;
        lastCuriosPanelOpen = curiosOpen;
        lastToolkitPanelOpen = toolkitOpen;
        lastToolkitInManagementArea = toolkitInManagementArea;
        lastToolboxPanelOpen = toolboxOpen;
        lastCellUpgradesPanelVisible = showCellUpgrades;
        lastCuriosSlotScroll = curiosScroll;
        lastToolkitSlotScroll = toolkitScroll;
        lastManagementToolkitSlotScroll = managementToolkitScroll;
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

    private void updateToolkitSlots() {
        var slots = getToolkitSlots();
        boolean toolkitOpen = toolkitPanel != null && toolkitPanel.isVisible();
        boolean toolkitInManagementArea = isToolkitExpandedInManagementArea();
        if (!toolkitOpen && !toolkitInManagementArea) {
            for (var slot : slots) {
                hideSlot(slot);
            }
            return;
        }

        if (toolkitInManagementArea) {
            refreshPatternManagementLayout();
        }
        int columns = toolkitInManagementArea ? getManagementToolkitColumns() : toolkitPanel.getColumns();
        int visibleRows = toolkitInManagementArea ? getManagementToolkitVisibleRows() : ToolkitPanel.VISIBLE_ROWS;
        int visibleSlots = columns * visibleRows;
        int totalRows = (slots.size() + columns - 1) / columns;
        int maxScroll = Math.max(0, totalRows - visibleRows);
        Scrollbar activeScrollbar = toolkitInManagementArea ? patternManagementScrollbar : toolkitScrollbar;
        if (toolkitInManagementArea) {
            // Clamp the new range before using its scroll position to lay out the toolkit slots.
            updatePatternManagementScrollbar(managementToolkitScrollbarRect, managementToolkitScrollbarRect.height(), maxScroll);
        } else if (activeScrollbar != null) {
            activeScrollbar.setHeight(toolkitPanel.getScrollbarHeight());
            activeScrollbar.setRange(0, maxScroll, 1);
            activeScrollbar.setVisible(true);
            var bounds = toolkitPanel.getBounds();
            activeScrollbar.setPosition(new Point(
                    bounds.getX() - leftPos + toolkitPanel.getScrollbarX(),
                    bounds.getY() - topPos + toolkitPanel.getScrollbarY()));
        }
        if (!toolkitInManagementArea && toolkitScrollbar != null) {
            toolkitScrollbar.setHeight(toolkitPanel.getScrollbarHeight());
            toolkitScrollbar.setRange(0, maxScroll, 1);
            toolkitScrollbar.setVisible(true);
            var bounds = toolkitPanel.getBounds();
            toolkitScrollbar.setPosition(new Point(
                    bounds.getX() - leftPos + toolkitPanel.getScrollbarX(),
                    bounds.getY() - topPos + toolkitPanel.getScrollbarY()));
        }

        int firstSlot = (activeScrollbar != null ? activeScrollbar.getCurrentScroll() : 0) * columns;
        if (toolkitPanel != null) {
        }
        int baseX;
        int baseY;
        if (toolkitInManagementArea) {
            baseX = managementToolkitSlotRect.left();
            baseY = managementToolkitSlotRect.top();
        } else {
            var bounds = toolkitPanel.getBounds();
            baseX = bounds.getX() - leftPos + toolkitPanel.getSlotAnchorX();
            baseY = bounds.getY() - topPos + toolkitPanel.getSlotAnchorY();
        }
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            boolean visible = i >= firstSlot && i < firstSlot + visibleSlots;
            if (visible) {
                int visibleIndex = i - firstSlot;
                int x = baseX + (visibleIndex % columns) * ToolkitPanel.SLOT_SIZE;
                int y = baseY + (visibleIndex / columns) * ToolkitPanel.SLOT_SIZE;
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
        if (semantic == WcwtSlotSemantics.WCWT_TOOLKIT
                && ((toolkitPanel == null || !toolkitPanel.isVisible()) && !isToolkitExpandedInManagementArea())) {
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
        if (shouldRenderToolkitMemoryInsteadOfSlot(semantic, slot)) {
            renderToolkitMemoryGhost(guiGraphics, slot);
        } else {
            super.renderSlot(guiGraphics, slot);
            if (semantic == WcwtSlotSemantics.WCWT_TOOLKIT) {
                renderToolkitMemoryGhost(guiGraphics, slot);
            }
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
        if (!slot.isActive() || craftableIndicatorKeys.isEmpty()) {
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
        return slotContent != null && craftableIndicatorKeys.contains(slotContent.what());
    }

    private void renderResonatingStorageSlot(GuiGraphics guiGraphics, Slot slot) {
        if (!slot.getItem().isEmpty()) {
            guiGraphics.renderItem(slot.getItem(), slot.x + 1, slot.y + 1);
            guiGraphics.renderItemDecorations(font, slot.getItem(), slot.x + 1, slot.y + 1);
        }
    }

    private void renderCurioToggle(GuiGraphics guiGraphics, Slot slot) {
        if (!(slot instanceof WirelessComprehensiveWorkTerminalMenu.WcwtCurioSlot curioSlot)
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

    private List<Slot> getToolkitSlots() {
        return menu.getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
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

    private boolean isMouseOverToolkitPanel(double mouseX, double mouseY) {
        if (isToolkitExpandedInManagementArea()) {
            return isMouseOverPatternManagement(mouseX, mouseY);
        }
        if (toolkitPanel == null || !toolkitPanel.isVisible()) {
            return false;
        }
        var bounds = toolkitPanel.getBounds();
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
        if (isToolkitExpandedInManagementArea()) {
            guiGraphics.blit(WCWT_TOOLS_TEXTURE,
                    offsetX + managementToolkitBackgroundRect.left(), offsetY + managementToolkitBackgroundRect.top(),
                    0, 0,
                    managementToolkitBackgroundRect.width(), managementToolkitBackgroundRect.height(),
                    256, 256);
        }
    }

    private void renderManualWorkspaceBackground(GuiGraphics guiGraphics, int offsetX, int offsetY) {
        var mode = menu.getManualWorkspaceMode();
        if (mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING) {
            return;
        }
        if (mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER) {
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
        int srcY = mode == WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING ? 0 : 59;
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
        if (menu.getManualWorkspaceMode() != WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER) {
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
        if (menu.getManualWorkspaceMode() != WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER) {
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
        renderPatternManagement(guiGraphics, mouseX, mouseY);
    }

    private void renderManualAnvilCost(GuiGraphics guiGraphics) {
        if (menu.getManualWorkspaceMode() != WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.ANVIL) {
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

    private void renderPatternManagement(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRows = patternManagementVisibleRowCount(scroll);
        int textColor = WcwtTextRendering.defaultTextColor();

        renderPatternManagementBackground(guiGraphics);

        renderPatternManagementTextButton(guiGraphics, patternManagementAddButton, mouseX, mouseY);
        if (!collapsedLayout) {
            renderPatternManagementTextButton(guiGraphics, patternManagementReloadButton, mouseX, mouseY);
        }
        renderPatternManagementTextButton(guiGraphics, patternManagementDeleteButton, mouseX, mouseY);
        renderPatternManagementTextButton(guiGraphics, patternManagementCancelButton, mouseX, mouseY);
        renderPatternManagementToggleButton(guiGraphics, patternManagementDisplayModeButton,
                patternManagementDisplayMode.iconU(), patternManagementDisplayMode.iconV(),
                patternManagementDisplayMode.texture(), 256, 256, mouseX, mouseY, false);
        renderPatternManagementToggleButton(guiGraphics, patternManagementDisplaySlotsButton,
                patternManagementShowSlots ? 80 : 64, 80,
                AE2_STATES_TEXTURE, 256, 256, mouseX, mouseY, !patternManagementShowSlots);
        renderPatternManagementUploadToggleButton(guiGraphics, mouseX, mouseY);
        renderPatternManagementToggleButton(guiGraphics, patternManagementSearchModeButton,
                patternManagementSearchMode.iconU(), patternManagementSearchMode.iconV(),
                EAE_ICONS_TEXTURE, 64, 64, mouseX, mouseY, false);

        renderPatternManagementButtonText(guiGraphics, patternManagementAddButton,
                PATTERN_MANAGEMENT_ADD_TEXT, 0xFFFFFF, mouseX, mouseY);
        if (!collapsedLayout) {
            renderPatternManagementButtonText(guiGraphics, patternManagementReloadButton,
                    PATTERN_MANAGEMENT_RELOAD_TEXT, 0xFFFFFF, mouseX, mouseY);
        }
        renderPatternManagementButtonText(guiGraphics, patternManagementDeleteButton,
                PATTERN_MANAGEMENT_DELETE_TEXT, 0xFFFFFF, mouseX, mouseY);
        renderPatternManagementButtonText(guiGraphics, patternManagementCancelButton,
                PATTERN_MANAGEMENT_CANCEL_TEXT, 0xFFFFFF, mouseX, mouseY);

        if (!collapsedLayout) {
            renderBatchProcessingLabels(guiGraphics, textColor);
            renderBatchPropertyButton(guiGraphics, batchItemReplacementButton, batchItemSubstitutions, mouseX, mouseY);
            renderBatchPropertyButton(guiGraphics, batchFluidReplacementButton, batchFluidSubstitutions, mouseX, mouseY);
        }

        if (isToolkitExpandedInManagementArea()) {
            return;
        }

        int listBottom = patternManagementListTop() + patternManagementListHeight();
        for (int i = 0; i < visibleRows; i++) {
            int rowIndex = scroll + i;
            if (rowIndex >= patternManagementRows.size()) {
                break;
            }
            int rowY = patternManagementRowY(scroll, i);
            if (rowY >= listBottom) {
                break;
            }
            var row = patternManagementRows.get(rowIndex);
            if (row instanceof PatternManagementHeaderRow header) {
                renderPatternManagementHeader(guiGraphics, header, rowY, textColor, mouseX, mouseY);
            } else if (row instanceof PatternManagementSlotsRow slotsRow) {
                renderPatternManagementSlots(guiGraphics, slotsRow, rowY, mouseX, mouseY);
            }
        }
    }

    private void renderPatternManagementBackground(GuiGraphics guiGraphics) {
        if (!patternManagementShowSlots) {
            guiGraphics.blit(WCWT_PATTERN_MANAGEMENT_HIDDEN_BG_TEXTURE,
                    patternManagementPage.left(), patternManagementPage.top(),
                    0, 0,
                    patternManagementPage.width(), patternManagementPage.height(),
                    patternManagementPage.width(), patternManagementPage.height());
            return;
        }
        // 供应器名称行不再铺底图；样板槽底图在 {@link #renderPatternManagementSlots} 按格绘制。
    }

    private void renderToolkitMemoryOverlay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        var rect = getActiveToolkitMemoryButtonRect();
        if (rect == null) {
            return;
        }
        renderToolkitMemoryButtonAbsolute(guiGraphics, rect, mouseX, mouseY);
    }

    private void renderToolkitMemoryButtonAbsolute(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                                   int mouseX, int mouseY) {
        int x = leftPos + rect.left();
        int y = topPos + rect.top();
        boolean hover = mouseX >= x && mouseX < x + rect.width()
                && mouseY >= y && mouseY < y + rect.height();
        int sourceU = toolkitMemoryMode || hover ? TOOLKIT_MEMORY_TOGGLE_ON_U : TOOLKIT_MEMORY_TOGGLE_OFF_U;
        guiGraphics.blit(WCWT_STATES_TEXTURE, x, y, rect.width(), rect.height(),
                sourceU, TOOLKIT_MEMORY_TOGGLE_V,
                TOOLKIT_MEMORY_TOGGLE_SOURCE_SIZE, TOOLKIT_MEMORY_TOGGLE_SOURCE_SIZE, 256, 256);
    }

    @Nullable
    private ExtendedPanelLayout.Rect getActiveToolkitMemoryButtonRect() {
        if (isToolkitExpandedInManagementArea()) {
            return managementToolkitMemoryButton;
        }
        if (toolkitPanel == null || !toolkitPanel.isVisible()) {
            return null;
        }
        var bounds = toolkitPanel.getBounds();
        var rect = toolkitPanel.getMemoryButton();
        toolkitMemoryButton = new ExtendedPanelLayout.Rect(
                bounds.getX() - leftPos + rect.left(),
                bounds.getY() - topPos + rect.top(),
                rect.width(),
                rect.height());
        return toolkitMemoryButton;
    }

    private void renderToolkitMemoryGhost(GuiGraphics guiGraphics, Slot slot) {
        if (!(slot instanceof WirelessComprehensiveWorkTerminalMenu.ToolkitSlot toolkitSlot)
                || !menu.hasToolkitMemory(toolkitSlot.toolkitLogicalIndex())) {
            return;
        }
        ItemStack memory = menu.getToolkitMemoryStack(toolkitSlot.toolkitLogicalIndex());
        if (memory.isEmpty()) {
            return;
        }
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, TOOLKIT_MEMORY_GHOST_ALPHA);
        guiGraphics.renderItem(memory, slot.x, slot.y);
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private boolean shouldRenderToolkitMemoryInsteadOfSlot(@Nullable appeng.menu.SlotSemantic semantic, Slot slot) {
        return toolkitMemoryMode
                && semantic == WcwtSlotSemantics.WCWT_TOOLKIT
                && menu.hasToolkitMemory(slot instanceof WirelessComprehensiveWorkTerminalMenu.ToolkitSlot toolkitSlot
                ? toolkitSlot.toolkitLogicalIndex()
                : -1);
    }

    private void renderPatternManagementHeader(GuiGraphics guiGraphics, PatternManagementHeaderRow row,
                                               int rowY, int textColor, int mouseX, int mouseY) {
        if (patternManagementShowSlots && row.containsProvider(selectedPatternProviderId)) {
            guiGraphics.fill(patternManagementPage.left(), rowY,
                    patternManagementPage.left() + patternManagementPage.width(),
                    rowY + PATTERN_MANAGEMENT_HEADER_ROW_H, 0x44FFFFFF);
        }
        int contentY = rowY + (PATTERN_MANAGEMENT_HEADER_ROW_H - PATTERN_MANAGEMENT_HEADER_ICON_SIZE) / 2;
        var icon = row.group().icon();
        if (icon != null) {
            var pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(patternManagementPage.left() + 2, contentY, 0);
            pose.scale(PATTERN_MANAGEMENT_HEADER_ICON_SIZE / 16.0F, PATTERN_MANAGEMENT_HEADER_ICON_SIZE / 16.0F, 1.0F);
            guiGraphics.renderItem(icon.toStack(), 0, 0);
            pose.popPose();
        }
        Component displayName = row.entries().size() > 1
                ? Component.empty().append(row.displayName()).append(Component.literal(" (" + row.entries().size() + ")"))
                : row.displayName();
        guiGraphics.drawString(font,
                Language.getInstance().getVisualOrder(font.substrByWidth(displayName, 94)),
                patternManagementPage.left() + 12,
                rowY + (PATTERN_MANAGEMENT_HEADER_ROW_H - font.lineHeight) / 2,
                textColor, false);

        var uploadButton = rowButton(patternManagementUploadButton, rowY);
        renderPatternManagementButton(guiGraphics, uploadButton.left(), uploadButton.top(),
                161, 0, 177, 0, uploadButton.width(), uploadButton.height(),
                AE2_STATES_TEXTURE, 0, 144, 16, 16, 256, 256, mouseX, mouseY, 0, 0);
        renderPatternManagementButtonIcon(guiGraphics, rowButton(patternManagementUiButton, rowY),
                161, 0, 177, 0,
                WCWT_STATES_TEXTURE, 52, 5, 8, 7, 256, 256, mouseX, mouseY);
        if (!patternManagementShowSlots && ExtendedAePresence.available()) {
            renderPatternManagementHighlightButton(guiGraphics, rowButton(patternManagementHighlightButton, rowY));
        }
    }

    private void renderPatternManagementSlots(GuiGraphics guiGraphics, PatternManagementSlotsRow row, int rowY,
                                              int mouseX, int mouseY) {
        int startX = patternManagementPage.left();
        int panelRight = startX + patternManagementPage.width();
        int columns = Math.min(row.slots().size(),
                Math.ceilDiv(Math.max(0, patternManagementPage.width()), PATTERN_MANAGEMENT_SLOT_STEP));
        int y = rowY + PATTERN_MANAGEMENT_SLOT_Y_OFFSET;
        int cropTop = y <= patternManagementListTop() ? 1 : 0;
        int cropBottom = y + PATTERN_MANAGEMENT_SLOT_BG_SIZE >= patternManagementListTop()
                + patternManagementListHeight() ? 1 : 0;
        int clipTop = y + cropTop;
        int clipBottom = y + PATTERN_MANAGEMENT_SLOT_BG_SIZE - cropBottom;
        int iconY = patternManagementSlotHitMinY(y);
        if (columns > 0) {
            renderPatternManagementSlotBackgrounds(guiGraphics, startX, panelRight, y, clipTop, clipBottom, columns);
        }

        try {
            for (int col = 0; col < columns; col++) {
                int slot = row.slots().get(col);
                var stack = slot < 0 ? ItemStack.EMPTY : getPatternProviderSlotDisplayStack(row.entry(), slot);
                var icon = stack.isEmpty() ? ItemStack.EMPTY : getPatternDisplayStack(stack);
                int x = startX + col * PATTERN_MANAGEMENT_SLOT_STEP;
                int iconX = patternManagementSlotHitMinX(x);
                patternManagementRowIcons[col] = icon;
                patternManagementBatchedIcons[col] = !icon.isEmpty()
                        && iconY >= clipTop && iconY + PATTERN_MANAGEMENT_SLOT_HIT_SIZE <= clipBottom
                        && iconX >= x && iconX + PATTERN_MANAGEMENT_SLOT_HIT_SIZE <= panelRight
                        && patternManagementItemBatch.add(guiGraphics, icon, iconX, iconY);
            }
        } finally {
            patternManagementItemBatch.flush(guiGraphics);
        }

        for (int col = 0; col < columns; col++) {
            int slot = row.slots().get(col);
            int x = startX + col * PATTERN_MANAGEMENT_SLOT_STEP;
            var icon = patternManagementRowIcons[col];
            if (slot < 0 || !icon.isEmpty()) {
                int clipRight = Math.min(x + PATTERN_MANAGEMENT_SLOT_BG_SIZE, panelRight);
                guiGraphics.enableScissor(leftPos + x, topPos + clipTop, leftPos + clipRight, topPos + clipBottom);
                try {
                    int iconX = patternManagementSlotHitMinX(x);
                    if (slot < 0) {
                        renderPatternManagementHiddenSlotCount(guiGraphics, row, iconX, iconY);
                    } else {
                        if (!patternManagementBatchedIcons[col]) {
                            guiGraphics.renderItem(icon, iconX, iconY);
                        }
                        guiGraphics.renderItemDecorations(font, icon, iconX, iconY);
                    }
                } finally {
                    guiGraphics.disableScissor();
                }
            }
            if (isMouseOverPatternManagementSlot(mouseX, mouseY, x, y)) {
                renderPatternManagementSlotHighlight(guiGraphics, x, y);
            }
            if (shouldHighlightPatternManagementSearchResult(row.entry().providerId(), slot)) {
                renderPatternManagementSearchSlotHighlight(guiGraphics, x, y);
            }
            if (shouldHighlightFocusedPatternSlot(row.entry().providerId(), slot)) {
                renderFocusedPatternManagementSlotHighlight(guiGraphics, x, y);
            }
        }
        if (ExtendedAePresence.available()
                && (row.slots().contains(0) || row.slots().contains(-1))) {
            renderPatternManagementHighlightButton(guiGraphics, slotRowButton(patternManagementHighlightButton, rowY));
        }
    }

    private static void renderPatternManagementSlotBackgrounds(GuiGraphics graphics, int startX, int panelRight,
                                                                int rowY, int top, int bottom, int columns) {
        RenderSystem.setShaderTexture(0, WCWT_MANAGEMENT_TEXTURE);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        var matrix = graphics.pose().last().pose();
        var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float v0 = (top - rowY) / 256.0F;
        float v1 = (bottom - rowY) / 256.0F;
        for (int col = 0; col < columns; col++) {
            int left = startX + col * PATTERN_MANAGEMENT_SLOT_STEP;
            int right = Math.min(left + PATTERN_MANAGEMENT_SLOT_BG_SIZE, panelRight);
            float u1 = (right - left) / 256.0F;
            vertices.addVertex(matrix, left, top, 0).setUv(0, v0);
            vertices.addVertex(matrix, left, bottom, 0).setUv(0, v1);
            vertices.addVertex(matrix, right, bottom, 0).setUv(u1, v1);
            vertices.addVertex(matrix, right, top, 0).setUv(u1, v0);
        }
        BufferUploader.drawWithShader(vertices.buildOrThrow());
    }

    private void renderPatternManagementHiddenSlotCount(GuiGraphics graphics, PatternManagementSlotsRow row,
                                                        int iconX, int iconY) {
        int hiddenSlots = Math.max(0, row.entry().inventorySize() - row.entry().slots().size());
        String count = Integer.toString(hiddenSlots);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(iconX + PATTERN_MANAGEMENT_SLOT_HIT_SIZE, iconY - 1, 0);
        pose.scale(PATTERN_MANAGEMENT_BADGE_SCALE, PATTERN_MANAGEMENT_BADGE_SCALE, 1.0F);
        graphics.drawString(font, count, -font.width(count), 0, 0xFFFFFF, true);
        pose.popPose();
    }

    private ItemStack getPatternDisplayStack(ItemStack patternStack) {
        if (patternStack.getItem() instanceof appeng.crafting.pattern.EncodedPatternItem<?> encodedPattern) {
            ItemStack output = encodedPattern.getOutput(patternStack);
            if (!output.isEmpty()) {
                return output;
            }
        }
        return patternStack;
    }

    private static int patternManagementSlotHitMinX(int bgX) {
        return bgX + PATTERN_MANAGEMENT_SLOT_HIT_INSET + PATTERN_MANAGEMENT_SLOT_HIT_X_OFFSET;
    }

    private static int patternManagementSlotHitMinY(int bgY) {
        return bgY + PATTERN_MANAGEMENT_SLOT_HIT_INSET;
    }

    private boolean isMouseOverPatternManagementSlot(int mouseX, int mouseY, int bgX, int bgY) {
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        int hx = patternManagementSlotHitMinX(bgX);
        int hy = patternManagementSlotHitMinY(bgY);
        return relX >= hx
                && relX < hx + PATTERN_MANAGEMENT_SLOT_HIT_SIZE
                && relY >= hy
                && relY < hy + PATTERN_MANAGEMENT_SLOT_HIT_SIZE;
    }

    private void renderPatternManagementSlotHighlight(GuiGraphics guiGraphics, int bgX, int bgY) {
        int x = patternManagementSlotHitMinX(bgX);
        int y = patternManagementSlotHitMinY(bgY);
        int s = PATTERN_MANAGEMENT_SLOT_HIT_SIZE;
        guiGraphics.hLine(x, x + s, y - 1, 0xFFDAFFFF);
        guiGraphics.hLine(x - 1, x + s, y + s, 0xFFDAFFFF);
        guiGraphics.vLine(x - 1, y - 2, y + s, 0xFFDAFFFF);
        guiGraphics.vLine(x + s, y - 2, y + s, 0xFFDAFFFF);
        guiGraphics.fillGradient(net.minecraft.client.renderer.RenderType.guiOverlay(),
                x, y, x + s, y + s,
                0x669CD3FF, 0x669CD3FF, 0);
    }

    private void renderFocusedPatternManagementSlotHighlight(GuiGraphics guiGraphics, int bgX, int bgY) {
        int x = patternManagementSlotHitMinX(bgX);
        int y = patternManagementSlotHitMinY(bgY);
        int s = PATTERN_MANAGEMENT_SLOT_HIT_SIZE;
        long phase = (System.currentTimeMillis() / FOCUSED_PATTERN_FLASH_PERIOD_MS) & 1L;
        int outer = phase == 0 ? 0xFFBFFFFF : 0xFF78DFFF;
        int inner = phase == 0 ? 0xFFFAFFFF : 0xFF4EC7FF;
        drawPatternManagementSlotOutline(guiGraphics, x, y, s, outer, inner, 1);
    }

    private void renderPatternManagementSearchSlotHighlight(GuiGraphics guiGraphics, int bgX, int bgY) {
        int x = patternManagementSlotHitMinX(bgX);
        int y = patternManagementSlotHitMinY(bgY);
        int s = PATTERN_MANAGEMENT_SLOT_HIT_SIZE;
        int rainbowRgb = getPatternManagementSearchRainbowRgb();
        drawPatternManagementSlotBox(guiGraphics, x, y, s,
                withAlpha(rainbowRgb, PATTERN_MANAGEMENT_SEARCH_MATCH_ALPHA),
                withAlpha(rainbowRgb, PATTERN_MANAGEMENT_SEARCH_MATCH_BG_ALPHA));
    }

    private static int getPatternManagementSearchRainbowRgb() {
        long now = System.currentTimeMillis();
        float hue = (now % PATTERN_MANAGEMENT_SEARCH_HIGHLIGHT_PERIOD_MS)
                / (float) PATTERN_MANAGEMENT_SEARCH_HIGHLIGHT_PERIOD_MS;
        return hsvToRgb(hue, 1.0F, 1.0F);
    }

    private static int withAlpha(int rgb, int alpha255) {
        return ((alpha255 & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }

    private static int hsvToRgb(float h, float s, float v) {
        if (s <= 0.0F) {
            int g = Math.round(v * 255.0F);
            return (g << 16) | (g << 8) | g;
        }
        float hh = (h - (float) Math.floor(h)) * 6.0F;
        int sector = (int) Math.floor(hh);
        float f = hh - sector;
        float p = v * (1.0F - s);
        float q = v * (1.0F - s * f);
        float t = v * (1.0F - s * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> {
                r = v;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = v;
                b = p;
            }
            case 2 -> {
                r = p;
                g = v;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = v;
            }
            case 4 -> {
                r = t;
                g = p;
                b = v;
            }
            default -> {
                r = v;
                g = p;
                b = q;
            }
        }
        return (Math.round(r * 255.0F) << 16)
                | (Math.round(g * 255.0F) << 8)
                | Math.round(b * 255.0F);
    }

    private void drawPatternManagementSlotBox(GuiGraphics guiGraphics, int x, int y, int size,
                                              int borderColor, int backgroundColor) {
        guiGraphics.fill(x - 1, y - 1, x + size + 1, y, borderColor);
        guiGraphics.fill(x - 1, y + size, x + size + 1, y + size + 1, borderColor);
        guiGraphics.fill(x - 1, y, x, y + size, borderColor);
        guiGraphics.fill(x + size, y, x + size + 1, y + size, borderColor);
        guiGraphics.fill(x, y, x + size, y + size, backgroundColor);
    }

    private void drawPatternManagementSlotOutline(GuiGraphics guiGraphics, int x, int y, int size,
                                                  int primaryColor, int secondaryColor, int thickness) {
        if (size <= 1 || thickness <= 0) {
            return;
        }
        for (int i = 0; i < thickness; i++) {
            int left = x - i;
            int top = y - i;
            int right = x + size - 1 + i;
            int bottom = y + size - 1 + i;
            int colorA = (i & 1) == 0 ? primaryColor : secondaryColor;
            int colorB = (i & 1) == 0 ? secondaryColor : primaryColor;
            guiGraphics.hLine(left, right, top, colorA);
            guiGraphics.hLine(left, right, bottom, colorB);
            guiGraphics.vLine(left, top, bottom, colorA);
            guiGraphics.vLine(right, top, bottom, colorB);
        }
    }

    private boolean shouldHighlightFocusedPatternSlot(long providerId, int slot) {
        return focusedPatternProviderId == providerId
                && focusedPatternProviderSlot == slot
                && System.currentTimeMillis() <= focusedPatternProviderUntilMs;
    }

    private boolean shouldHighlightPatternManagementSearchResult(long providerId, int slot) {
        return WcwtClientConfig.patternManagementSearchHighlight()
                && patternManageSearchField != null
                && !patternManageSearchField.getValue().trim().isEmpty()
                && patternManagementSearchHighlightSlots.contains(new PatternManagementSlotKey(providerId, slot));
    }

    private void scrollPatternManagementToProvider(long providerId, int slot) {
        if (patternManagementScrollbar == null) {
            return;
        }
        int targetRow = -1;
        int providerHeaderRow = -1;
        for (int i = 0; i < patternManagementRows.size(); i++) {
            var row = patternManagementRows.get(i);
            if (row instanceof PatternManagementHeaderRow header && header.containsProvider(providerId)) {
                providerHeaderRow = i;
                if (slot < 0) {
                    targetRow = i;
                    break;
                }
                continue;
            }
            if (row instanceof PatternManagementSlotsRow slotsRow
                     && slotsRow.entry().providerId() == providerId
                     && slotsRow.slots().contains(slot)) {
                targetRow = i;
                break;
            }
        }
        if (targetRow < 0) {
            targetRow = providerHeaderRow;
        }
        if (targetRow < 0) {
            return;
        }
        int current = patternManagementScrollbar.getCurrentScroll();
        int desired = current;
        if (targetRow < current) {
            desired = targetRow;
        } else if (targetRow >= current + patternManagementVisibleRowCount(current)) {
            desired = targetRow;
        }
        int clampedDesired = Math.max(0, Math.min(desired, patternManagementMaxScroll()));
        if (clampedDesired != current) {
            patternManagementScrollbar.setCurrentScroll(clampedDesired);
            patternProviderSlotLayoutDirty = true;
            panelSlotActivityDirty = true;
        }
    }

    private void renderPatternManagementToggleButton(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                                     int iconU, int iconV, ResourceLocation iconTexture,
                                                     int iconTextureWidth, int iconTextureHeight,
                                                     int mouseX, int mouseY, boolean active) {
        boolean hover = mouseX >= leftPos + rect.left() && mouseX < leftPos + rect.left() + rect.width()
                && mouseY >= topPos + rect.top() && mouseY < topPos + rect.top() + rect.height();
        int pressOffsetY = (hover || active) ? BUTTON_PRESS_OFFSET_Y : 0;
        int bgU = (hover || active) ? 42 : 28;
        int bgV = (hover || active) ? 0 : 0;
        guiGraphics.blit(AE2_CHECKBOX_TEXTURE, rect.left(), rect.top(), rect.width(), rect.height(),
                bgU, bgV, 14, 14, 64, 64);
        int iconW = rect.width();
        int iconH = rect.height();
        int iconX = rect.left() + (rect.width() - iconW) / 2;
        int iconY = rect.top() + (rect.height() - iconH) / 2 + pressOffsetY;
        int sourceW = iconTextureWidth == 64 ? 12 : 16;
        int sourceH = iconTextureWidth == 64 ? 12 : 16;
        guiGraphics.blit(iconTexture, iconX, iconY, iconW, iconH, iconU, iconV,
                sourceW, sourceH, iconTextureWidth, iconTextureHeight);
    }

    private void renderPatternManagementUploadToggleButton(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        var rect = patternManagementAutoUploadButton;
        boolean hover = mouseX >= leftPos + rect.left() && mouseX < leftPos + rect.left() + rect.width()
                && mouseY >= topPos + rect.top() && mouseY < topPos + rect.top() + rect.height();
        int bgU = patternManagementUploadEnabled
                ? AE2_RADIO_CHECKED_FOCUS_U
                : hover ? AE2_RADIO_UNCHECKED_FOCUS_U : AE2_RADIO_UNCHECKED_U;
        int bgV = patternManagementUploadEnabled
                ? AE2_RADIO_CHECKED_FOCUS_V
                : hover ? AE2_RADIO_UNCHECKED_FOCUS_V : AE2_RADIO_UNCHECKED_V;
        guiGraphics.blit(AE2_CHECKBOX_TEXTURE, rect.left(), rect.top(), rect.width(), rect.height(),
                bgU, bgV, AE2_RADIO_SIZE, AE2_RADIO_SIZE, 64, 64);
    }

    private void renderPatternManagementTextButton(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                                   int mouseX, int mouseY) {
        boolean hover = mouseX >= leftPos + rect.left() && mouseX < leftPos + rect.left() + rect.width()
                && mouseY >= topPos + rect.top() && mouseY < topPos + rect.top() + rect.height();
        guiGraphics.blit(WCWT_STATES_TEXTURE, rect.left(), rect.top(), rect.width(), rect.height(),
                128, hover ? 193 : 160, 60, 22, 256, 256);
    }

    private void renderPatternManagementButtonText(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                                   Component text, int color, int mouseX, int mouseY) {
        String label = text.getString();
        float scale = WcwtTextRendering.scale(0.75F);
        int textWidth = font.width(label);
        boolean hover = mouseX >= leftPos + rect.left() && mouseX < leftPos + rect.left() + rect.width()
                && mouseY >= topPos + rect.top() && mouseY < topPos + rect.top() + rect.height();
        float x = rect.left() + (rect.width() - textWidth * scale) / 2.0F;
        float y = rect.top() + (rect.height() - font.lineHeight * scale) / 2.0F
                + (hover ? BUTTON_PRESS_OFFSET_Y : 0);
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1.0F);
        guiGraphics.drawString(font, label, 0, 0, color, false);
        pose.popPose();
    }

    private int patternManagementListTop() {
        return patternManagementPage.top();
    }

    private int patternManagementListHeight() {
        return patternManagementPage.height();
    }

    private int patternManagementRowHeight(PatternManagementRow row) {
        return row instanceof PatternManagementHeaderRow
                ? PATTERN_MANAGEMENT_HEADER_ROW_H
                : PATTERN_MANAGEMENT_SLOT_ROW_H;
    }

    private int patternManagementVisibleRowCount(int scroll) {
        int remaining = patternManagementListHeight();
        int count = 0;
        for (int index = scroll; index < patternManagementRows.size(); index++) {
            int height = patternManagementRowHeight(patternManagementRows.get(index));
            boolean slotRow = !(patternManagementRows.get(index) instanceof PatternManagementHeaderRow);
            int needed = slotRow ? Math.max(1, height - 1) : height;
            if (needed > remaining) {
                break;
            }
            remaining -= height;
            count++;
        }
        return Math.max(1, count);
    }

    private int patternManagementMaxScroll() {
        if (cachedPatternManagementMaxScroll < 0) {
            cachedPatternManagementMaxScroll = calculatePatternManagementMaxScroll();
        }
        return cachedPatternManagementMaxScroll;
    }

    private int calculatePatternManagementMaxScroll() {
        int listHeight = patternManagementListHeight();
        if (patternManagementRows.isEmpty() || listHeight <= 0) {
            return 0;
        }
        int totalHeight = 0;
        for (var row : patternManagementRows) {
            totalHeight += patternManagementRowHeight(row);
        }
        if (totalHeight <= listHeight) {
            return 0;
        }
        // Suffix sum from the end: the first row from which the remaining rows fill the list.
        int maxScroll = patternManagementRows.size() - 1;
        int height = 0;
        while (maxScroll > 0) {
            height += patternManagementRowHeight(patternManagementRows.get(maxScroll));
            if (height >= listHeight) {
                break;
            }
            maxScroll--;
        }
        return maxScroll;
    }

    private int patternManagementRowY(int scroll, int visibleRow) {
        int rowY = patternManagementListTop();
        for (int index = 0; index < visibleRow; index++) {
            int rowIndex = scroll + index;
            if (rowIndex < 0 || rowIndex >= patternManagementRows.size()) {
                break;
            }
            rowY += patternManagementRowHeight(patternManagementRows.get(rowIndex));
        }
        return rowY;
    }

    private int patternManagementVisibleRowAt(int relY, int scroll) {
        int rowY = patternManagementListTop();
        int listBottom = rowY + patternManagementListHeight();
        if (relY < rowY || relY >= listBottom) {
            return -1;
        }
        for (int visibleRow = 0; ; visibleRow++) {
            int rowIndex = scroll + visibleRow;
            if (rowIndex < 0 || rowIndex >= patternManagementRows.size()) {
                return -1;
            }
            int height = patternManagementRowHeight(patternManagementRows.get(rowIndex));
            if (relY < rowY + height) {
                return visibleRow;
            }
            rowY += height;
            if (rowY >= listBottom) {
                return -1;
            }
        }
    }

    private EditBox createPatternManagementTextField(ExtendedPanelLayout.Rect rect, Component placeholder) {
        int x = leftPos + rect.left();
        int y = topPos + rect.top();
        EditBox field;
        if (PlusPresence.available()) {
            field = PlusMappingClient.createTextField(getStyle(), font, x, y, rect.width(), rect.height(), placeholder);
        } else {
            var fallback = new WcwtScaledPlaceholderTextField(getStyle(), font, x, y, rect.width(), rect.height());
            fallback.setPlaceholder(placeholder);
            fallback.setBordered(false);
            fallback.setMaxLength(64);
            fallback.setTextColor(0xFFFFFF);
            fallback.setSelectionColor(0xFF000080);
            field = fallback;
        }
        field.setVisible(true);
        addRenderableWidget(field);
        return field;
    }

    private void relayoutPatternManagementTextFields() {
        String searchValue = patternManageSearchField != null
                ? patternManageSearchField.getValue()
                : (pendingInitialPatternManageSearch != null ? pendingInitialPatternManageSearch : "");
        String mappingValue = patternManageMappingField != null
                ? patternManageMappingField.getValue()
                : (pendingInitialPatternManageMapping != null ? pendingInitialPatternManageMapping : "");
        pendingInitialPatternManageSearch = null;
        pendingInitialPatternManageMapping = null;
        if (patternManageSearchField != null) {
            removeWidget(patternManageSearchField);
        }
        if (patternManageMappingField != null) {
            removeWidget(patternManageMappingField);
        }
        patternManageSearchField = createPatternManagementTextField(patternManagementSearchFieldRect,
                Component.translatable("gui.wcwt.pattern_management.provider_search"));
        patternManageSearchField.setValue(searchValue);
        patternManageSearchField.setResponder(str -> onPatternManagementSearchChanged());
        patternManageMappingField = createPatternManagementTextField(patternManagementMappingFieldRect,
                Component.translatable("gui.wcwt.pattern_management.mapping_input"));
        patternManageMappingField.setValue(mappingValue);
    }

    private void renderBatchProcessingLabels(GuiGraphics guiGraphics, int color) {
        String multiplierLabel = Component.translatable("gui.wcwt.batch.pattern_multiplier").getString();
        if (WcwtTextRendering.isEnglish()) {
            drawCenteredScaledText(guiGraphics, multiplierLabel, 17, imageHeight - 125, color, 0.75F);
        } else {
            drawScaledVerticalText(guiGraphics, multiplierLabel, 13, imageHeight - 136, color, 0.875F);
        }
        WcwtTextRendering.drawString(guiGraphics, font, Component.translatable("gui.wcwt.batch.item_substitution"),
                108, imageHeight - 131, color, false);
        WcwtTextRendering.drawString(guiGraphics, font, Component.translatable("gui.wcwt.batch.fluid_substitution"),
                108, imageHeight - 113, color, false);
    }

    private void drawCenteredScaledText(GuiGraphics guiGraphics, String text, int centerX, int y,
                                          int color, float baseScale) {
        float renderedScale = WcwtTextRendering.scale(baseScale);
        float x = centerX - font.width(text) * renderedScale / 2.0F;
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(renderedScale, renderedScale, 1.0F);
        guiGraphics.drawString(font, text, 0, 0, color, false);
        pose.popPose();
    }


    private void drawScaledVerticalText(GuiGraphics guiGraphics, String text, int x, int y, int color, float scale) {
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        float renderedScale = WcwtTextRendering.scale(scale);
        pose.scale(renderedScale, renderedScale, 1.0F);
        // 缩小后也按缩小后的字高排布，避免视觉上字符间隙被放大。
        int step = 8;
        for (int i = 0; i < text.length(); i++) {
            guiGraphics.drawString(font, text.substring(i, i + 1), 0, i * step, color, false);
        }
        pose.popPose();
    }

    private void renderBatchPropertyButton(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                           boolean selected, int mouseX, int mouseY) {
        boolean hover = mouseX >= leftPos + rect.left() && mouseX < leftPos + rect.left() + rect.width()
                && mouseY >= topPos + rect.top() && mouseY < topPos + rect.top() + rect.height();
        int pressOffsetY = (hover || selected) ? BUTTON_PRESS_OFFSET_Y : 0;
        int bgU = selected ? AE2_RADIO_CHECKED_FOCUS_U
                : hover ? AE2_RADIO_UNCHECKED_FOCUS_U : AE2_RADIO_UNCHECKED_U;
        int bgV = selected ? AE2_RADIO_CHECKED_FOCUS_V
                : hover ? AE2_RADIO_UNCHECKED_FOCUS_V : AE2_RADIO_UNCHECKED_V;
        guiGraphics.blit(AE2_CHECKBOX_TEXTURE, rect.left(), rect.top() + pressOffsetY, rect.width(), rect.height(),
                bgU, bgV, AE2_RADIO_SIZE, AE2_RADIO_SIZE, 64, 64);
    }

    private void renderPatternManagementButton(GuiGraphics guiGraphics, int x, int y,
                                               int normalU, int normalV, int hoverU, int hoverV,
                                               int w, int h, ResourceLocation iconTexture, int iconU, int iconV,
                                               int iconW, int iconH, int iconTextureWidth, int iconTextureHeight,
                                               int mouseX, int mouseY, int iconOffsetX, int iconOffsetY) {
        boolean hover = mouseX >= leftPos + x && mouseX < leftPos + x + w
                && mouseY >= topPos + y && mouseY < topPos + y + h;
        int pressOffsetY = hover ? BUTTON_PRESS_OFFSET_Y : 0;
        guiGraphics.blit(WCWT_STATES_TEXTURE, x, y, w, h, hover ? hoverU : normalU, hover ? hoverV : normalV,
                Math.min(w, 23), Math.min(h, 16), 256, 256);
        if (iconTexture != null) {
            int drawIconW = Math.min(iconW, w);
            int drawIconH = Math.min(iconH, h);
            int iconX = x + (w - drawIconW) / 2 + iconOffsetX;
            int iconY = y + (h - drawIconH) / 2 + iconOffsetY + pressOffsetY;
            guiGraphics.blit(iconTexture, iconX, iconY, drawIconW, drawIconH, iconU, iconV, iconW, iconH,
                    iconTextureWidth, iconTextureHeight);
        }
    }

    private void renderPatternManagementHighlightButton(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect) {
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 3);
        guiGraphics.blit(EAE_ICONS_TEXTURE, rect.left(), rect.top(),
                PATTERN_MANAGEMENT_HIGHLIGHT_ICON_W, PATTERN_MANAGEMENT_HIGHLIGHT_ICON_H,
                PATTERN_MANAGEMENT_HIGHLIGHT_ICON_U, PATTERN_MANAGEMENT_HIGHLIGHT_ICON_V,
                PATTERN_MANAGEMENT_HIGHLIGHT_ICON_SRC_W, PATTERN_MANAGEMENT_HIGHLIGHT_ICON_SRC_H, 64, 64);
        pose.popPose();
    }

    private void renderPatternManagementButtonIcon(GuiGraphics guiGraphics, ExtendedPanelLayout.Rect rect,
                                                   int normalU, int normalV, int hoverU, int hoverV,
                                                   ResourceLocation iconTexture, int iconU, int iconV,
                                                   int iconW, int iconH, int iconTextureWidth, int iconTextureHeight,
                                                   int mouseX, int mouseY) {
        renderPatternManagementButton(guiGraphics, rect.left(), rect.top(), normalU, normalV, hoverU, hoverV,
                rect.width(), rect.height(), iconTexture, iconU, iconV, iconW, iconH,
                iconTextureWidth, iconTextureHeight, mouseX, mouseY, 0, 0);
    }

    private ExtendedPanelLayout.Rect rowButton(ExtendedPanelLayout.Rect rect, int rowY) {
        return new ExtendedPanelLayout.Rect(rect.left(), rowY + rect.top() + PATTERN_MANAGEMENT_HEADER_Y_OFFSET,
                rect.width(), rect.height());
    }

    private ExtendedPanelLayout.Rect slotRowButton(ExtendedPanelLayout.Rect rect, int rowY) {
        return new ExtendedPanelLayout.Rect(rect.left(), rowY + rect.top() + PATTERN_MANAGEMENT_SLOT_Y_OFFSET,
                rect.width(), rect.height());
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
        if (DEBUG_SLOT_HIT) {
            logSlotHitDebug(mouseX, mouseY, button, "before");
        }
        if (this.minecraft.options.keyPickItem.matchesMouse(button)) {
            var slot = getSlotAt(mouseX, mouseY);
            if (menu.canModifyAmountForSlot(slot)) {
                var currentStack = GenericStack.fromItemStack(slot.getItem());
                if (currentStack != null) {
                    var screen = new WcwtSetProcessingPatternAmountSubScreen(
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
        if (button == 1) {
            // AETextField 使用屏幕绝对坐标，须与 MEStorageScreen 一致使用 isMouseOver（而非 GUI 相对坐标）
            if (patternManageSearchField != null && patternManageSearchField.isMouseOver(mouseX, mouseY)) {
                patternManageSearchField.setValue("");
                return true;
            }
            if (patternManageMappingField != null && patternManageMappingField.isMouseOver(mouseX, mouseY)) {
                patternManageMappingField.setValue("");
                return true;
            }
        }
        // Select the visible provider slot before the standard container click updates its state.
        if (button == 0 || button == 1) {
            preparePatternProviderSlotClick(mouseX, mouseY);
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
                    playPatternManagementClickSound();
                    return true;
                }
            }
        }
        if (toolboxPanel != null && toolboxPanel.isVisible()) {
            if (toolboxPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if ((toolkitPanel != null && toolkitPanel.isVisible()) || isToolkitExpandedInManagementArea()) {
            if (handleToolkitMemoryClick(mouseX, mouseY, button)) {
                return true;
            }
            if (toolkitPanel != null && toolkitPanel.isVisible()
                    && toolkitPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
            if (button == 0 && tryAeNetworkToolkitSlotDoubleDeposit(mouseX, mouseY)) {
                return true;
            }
        }
        if (resonatingLightningPatternCodingPanel != null && resonatingLightningPatternCodingPanel.isVisible()) {
            if (resonatingLightningPatternCodingPanel.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (drivePanel != null && drivePanel.isVisible() && drivePanel.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && handlePatternManagementClick(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && handleStonecuttingRecipeClick(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && handleManualStonecutterRecipeClick(mouseX, mouseY)) {
            return true;
        }
        if (button == 0) {
            Slot clickedSlot = getPlayerInventorySlotAt(mouseX, mouseY);
            if (handleQuickPatternProviderInsert(clickedSlot)) {
                return true;
            }
        }
        if (button == 0 && patternSelectionLockedMode) {
            var cacheSlots = getPatternCacheSlots();
            for (int i = 0; i < cacheSlots.size(); i++) {
                var slot = cacheSlots.get(i);
                if (slot != null && slot.getItem() != null
                        && relX >= slot.x && relX < slot.x + 16
                        && relY >= slot.y && relY < slot.y + 16) {
                    if (menu.trySelectPatternForAdvancedCodingFromCacheSlot(i)) {
                        selectedPatternCacheIndex = i;
                        PacketDistributor.sendToServer(new PatternSelectionPacket(i));
                        return true;
                    }
                }
            }
        }
        
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (DEBUG_SLOT_HIT) {
            logSlotHitDebug(mouseX, mouseY, button, handled ? "after-handled" : "after-pass");
        }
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

    private void logSlotHitDebug(double mouseX, double mouseY, int button, String stage) {
        Slot slot = getSlotAt(mouseX, mouseY);
        int menuPos = slot == null ? -1 : menu.slots.indexOf(slot);
        var semantic = slot == null ? null : menu.getSlotSemantic(slot);
        String semanticName = semantic == null ? "<null>" : semantic.toString();
        String slotDesc = slot == null
                ? "<none>"
                : "menuPos=" + menuPos + ",slotIdx=" + slot.index + ",x=" + slot.x + ",y=" + slot.y + ",semantic=" + semanticName
                        + ",stack=" + describeSlotHitStack(slot.getItem());
        String upgradesBounds = upgradesPanel == null
                ? "<none>"
                : "x=" + upgradesPanel.getBounds().getX()
                        + ",y=" + upgradesPanel.getBounds().getY()
                        + ",w=" + upgradesPanel.getBounds().getWidth()
                        + ",h=" + upgradesPanel.getBounds().getHeight();
        WcwtMod.LOGGER.info(
                "WCWT slot hit debug: stage={}, mouseX={}, mouseY={}, relX={}, relY={}, button={}, slot={}, upgradesBounds={}",
                stage,
                String.format(java.util.Locale.ROOT, "%.2f", mouseX),
                String.format(java.util.Locale.ROOT, "%.2f", mouseY),
                String.format(java.util.Locale.ROOT, "%.2f", mouseX - leftPos),
                String.format(java.util.Locale.ROOT, "%.2f", mouseY - topPos),
                button,
                slotDesc,
                upgradesBounds);
    }

    private static String describeSlotHitStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "<empty>";
        }
        var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.getCount() + "x" + (key == null ? stack.getItem().toString() : key.toString());
    }

    @IPNIgnore
    private static class WcwtSetProcessingPatternAmountSubScreen extends
            appeng.client.gui.AESubScreen<WirelessComprehensiveWorkTerminalMenu, WirelessComprehensiveWorkTerminalScreen> {
        private final NumberEntryWidget amount;
        private final GenericStack currentStack;
        private final java.util.function.Consumer<GenericStack> setter;

        WcwtSetProcessingPatternAmountSubScreen(WirelessComprehensiveWorkTerminalScreen parent,
                                                GenericStack currentStack,
                                                java.util.function.Consumer<GenericStack> setter) {
            super(parent, "/screens/set_processing_pattern_amount.json");
            this.currentStack = currentStack;
            this.setter = setter;

            widgets.addButton("save", Component.translatable("gui.ae2.Set"), btn -> confirm());
            var icon = getMenu().getHost().getMainMenuIcon();
            widgets.add("back", new TabButton(Icon.BACK, icon.getHoverName(), btn -> returnToParent()));

            this.amount = widgets.addNumberEntryWidget("amountToStock", NumberEntryType.of(currentStack.what()));
            this.amount.setLongValue(currentStack.amount());
            this.amount.setMaxValue(getMaxAmount());
            this.amount.setTextFieldStyle(style.getWidget("amountToStockInput"));
            this.amount.setMinValue(0);
            this.amount.setHideValidationIcon(true);
            this.amount.setOnConfirm(this::confirm);

            addClientSideSlot(new ClientDisplaySlot(currentStack), SlotSemantics.MACHINE_OUTPUT);
        }

        @Override
        protected void init() {
            super.init();
            setSlotsHidden(SlotSemantics.TOOLBOX, true);
            removeInjectedSortButtons();
        }

        @Override
        protected void updateBeforeRender() {
            super.updateBeforeRender();
            removeInjectedSortButtons();
        }

        private void removeInjectedSortButtons() {
            var toRemove = new java.util.ArrayList<net.minecraft.client.gui.components.events.GuiEventListener>();
            for (var child : new java.util.ArrayList<>(children())) {
                if (child instanceof net.minecraft.client.gui.components.Button button) {
                    int x = button.getX() - leftPos;
                    int y = button.getY() - topPos;
                    boolean inDialog = x >= 0 && y >= 0 && x + button.getWidth() <= imageWidth && y + button.getHeight() <= imageHeight;
                    boolean isAeOwnButton = child instanceof appeng.client.gui.widgets.TabButton
                            || child instanceof appeng.client.gui.widgets.AE2Button;
                    if (inDialog && !isAeOwnButton) {
                        toRemove.add(child);
                    }
                }
            }
            toRemove.forEach(this::removeWidget);
        }

        private void confirm() {
            this.amount.getLongValue().ifPresent(newAmount -> {
                newAmount = Longs.constrainToRange(newAmount, 0, getMaxAmount());
                if (newAmount <= 0) {
                    setter.accept(null);
                } else {
                    setter.accept(new GenericStack(currentStack.what(), newAmount));
                }
                returnToParent();
            });
        }

        private long getMaxAmount() {
            return 999999L * (long) currentStack.what().getAmountPerUnit();
        }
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
        if (patternManageSearchField != null && patternManageSearchField.isFocused()
                && patternManageSearchField.charTyped(codePoint, modifiers)) {
            return true;
        }
        if (patternManageMappingField != null && patternManageMappingField.isFocused()
                && patternManageMappingField.charTyped(codePoint, modifiers)) {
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
        if ((patternManageSearchField != null && patternManageSearchField.isFocused()
                && patternManageSearchField.keyPressed(keyCode, scanCode, modifiers))
                || (patternManageMappingField != null && patternManageMappingField.isFocused()
                && patternManageMappingField.keyPressed(keyCode, scanCode, modifiers))) {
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

    private boolean handlePatternManagementClick(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);

        if (WcwtPracticeClient.inRoom()) {
            if (inRect(relX, relY, patternManagementAddButton)) {
                PacketDistributor.sendToServer(new WcwtPracticePacket.Request(WcwtPracticePacket.Action.MAP, false,
                        currentPatternManagementSearchText(), patternManageMappingField.getValue()));
                return true;
            }
            if (inRect(relX, relY, patternManagementDeleteButton) || inRect(relX, relY, patternManagementReloadButton)
                    || inRect(relX, relY, patternManagementCancelButton)) {
                return true;
            }
        }
        if (inRect(relX, relY, patternManagementAddButton)) {
            playPatternManagementClickSound();
            String searchText = patternManageSearchField != null ? patternManageSearchField.getValue() : "";
            String mappingText = patternManageMappingField != null ? patternManageMappingField.getValue() : "";
            boolean localMappingAdded = updateClientMappingAdd(searchText, mappingText);
            displayPatternManagementMessage(Component.translatable(localMappingAdded
                    ? "gui.wcwt.pattern_management.mapping_added"
                    : "gui.wcwt.pattern_management.mapping_failed"));
            if (localMappingAdded && patternManageSearchField != null) {
                patternManageSearchField.setValue(mappingText.trim());
                resolvedPatternManagementSearchText = resolveClientProviderSearchText(mappingText);
            }
            refreshPatternProviders();
            clearPatternManagementMappingField();
            return true;
        }
        if (!collapsedLayout && inRect(relX, relY, patternManagementReloadButton)) {
            playPatternManagementClickSound();
            ExtendedAePlusUploadCompat.loadRecipeTypeNames();
            onPatternManagementSearchChanged();
            displayPatternManagementMessage(Component.translatable("gui.wcwt.pattern_management.mapping_reloaded"));
            return true;
        }
        if (inRect(relX, relY, patternManagementDeleteButton)) {
            playPatternManagementClickSound();
            String mappingText = patternManageMappingField != null ? patternManageMappingField.getValue() : "";
            int removed = ExtendedAePlusUploadCompat.removeMappingsByCnValue(mappingText);
            onPatternManagementSearchChanged();
            displayPatternManagementMessage(Component.translatable(
                    "gui.wcwt.pattern_management.mapping_deleted", removed));
            clearPatternManagementMappingField();
            return true;
        }
        if (inRect(relX, relY, patternManagementCancelButton)) {
            playPatternManagementClickSound();
            if (PlusPresence.available()) {
                minecraft.setScreen(PlusMappingClient.openMappingScreen(this));
                return true;
            }
            if (patternManageSearchField != null) {
                patternManageSearchField.setValue("");
            }
            if (patternManageMappingField != null) {
                patternManageMappingField.setValue("");
            }
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
            return true;
        }
        if (inRect(relX, relY, patternManagementDisplayModeButton)) {
            playPatternManagementClickSound();
            patternManagementDisplayMode = patternManagementDisplayMode.next();
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
            sendPatternManagementSettings();
            return true;
        }
        if (inRect(relX, relY, patternManagementDisplaySlotsButton)) {
            playPatternManagementClickSound();
            patternManagementShowSlots = !patternManagementShowSlots;
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
            sendPatternManagementSettings();
            return true;
        }
        if (inRect(relX, relY, patternManagementAutoUploadButton)) {
            playPatternManagementClickSound();
            patternManagementUploadEnabled = !patternManagementUploadEnabled;
            sendPatternManagementSettings();
            return true;
        }
        if (inRect(relX, relY, patternManagementSearchModeButton)) {
            playPatternManagementClickSound();
            patternManagementSearchMode = patternManagementSearchMode.next();
            rebuildPatternManagementRows();
            patternProviderSlotLayoutDirty = true;
            refreshPatternProviders();
            sendPatternManagementSettings();
            return true;
        }
        if (!collapsedLayout && inRect(relX, relY, batchItemReplacementButton)) {
            playPatternManagementClickSound();
            batchItemSubstitutions = !batchItemSubstitutions;
            PacketDistributor.sendToServer(new PatternModePacket(
                    PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS, batchItemSubstitutions));
            return true;
        }
        if (!collapsedLayout && inRect(relX, relY, batchFluidReplacementButton)) {
            playPatternManagementClickSound();
            batchFluidSubstitutions = !batchFluidSubstitutions;
            PacketDistributor.sendToServer(new PatternModePacket(
                    PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS, batchFluidSubstitutions));
            return true;
        }

        if (handlePatternManagementHeaderButtonClick(relX, relY)) {
            return true;
        }

        var hit = getPatternManagementHeaderAt(relX, relY);
        if (hit != null) {
            selectedPatternProviderId = hit.header().firstEntry().providerId();
            selectedPatternProviderSlot = -1;
            return true;
        }

        return false;
    }

    private boolean handlePatternManagementHeaderButtonClick(int relX, int relY) {
        var hit = getPatternManagementHeaderButtonAt(relX, relY);
        if (hit == null) {
            return false;
        }

        selectedPatternProviderId = hit.entry().providerId();
        selectedPatternProviderSlot = -1;
        playPatternManagementClickSound();
        refreshPatternProviders();
        switch (hit.button()) {
            case UPLOAD -> sendPatternManagementAction(PatternManagementActionPacket.Action.UPLOAD_CACHE_SLOT,
                    hit.entry().providerId(), -1);
            case UI -> {
                clearPatternManagementMappingField();
                sendPatternManagementOpenUi(hit.entry());
            }
            case HIGHLIGHT -> highlightPatternProvider(hit.entry());
        }
        return true;
    }

    private void clearPatternManagementMappingField() {
        if (patternManageMappingField != null) {
            patternManageMappingField.setValue("");
        }
    }

    private boolean updateClientMappingAdd(String searchText, String mappingText) {
        String search = searchText == null ? "" : searchText.trim();
        String mapping = mappingText == null ? "" : mappingText.trim();
        if (search.isEmpty() || mapping.isEmpty()) {
            return false;
        }
        return ExtendedAePlusUploadCompat.addOrUpdateRecipeTypeMapping(search, mapping);
    }

    private void displayPatternManagementMessage(Component message) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }

    private void playPatternManagementClickSound() {
        Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /**
     * Shift 在样板管理与背包间快移样板时的音效，贴近物品进出容器而非按钮点击。
     *
     * @param intoNetwork true：背包 → 样板供应器；false：供应器槽 → 背包
     */
    private void playPatternManagementItemTransferSound(boolean intoNetwork) {
        Minecraft mc = Minecraft.getInstance();
        float pitch = intoNetwork ? 1.06F : 0.92F;
        var sound = intoNetwork ? SoundEvents.BUNDLE_INSERT : SoundEvents.ITEM_PICKUP;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    /**
     * 与 {@link PatternManagementActionPacket} 中列表顺序一致的有效 1-based id。
     *
     * <p>仅复用当前可见区域内的选择或聚焦，避免滚动/筛选后仍把样板塞入上一次操作过的供应器；
     * 否则回退到当前滚动页里首个可见的供应器。
     */
    private long quickInsertTargetProviderId() {
        if (isPatternProviderVisible(selectedPatternProviderId)) {
            return selectedPatternProviderId;
        }
        if (isPatternProviderVisible(focusedPatternProviderId)) {
            return focusedPatternProviderId;
        }
        return getFirstVisiblePatternProviderId();
    }

    private boolean isPatternProviderVisible(long providerId) {
        if (providerId <= 0 || patternManagementRows.isEmpty() || patternManagementListHeight() <= 0) {
            return false;
        }
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRows = patternManagementVisibleRowCount(scroll);
        int end = Math.min(patternManagementRows.size(), scroll + visibleRows);
        for (int rowIndex = scroll; rowIndex < end; rowIndex++) {
            var row = patternManagementRows.get(rowIndex);
            if (row instanceof PatternManagementHeaderRow header
                    && header.firstEntry().providerId() == providerId) {
                return true;
            }
            if (row instanceof PatternManagementSlotsRow slotsRow
                    && slotsRow.entry().providerId() == providerId) {
                return true;
            }
        }
        return false;
    }

    private long getFirstVisiblePatternProviderId() {
        if (patternManagementRows.isEmpty() || patternManagementListHeight() <= 0) {
            return -1L;
        }

        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRows = patternManagementVisibleRowCount(scroll);
        int end = Math.min(patternManagementRows.size(), scroll + visibleRows);
        for (int rowIndex = scroll; rowIndex < end; rowIndex++) {
            var row = patternManagementRows.get(rowIndex);
            if (row instanceof PatternManagementHeaderRow header) {
                return header.firstEntry().providerId();
            }
            if (row instanceof PatternManagementSlotsRow slotsRow) {
                return slotsRow.entry().providerId();
            }
        }
        return -1L;
    }

    private void sendPatternManagementAction(PatternManagementActionPacket.Action action, long providerId, int cacheSlot) {
        sendPatternManagementAction(
                action,
                providerId,
                cacheSlot,
                resolvedPatternManagementSearchTextForRequest(),
                patternManageMappingField != null ? patternManageMappingField.getValue() : "");
    }

    private void sendPatternManagementAction(PatternManagementActionPacket.Action action, long providerId, int cacheSlot,
                                             String searchText, String mappingText) {
        String resolvedSearchText = resolveClientProviderSearchText(searchText);
        PacketDistributor.sendToServer(new PatternManagementActionPacket(
                action,
                providerId,
                cacheSlot,
                resolvedSearchText,
                mappingText == null ? "" : mappingText,
                WcwtClientConfig.patternManagementShiftQuickEnabled(),
                false,
                0L,
                "",
                -1));
    }

    private void sendPatternManagementOpenUi(PatternProviderListPacket.Entry entry) {
        boolean hasLocation = entry.pos() != null && entry.dimension() != null;
        PacketDistributor.sendToServer(new PatternManagementActionPacket(
                PatternManagementActionPacket.Action.OPEN_PROVIDER_UI,
                entry.providerId(),
                -1,
                resolvedPatternManagementSearchTextForRequest(),
                "",
                WcwtClientConfig.patternManagementShiftQuickEnabled(),
                hasLocation,
                hasLocation ? entry.pos().asLong() : 0L,
                hasLocation ? entry.dimension().location().toString() : "",
                entry.face() != null ? entry.face().ordinal() : -1));
    }

    private boolean patternManagementShortcutActive() {
        Minecraft mc = Minecraft.getInstance();
        long w = mc.getWindow().getWindow();
        return mc.options.keyShift.isDown()
                || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private void preparePatternProviderSlotClick(double mouseX, double mouseY) {
        if (isToolkitExpandedInManagementArea() || patternProviders.isEmpty()) {
            return;
        }
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        PatternManagementSlotHit slotHit = getPatternManagementSlotAt(relX, relY);
        if (slotHit == null) {
            return;
        }
        selectedPatternProviderId = slotHit.entry().providerId();
        selectedPatternProviderSlot = slotHit.slot();
        updatePatternProviderSlots();
    }

    private boolean tryAeNetworkToolkitSlotDoubleDeposit(double mouseX, double mouseY) {
        var host = menu.getMenuHost();
        if (host == null || host.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.TOOLKIT) {
            return false;
        }
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        Slot hit = null;
        for (Slot slot : menu.getSlots(WcwtSlotSemantics.WCWT_TOOLKIT)) {
            if (!slot.isActive()) {
                continue;
            }
            if (!(slot instanceof WirelessComprehensiveWorkTerminalMenu.ToolkitSlot)) {
                continue;
            }
            if (relX >= slot.x && relX < slot.x + PLAYER_INVENTORY_SLOT_HIT_SIZE
                    && relY >= slot.y && relY < slot.y + PLAYER_INVENTORY_SLOT_HIT_SIZE) {
                if (!slot.getItem().isEmpty()) {
                    return false;
                }
                hit = slot;
                break;
            }
        }
        if (hit == null || !hasNetworkToolForToolkitDeposit()) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (lastAeNetworkToolkitDoubleClickSlot != null && hit == lastAeNetworkToolkitDoubleClickSlot
                && now - lastAeNetworkToolkitDoubleClickMs <= 550L) {
            PacketDistributor.sendToServer(new ToolkitNetworkToolDepositPacket(menu.containerId,
                    ((WirelessComprehensiveWorkTerminalMenu.ToolkitSlot) hit).toolkitLogicalIndex()));
            playPatternManagementClickSound();
            lastAeNetworkToolkitDoubleClickSlot = null;
            lastAeNetworkToolkitDoubleClickMs = 0L;
            return true;
        }
        lastAeNetworkToolkitDoubleClickSlot = hit;
        lastAeNetworkToolkitDoubleClickMs = now;
        return false;
    }

    private boolean hasNetworkToolForToolkitDeposit() {
        if (menu.getCarried().getItem() instanceof appeng.items.tools.NetworkToolItem) {
            return true;
        }
        var player = getMinecraft().player;
        if (player == null) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof appeng.items.tools.NetworkToolItem) {
                return true;
            }
        }
        return false;
    }

    private boolean handleToolkitMemoryClick(double mouseX, double mouseY, int button) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        ExtendedPanelLayout.Rect buttonRect = getActiveToolkitMemoryButtonRect();
        if (button == 0 && buttonRect != null && inRect(relX, relY, buttonRect)) {
            toolkitMemoryMode = !toolkitMemoryMode;
            playPatternManagementClickSound();
            return true;
        }
        if (!toolkitMemoryMode || (button != 0 && button != 1)) {
            return false;
        }
        Slot toolkitSlot = getToolkitSlotAt(mouseX, mouseY);
        if (!(toolkitSlot instanceof WirelessComprehensiveWorkTerminalMenu.ToolkitSlot logicalSlot)) {
            return false;
        }
        int slotIndex = logicalSlot.toolkitLogicalIndex();
        if (button == 0 && toolkitSlot.getItem().isEmpty()) {
            return true;
        }
        PacketDistributor.sendToServer(new ToolkitMemorySlotPacket(menu.containerId, slotIndex, button == 0));
        menu.setToolkitMemorySlot(slotIndex, button == 0);
        playPatternManagementClickSound();
        return true;
    }

    @Nullable
    private Slot getToolkitSlotAt(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        for (Slot slot : getToolkitSlots()) {
            if (!slot.isActive()) {
                continue;
            }
            if (relX >= slot.x && relX < slot.x + PLAYER_INVENTORY_SLOT_HIT_SIZE
                    && relY >= slot.y && relY < slot.y + PLAYER_INVENTORY_SLOT_HIT_SIZE) {
                return slot;
            }
        }
        return null;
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

    private boolean handleQuickPatternProviderInsert(@Nullable Slot slot) {
        if (slot == null
                || !patternManagementShortcutActive()
                || !isPlayerInventorySlot(slot)
                || !slot.hasItem()
                || !appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(slot.getItem())) {
            return false;
        }
        if (DEBUG_REPO) {
            WcwtMod.LOGGER.info(
                    "WCWT repo debug: quick insert trigger menuSlot={} rawSlotIndex={} item={}",
                    menu.slots.indexOf(slot), slot.index, slot.getItem());
        }
        String uploadSearchText = PatternUploadMetadata.getProviderSearchText(slot.getItem());
        if (uploadSearchText == null || uploadSearchText.isBlank()) {
            uploadSearchText = currentPatternManagementSearchText();
        }
        sendPatternManagementAction(
                PatternManagementActionPacket.Action.QUICK_INSERT_FIRST_PROVIDER,
                quickInsertTargetProviderId(),
                menu.slots.indexOf(slot),
                uploadSearchText,
                "");
        playPatternManagementItemTransferSound(true);
        return true;
    }

    private void logRepoViewState(String source, int computedColumns) {
        int repoSlots = 0;
        int visibleEntries = 0;
        int firstRowColumns = 0;
        int firstRepoRowY = Integer.MIN_VALUE;

        for (Slot slot : menu.slots) {
            if (!(slot instanceof RepoSlot)) {
                continue;
            }
            repoSlots++;
            if (slot.hasItem()) {
                visibleEntries++;
            }
            if (firstRepoRowY == Integer.MIN_VALUE) {
                firstRepoRowY = slot.y;
            }
            if (slot.y == firstRepoRowY) {
                firstRowColumns++;
            }
        }

        if (computedColumns < 0) {
            computedColumns = firstRowColumns;
        }

        boolean connected = menu.getLinkStatus().connected();
        if (computedColumns == lastDebugRepoColumns
                && repoSlots == lastDebugRepoSlots
                && visibleEntries == lastDebugRepoVisibleEntries
                && connected == lastDebugRepoConnected) {
            return;
        }

        lastDebugRepoColumns = computedColumns;
        lastDebugRepoSlots = repoSlots;
        lastDebugRepoVisibleEntries = visibleEntries;
        lastDebugRepoConnected = connected;

        WcwtMod.LOGGER.info(
                "WCWT repo debug: source={} connected={} linkStatus={} repoSlots={} firstRowColumns={} visibleEntries={}",
                source,
                connected,
                menu.getLinkStatus(),
                repoSlots,
                computedColumns,
                visibleEntries);
    }

    private PatternManagementHeaderHit getPatternManagementHeaderAt(int relX, int relY) {
        if (isToolkitExpandedInManagementArea()) {
            return null;
        }
        if (relX < patternManagementPage.left()
                || relX >= patternManagementPage.left() + patternManagementPage.width()
                || relY < patternManagementListTop()
                || relY >= patternManagementListTop() + patternManagementListHeight()) {
            return null;
        }
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRow = patternManagementVisibleRowAt(relY, scroll);
        if (visibleRow < 0) {
            return null;
        }
        int rowIndex = scroll + visibleRow;
        if (patternManagementRows.get(rowIndex) instanceof PatternManagementHeaderRow header) {
            return new PatternManagementHeaderHit(header, visibleRow);
        }
        return null;
    }

    private PatternManagementHeaderButtonHit getPatternManagementHeaderButtonAt(int relX, int relY) {
        if (isToolkitExpandedInManagementArea()) {
            return null;
        }
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRows = patternManagementVisibleRowCount(scroll);
        for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
            int rowIndex = scroll + visibleRow;
            if (rowIndex < 0 || rowIndex >= patternManagementRows.size()) {
                break;
            }
            var row = patternManagementRows.get(rowIndex);
            int rowY = patternManagementRowY(scroll, visibleRow);
            if (row instanceof PatternManagementHeaderRow header) {
                if (inRect(relX, relY, rowButton(patternManagementUploadButton, rowY))) {
                    return new PatternManagementHeaderButtonHit(header.firstEntry(), PatternManagementHeaderButton.UPLOAD);
                }
                if (inRect(relX, relY, rowButton(patternManagementUiButton, rowY))) {
                    return new PatternManagementHeaderButtonHit(header.firstEntry(), PatternManagementHeaderButton.UI);
                }
                if (!patternManagementShowSlots
                        && ExtendedAePresence.available()
                        && inRect(relX, relY, rowButton(patternManagementHighlightButton, rowY))) {
                    return new PatternManagementHeaderButtonHit(header.firstEntry(), PatternManagementHeaderButton.HIGHLIGHT);
                }
            } else if (row instanceof PatternManagementSlotsRow slotsRow
                    && ExtendedAePresence.available()
                    && (slotsRow.slots().contains(0) || slotsRow.slots().contains(-1))
                    && inRect(relX, relY, slotRowButton(patternManagementHighlightButton, rowY))) {
                return new PatternManagementHeaderButtonHit(slotsRow.entry(), PatternManagementHeaderButton.HIGHLIGHT);
            }
        }
        return null;
    }

    private PatternManagementSlotHit getPatternManagementSlotAt(int relX, int relY) {
        int listLeft = isToolkitExpandedInManagementArea()
                ? managementToolkitBackgroundRect.left()
                : patternManagementPage.left();
        int listTop = isToolkitExpandedInManagementArea()
                ? managementToolkitBackgroundRect.top()
                : patternManagementListTop();
        int listWidth = isToolkitExpandedInManagementArea()
                ? managementToolkitBackgroundRect.width()
                : patternManagementPage.width();
        int listHeight = isToolkitExpandedInManagementArea()
                ? managementToolkitBackgroundRect.height()
                : patternManagementListHeight();
        if (relX < listLeft
                || relX >= listLeft + listWidth
                || relY < listTop
                || relY >= listTop + listHeight) {
            return null;
        }
        if (isToolkitExpandedInManagementArea()) {
            int columns = getManagementToolkitColumns();
            int visibleRows = getManagementToolkitVisibleRows();
            int visibleRow = (relY - managementToolkitSlotRect.top()) / ToolkitPanel.SLOT_SIZE;
            int visibleCol = (relX - managementToolkitSlotRect.left()) / ToolkitPanel.SLOT_SIZE;
            if (visibleRow < 0 || visibleRow >= visibleRows || visibleCol < 0 || visibleCol >= columns) {
                return null;
            }
            int slotX = managementToolkitSlotRect.left() + visibleCol * ToolkitPanel.SLOT_SIZE;
            int slotY = managementToolkitSlotRect.top() + visibleRow * ToolkitPanel.SLOT_SIZE;
            int hitX = patternManagementSlotHitMinX(slotX);
            int hitY = patternManagementSlotHitMinY(slotY);
            if (relX < hitX || relX >= hitX + PATTERN_MANAGEMENT_SLOT_HIT_SIZE
                    || relY < hitY || relY >= hitY + PATTERN_MANAGEMENT_SLOT_HIT_SIZE) {
                return null;
            }
            int firstSlot = (patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0) * columns;
            int slot = firstSlot + visibleRow * columns + visibleCol;
            return slot >= 0 && slot < getToolkitSlots().size()
                    ? new PatternManagementSlotHit(null, slot)
                    : null;
        }
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRow = patternManagementVisibleRowAt(relY, scroll);
        if (visibleRow < 0) {
            return null;
        }
        int rowIndex = scroll + visibleRow;
        if (rowIndex < 0 || rowIndex >= patternManagementRows.size()) {
            return null;
        }
        if (!(patternManagementRows.get(rowIndex) instanceof PatternManagementSlotsRow row)) {
            return null;
        }
        int relSlotX = relX - patternManagementPage.left();
        int col = relSlotX / PATTERN_MANAGEMENT_SLOT_STEP;
        int slotX = patternManagementPage.left() + col * PATTERN_MANAGEMENT_SLOT_STEP;
        int slotY = patternManagementRowY(scroll, visibleRow) + PATTERN_MANAGEMENT_SLOT_Y_OFFSET;
        int hitX = patternManagementSlotHitMinX(slotX);
        int hitY = patternManagementSlotHitMinY(slotY);
        if (col < 0 || col >= row.slots().size()
                || relX < hitX || relX >= hitX + PATTERN_MANAGEMENT_SLOT_HIT_SIZE
                || relY < hitY || relY >= hitY + PATTERN_MANAGEMENT_SLOT_HIT_SIZE) {
            return null;
        }
        int slot = row.slots().get(col);
        if (slot < 0) {
            slot = firstEmptyProviderSlot(row.entry());
        }
        return slot < 0 ? null : new PatternManagementSlotHit(row.entry(), slot);
    }

    private static boolean inRect(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static boolean inRect(int x, int y, ExtendedPanelLayout.Rect rect) {
        return inRect(x, y, rect.left(), rect.top(), rect.width(), rect.height());
    }

    private void highlightPatternProvider(PatternProviderListPacket.Entry entry) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (entry.pos() == null || entry.dimension() == null) {
            player.displayClientMessage(
                    Component.translatable("gui.wcwt.pattern_management.highlight_missing"), false);
            return;
        }
        if (!ExtendedAePresence.available()
                || !ExtendedAeHighlight.highlight(player, entry.pos(), entry.dimension(), entry.face())) {
            player.displayClientMessage(
                    Component.translatable("gui.wcwt.pattern_management.highlight_failed"), false);
            return;
        }
        if (PlusPresence.available()) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.message.provider.selected", entry.providerId()), true);
        }
    }

    private WirelessComprehensiveWorkTerminalMenu.WcwtCurioSlot getCurioToggleSlotAt(double mouseX, double mouseY) {
        if (curiosPanel == null || !curiosPanel.isVisible()) {
            return null;
        }
        for (var slot : getCurioSlots()) {
            if (slot instanceof WirelessComprehensiveWorkTerminalMenu.WcwtCurioSlot curioSlot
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

    private void syncPracticeSearch() {
        var current = WcwtPracticeClient.state();
        if (patternManageSearchField == null || current.equals(appliedPracticeState)) {
            return;
        }
        appliedPracticeState = current;
        if (current.search().equals(patternManageSearchField.getValue())) {
            onPatternManagementSearchChanged();
        } else {
            patternManageSearchField.setValue(current.search());
        }
        if (current.step() == WcwtPracticeStep.TRANSFER_AGAIN) {
            clearPatternManagementMappingField();
        }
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
            onboardingSavedSearch = patternManageSearchField != null ? patternManageSearchField.getValue() : "";
            onboardingSavedMapping = patternManageMappingField != null ? patternManageMappingField.getValue() : "";
            onboardingMappingDemoActive = true;
        }
        if (patternManageSearchField != null) {
            patternManageSearchField.setValue(searchValue);
        }
        if (patternManageMappingField != null) {
            patternManageMappingField.setValue(mappingValue);
        }
    }

    private void restoreOnboardingDemoFields() {
        if (!onboardingMappingDemoActive) {
            return;
        }
        onboardingMappingDemoActive = false;
        if (patternManageSearchField != null && onboardingSavedSearch != null) {
            patternManageSearchField.setValue(onboardingSavedSearch);
        }
        if (patternManageMappingField != null && onboardingSavedMapping != null) {
            patternManageMappingField.setValue(onboardingSavedMapping);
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
            case ENABLE_UPLOAD -> new Hint("action.enable_upload", practiceRect(patternManagementAutoUploadButton));
            case TRANSFER_IRON, TRANSFER_GOLD, TRANSFER_AGAIN -> WcwtPracticeClient.recipeSearchHint(step);
            case ENCODE_IRON, ENCODE_GOLD -> new Hint("action.encode_upload", widgetRect(encodePatternButton, 2),
                    WcwtPracticeClient.state().target());
            case SAVE_MAPPING -> patternManageMappingField.getValue().strip().equals(WcwtPractice.SECOND_PROVIDER)
                    ? new Hint("action.add_mapping", practiceRect(patternManagementAddButton))
                    : new Hint("action.type_mapping", practiceRect(patternManagementMappingFieldRect), WcwtPractice.SECOND_PROVIDER);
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
        int scroll = patternManagementScrollbar == null ? 0 : patternManagementScrollbar.getCurrentScroll();
        for (int row = 0; row < patternManagementVisibleRowCount(scroll); row++) {
            if (patternManagementRows.get(scroll + row) instanceof PatternManagementHeaderRow) {
                return practiceRect(rowButton(patternManagementUploadButton, patternManagementRowY(scroll, row)));
            }
        }
        return practiceRect(patternManagementPage);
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
            case MGMT_DISPLAY_AND_COMPACT -> {
                int left = patternManagementDisplayModeButton.left() - 2;
                int top = patternManagementDisplayModeButton.top() - 2;
                int right = patternManagementDisplaySlotsButton.left() + patternManagementDisplaySlotsButton.width() + 2;
                int bottom = patternManagementDisplayModeButton.top() + patternManagementDisplayModeButton.height() + 2;
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                        new Rect2i(leftPos + left, topPos + top, Math.max(20, right - left), Math.max(14, bottom - top)),
                        Component.translatable("gui.wcwt.guide.demo.compact_slots"));
            }
            case MGMT_AUTO_UPLOAD_CRAFTING -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    new Rect2i(leftPos + patternManagementAutoUploadButton.left() - 2,
                            topPos + patternManagementAutoUploadButton.top() - 2,
                            patternManagementAutoUploadButton.width() + 4,
                            patternManagementAutoUploadButton.height() + 4));
            case MGMT_SEARCH_AND_PROVIDERS -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.of(
                    new Rect2i(leftPos + patternManagementPage.left() - 2, topPos + patternManagementPage.top() - 2,
                            patternManagementPage.width() + 18, patternManagementPage.height() + 4));
            case EAEP_PROCESSING_UNIQUE -> {
                int top = patternManagementSearchFieldRect.top() - 2;
                int bottom = patternManagementPage.top() + patternManagementPage.height() + 2;
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                        new Rect2i(leftPos + 173, topPos + top, 180, Math.max(48, bottom - top)),
                        Component.translatable("gui.wcwt.guide.demo.unique_upload"));
            }
            case EAEP_MAP_DEMO_1 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + patternManagementSearchFieldRect.left() - 2,
                            topPos + patternManagementSearchFieldRect.top() - 2,
                            patternManagementSearchFieldRect.width() + 4,
                            patternManagementSearchFieldRect.height() + 4),
                    Component.translatable("gui.wcwt.guide.demo.map1"));
            case EAEP_MAP_DEMO_2 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + patternManagementMappingFieldRect.left() - 2,
                            topPos + patternManagementMappingFieldRect.top() - 2,
                            patternManagementMappingFieldRect.width() + 4,
                            patternManagementMappingFieldRect.height() + 4),
                    Component.translatable("gui.wcwt.guide.demo.map2"));
            case EAEP_MAP_DEMO_3 -> com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                    new Rect2i(leftPos + patternManagementAddButton.left() - 2,
                            topPos + patternManagementAddButton.top() - 2,
                            patternManagementAddButton.width() + 4,
                            patternManagementAddButton.height() + 4),
                    Component.translatable("gui.wcwt.guide.demo.map3"));
            case EAEP_MAP_DEMO_4 -> {
                int left = Math.min(patternManagementDeleteButton.left(), patternManagementCancelButton.left()) - 2;
                int top = Math.min(patternManagementDeleteButton.top(), patternManagementCancelButton.top()) - 2;
                int right = Math.max(
                        patternManagementDeleteButton.left() + patternManagementDeleteButton.width(),
                        patternManagementCancelButton.left() + patternManagementCancelButton.width()) + 2;
                int bottom = Math.max(
                        patternManagementDeleteButton.top() + patternManagementDeleteButton.height(),
                        patternManagementCancelButton.top() + patternManagementCancelButton.height()) + 2;
                yield com.lhy.wcwt.client.gui.WcwtOnboardingOverlay.TargetArea.withDemo(
                        new Rect2i(leftPos + left, topPos + top, Math.max(20, right - left), Math.max(14, bottom - top)),
                        Component.translatable("gui.wcwt.guide.demo.map4"));
            }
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
                    toolkitPanel != null && toolkitPanel.isVisible()
                            ? toolkitPanel.getBounds()
                            : (isToolkitExpandedInManagementArea()
                                    ? new Rect2i(leftPos + managementToolkitBackgroundRect.left(),
                                            topPos + managementToolkitBackgroundRect.top(),
                                            managementToolkitBackgroundRect.width(),
                                            managementToolkitBackgroundRect.height())
                                    : extendedRightBarRect()));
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

        var toolkitMemoryTooltip = getToolkitMemoryTooltip(mouseX, mouseY);
        if (toolkitMemoryTooltip != null) {
            guiGraphics.renderTooltip(font, toolkitMemoryTooltip, mouseX, mouseY);
            return;
        }

        ItemStack patternManagementStack = getPatternManagementStackUnderMouse(mouseX, mouseY);
        if (!patternManagementStack.isEmpty()) {
            guiGraphics.renderTooltip(font, patternManagementStack, mouseX, mouseY);
            return;
        }

        Component compactTooltip = getCompactEmptySlotsTooltip(mouseX, mouseY);
        if (compactTooltip != null) {
            guiGraphics.renderTooltip(font, compactTooltip, mouseX, mouseY);
            return;
        }

        var patternTooltip = getPatternManagementTooltip(mouseX, mouseY);
        if (patternTooltip != null) {
            guiGraphics.renderTooltip(font, patternTooltip, mouseX, mouseY);
            return;
        }

        var curioToggleSlot = getCurioToggleSlotAt(mouseX, mouseY);
        if (curioToggleSlot != null) {
            guiGraphics.renderTooltip(font, Component.translatable("gui.curios.toggle"), mouseX, mouseY);
            return;
        }

        if (curiosPanel != null
                && curiosPanel.isVisible()
                && hoveredSlot instanceof WirelessComprehensiveWorkTerminalMenu.WcwtCurioSlot curioSlot
                && getMenu().getCarried().isEmpty()
                && hoveredSlot.getItem().isEmpty()) {
            guiGraphics.renderTooltip(font, Component.literal(getCurioSlotName(curioSlot)), mouseX, mouseY);
            return;
        }

        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Nullable
    private Component getCompactEmptySlotsTooltip(int mouseX, int mouseY) {
        if (!WcwtClientConfig.patternManagementAutoCompactEmptySlots()
                || isToolkitExpandedInManagementArea()) {
            return null;
        }
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        int scroll = patternManagementScrollbar != null ? patternManagementScrollbar.getCurrentScroll() : 0;
        int visibleRow = patternManagementVisibleRowAt(relY, scroll);
        if (visibleRow < 0) {
            return null;
        }
        int rowIndex = scroll + visibleRow;
        if (rowIndex < 0 || rowIndex >= patternManagementRows.size()
                || !(patternManagementRows.get(rowIndex) instanceof PatternManagementSlotsRow row)) {
            return null;
        }
        int col = (relX - patternManagementPage.left()) / PATTERN_MANAGEMENT_SLOT_STEP;
        if (col < 0 || col >= row.slots().size() || row.slots().get(col) >= 0) {
            return null;
        }
        int slotX = patternManagementPage.left() + col * PATTERN_MANAGEMENT_SLOT_STEP;
        int slotY = patternManagementRowY(scroll, visibleRow) + PATTERN_MANAGEMENT_SLOT_Y_OFFSET;
        if (!isMouseOverPatternManagementSlot(mouseX, mouseY, slotX, slotY)) {
            return null;
        }
        int hiddenSlots = Math.max(0, row.entry().inventorySize() - row.entry().slots().size());
        return Component.translatable("gui.wcwt.pattern_management.hidden_slots", hiddenSlots);
    }

    @Nullable
    private Component getToolkitMemoryTooltip(int mouseX, int mouseY) {
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        var buttonRect = getActiveToolkitMemoryButtonRect();
        if (buttonRect != null && inRect(relX, relY, buttonRect)) {
            return Component.translatable(toolkitMemoryMode
                    ? "gui.wcwt.toolkit.memory_mode.enabled"
                    : "gui.wcwt.toolkit.memory_mode.disabled");
        }
        if (!toolkitMemoryMode) {
            return null;
        }
        Slot toolkitSlot = getToolkitSlotAt(mouseX, mouseY);
        if (!(toolkitSlot instanceof WirelessComprehensiveWorkTerminalMenu.ToolkitSlot)) {
            return null;
        }
        return toolkitSlot.getItem().isEmpty()
                ? Component.translatable("gui.wcwt.toolkit.memory_slot.empty")
                : Component.translatable("gui.wcwt.toolkit.memory_slot.set");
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

    private ItemStack getPatternManagementStackUnderMouse(int mouseX, int mouseY) {
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        var hit = getPatternManagementSlotAt(relX, relY);
        if (hit == null) {
            return ItemStack.EMPTY;
        }
        if (isToolkitExpandedInManagementArea()) {
            var toolkitSlots = getToolkitSlots();
            return hit.slot() >= 0 && hit.slot() < toolkitSlots.size()
                    ? toolkitSlots.get(hit.slot()).getItem()
                    : ItemStack.EMPTY;
        }
        return getPatternProviderSlotDisplayStack(hit.entry(), hit.slot());
    }

    private ItemStack getPatternProviderSlotDisplayStack(PatternProviderListPacket.Entry entry, int providerSlot) {
        var visibleSlot = visiblePatternProviderSlots.get(
                new PatternManagementSlotKey(entry.providerId(), providerSlot));
        return visibleSlot != null
                ? visibleSlot.getItem()
                : entry.slots().getOrDefault(providerSlot, ItemStack.EMPTY);
    }

    private Component getPatternManagementTooltip(int mouseX, int mouseY) {
        if (isToolkitExpandedInManagementArea()) {
            return null;
        }
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        if (inRect(relX, relY, patternManagementAddButton)) {
            return Component.translatable("gui.wcwt.pattern_management.add_mapping.tooltip");
        }
        if (!collapsedLayout && inRect(relX, relY, patternManagementReloadButton)) {
            return Component.translatable("gui.wcwt.pattern_management.reload_mapping.tooltip");
        }
        if (inRect(relX, relY, patternManagementDeleteButton)) {
            return Component.translatable("gui.wcwt.pattern_management.delete_mapping.tooltip");
        }
        if (inRect(relX, relY, patternManagementCancelButton)) {
            return Component.translatable("gui.wcwt.pattern_management.cancel.tooltip");
        }
        if (inRect(relX, relY, patternManagementDisplayModeButton)) {
            return Component.translatable("gui.wcwt.pattern_management.display_mode.tooltip",
                    Component.translatable(patternManagementDisplayMode.translationKey()));
        }
        if (inRect(relX, relY, patternManagementDisplaySlotsButton)) {
            return Component.translatable(patternManagementShowSlots
                    ? "gui.expatternprovider.hide_slots"
                    : "gui.expatternprovider.show_slots");
        }
        if (inRect(relX, relY, patternManagementAutoUploadButton)) {
            return Component.translatable(patternManagementUploadEnabled
                    ? "gui.wcwt.pattern_management.auto_upload.enabled"
                    : "gui.wcwt.pattern_management.auto_upload.disabled");
        }
        if (inRect(relX, relY, patternManagementSearchModeButton)) {
            return Component.translatable("gui.wcwt.pattern_management.search_mode.tooltip",
                    Component.translatable(patternManagementSearchMode.translationKey()));
        }
        if (!collapsedLayout && inRect(relX, relY, batchItemReplacementButton)) {
            return Component.translatable(batchItemSubstitutions
                    ? "gui.tooltips.ae2.SubstitutionsOn"
                    : "gui.tooltips.ae2.SubstitutionsOff");
        }
        if (!collapsedLayout && inRect(relX, relY, batchFluidReplacementButton)) {
            return Component.translatable(batchFluidSubstitutions
                    ? "gui.tooltips.ae2.SubstitutionsOn"
                    : "gui.tooltips.ae2.SubstitutionsOff");
        }
        var buttonHit = getPatternManagementHeaderButtonAt(relX, relY);
        if (buttonHit != null) {
            return switch (buttonHit.button()) {
                case UPLOAD -> Component.translatable("gui.wcwt.pattern_management.upload.tooltip");
                case UI -> Component.translatable("gui.wcwt.pattern_management.open_ui.tooltip");
                case HIGHLIGHT -> Component.translatable("gui.extendedae.ex_pattern_access_terminal.tooltip.03");
            };
        }
        var hit = getPatternManagementHeaderAt(relX, relY);
        if (hit == null) {
            return null;
        }
        return hit.header().displayName();
    }

    private boolean isToolkitExpandedInManagementArea() {
        return WcwtClientConfig.expandToolkitInManagementArea()
                && menu.getMenuHost() != null
                && menu.getMenuHost().getCurrentExtendedUI() == IExtendedUIHost.ExtendedUIType.TOOLKIT;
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

    private int getManagementToolkitColumns() {
        return 9;
    }

    private int getManagementToolkitVisibleRows() {
        return Math.max(1, managementToolkitBackgroundRect.height() / ToolkitPanel.SLOT_SIZE);
    }

    private static String getCurioSlotName(WirelessComprehensiveWorkTerminalMenu.WcwtCurioSlot slot) {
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
        if (scrollY != 0 && patternManagementScrollbar != null && patternManagementScrollbar.isVisible()
                && isMouseOverPatternManagement(mouseX, mouseY)
                && patternManagementScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            patternProviderSlotLayoutDirty = true;
            panelSlotActivityDirty = true;
            return true;
        }
        if (scrollY != 0 && curiosScrollbar != null && curiosScrollbar.isVisible()
                && isMouseOverCuriosPanel(mouseX, mouseY)
                && curiosScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            panelSlotActivityDirty = true;
            return true;
        }
        if (scrollY != 0 && toolkitScrollbar != null && toolkitScrollbar.isVisible()
                && isMouseOverToolkitPanel(mouseX, mouseY)
                && toolkitScrollbar.onMouseWheel(
                        new Point((int) Math.round(mouseX - leftPos), (int) Math.round(mouseY - topPos)), scrollY)) {
            panelSlotActivityDirty = true;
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

    private boolean isMouseOverPatternManagement(double mouseX, double mouseY) {
        int relX = (int) Math.round(mouseX - leftPos);
        int relY = (int) Math.round(mouseY - topPos);
        var activeRect = isToolkitExpandedInManagementArea() ? managementToolkitBackgroundRect : patternManagementPage;
        int extraRight = isToolkitExpandedInManagementArea() ? 0 : 16;
        return relX >= activeRect.left()
                && relX < activeRect.left() + activeRect.width() + extraRight
                && relY >= activeRect.top()
                && relY < activeRect.top() + activeRect.height();
    }
    
    @Override
    public void onClose() {
        super.onClose();
    }

    private sealed interface PatternManagementRow permits PatternManagementHeaderRow, PatternManagementSlotsRow {
    }

    private record PatternManagementHeaderRow(PatternContainerGroup group,
                                              List<PatternProviderListPacket.Entry> entries)
            implements PatternManagementRow {
        private PatternProviderListPacket.Entry firstEntry() {
            return entries.get(0);
        }

        private Component displayName() {
            String mappedName = firstEntry().mappedDisplayName();
            if (mappedName != null && !mappedName.isBlank()) {
                return Component.literal(mappedName);
            }
            return group.name();
        }

        private boolean containsProvider(long providerId) {
            return entries.stream().anyMatch(entry -> entry.providerId() == providerId);
        }
    }

    private record PatternManagementSlotsRow(PatternProviderListPacket.Entry entry, List<Integer> slots)
            implements PatternManagementRow {
    }

    private record PatternManagementHeaderHit(PatternManagementHeaderRow header, int visibleRow) {
    }

    private enum PatternManagementHeaderButton {
        UPLOAD,
        UI,
        HIGHLIGHT
    }

    private record PatternManagementHeaderButtonHit(PatternProviderListPacket.Entry entry,
                                                    PatternManagementHeaderButton button) {
    }

    private record PatternManagementSlotHit(PatternProviderListPacket.Entry entry, int slot) {
    }

    private record PatternManagementSlotKey(long providerId, int slot) {
    }

    private enum PatternManagementDisplayMode {
        ALL(112, 80, AE2_STATES_TEXTURE, "gui.wcwt.pattern_management.display_mode.all"),
        VISIBLE(96, 80, AE2_STATES_TEXTURE, "gui.wcwt.pattern_management.display_mode.visible"),
        NOT_FULL(128, 80, AE2_STATES_TEXTURE, "gui.wcwt.pattern_management.display_mode.not_full"),
        WITH_PATTERNS(96, 48, WCWT_STATES_TEXTURE, "gui.wcwt.pattern_management.display_mode.with_patterns");

        private final int iconU;
        private final int iconV;
        private final ResourceLocation texture;
        private final String translationKey;

        PatternManagementDisplayMode(int iconU, int iconV, ResourceLocation texture, String translationKey) {
            this.iconU = iconU;
            this.iconV = iconV;
            this.texture = texture;
            this.translationKey = translationKey;
        }

        int iconU() {
            return iconU;
        }

        int iconV() {
            return iconV;
        }

        ResourceLocation texture() {
            return texture;
        }

        String translationKey() {
            return translationKey;
        }

        PatternManagementDisplayMode next() {
            var values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    private enum PatternManagementSearchMode {
        OUT(16, 48, "gui.extendedae.ex_pattern_access_terminal.search_mode.01"),
        IN(0, 48, "gui.extendedae.ex_pattern_access_terminal.search_mode.02"),
        IN_OUT(32, 48, "gui.extendedae.ex_pattern_access_terminal.search_mode.03");

        private final int iconU;
        private final int iconV;
        private final String translationKey;

        PatternManagementSearchMode(int iconU, int iconV, String translationKey) {
            this.iconU = iconU;
            this.iconV = iconV;
            this.translationKey = translationKey;
        }

        int iconU() {
            return iconU;
        }

        int iconV() {
            return iconV;
        }

        String translationKey() {
            return translationKey;
        }

        boolean searchInputs() {
            return this == IN || this == IN_OUT;
        }

        boolean searchOutputs() {
            return this == OUT || this == IN_OUT;
        }

        PatternManagementSearchMode next() {
            var values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    private static final class EncodePatternButton extends ActionButton {
        private EncodePatternButton(Runnable onPress) {
            super(appeng.api.config.ActionItems.ENCODE, onPress);
        }

        @Override
        public List<Component> getTooltipMessage() {
            if (PlusPresence.available() && Screen.hasShiftDown()) {
                return List.of(Component.translatable("extendedae_plus.button.return_last_pattern"));
            }
            return super.getTooltipMessage();
        }

        @Override
        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
            if (!PlusPresence.available() || !Screen.hasShiftDown()) {
                super.renderWidget(guiGraphics, mouseX, mouseY, partial);
                return;
            }
            if (!this.visible) {
                return;
            }
            var icon = this.getIcon();
            int yOffset = isHovered() ? 1 : 0;
            if (!isDisableBackground()) {
                Icon bgIcon = isHovered() ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER
                        : isFocused() ? Icon.TOOLBAR_BUTTON_BACKGROUND_FOCUS : Icon.TOOLBAR_BUTTON_BACKGROUND;
                bgIcon.getBlitter()
                        .dest(getX() - 1, getY() + yOffset, 18, 20)
                        .zOffset(2)
                        .blit(guiGraphics);
            }
            if (icon != null) {
                PoseStack pose = guiGraphics.pose();
                pose.pushPose();
                pose.translate(getX() + 8, getY() + 1 + yOffset + 8, 3);
                pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
                pose.translate(-8, -8, 0);
                icon.getBlitter().dest(0, 0).zOffset(3).blit(guiGraphics);
                pose.popPose();
            }
        }
    }
}
