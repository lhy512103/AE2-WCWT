package com.lhy.wcwt.menu;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.api.config.CopyMode;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.behaviors.ContainerItemStrategies;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.StorageCells;
import appeng.api.storage.StorageHelper;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.core.definitions.AEItems;
import appeng.helpers.InventoryAction;
import appeng.items.storage.ViewCellItem;
import appeng.menu.MenuOpener;
import appeng.menu.SlotSemantics;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.FakeSlot;
import appeng.menu.slot.IOptionalSlotHost;
import appeng.menu.slot.OptionalRestrictedInputSlot;
import appeng.menu.slot.PatternTermSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.parts.encoding.EncodingMode;
import appeng.parts.encoding.PatternEncodingLogic;
import appeng.util.ConfigInventory;
import appeng.util.CraftingRecipeUtil;
import appeng.util.Platform;
import appeng.util.inv.CarriedItemInventory;
import appeng.util.inv.PlayerInternalInventory;
import appeng.util.prioritylist.IPartitionList;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.gui.widgets.PatternMultiplierButton;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.compat.CosmeticArmorReworkedBridge;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.compat.ExtendedAePlusPatternMetadata;
import com.lhy.wcwt.compat.CrystalScienceCompat;
import com.lhy.wcwt.compat.LightningTechOverloadCompat;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import com.lhy.wcwt.compat.reflect.WcwtReflect;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.helpers.ToolkitItemRules;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.init.ModMenus;
import com.lhy.wcwt.network.EncodePatternPacket;
import com.lhy.wcwt.network.PatternEncodingModePacket;
import com.lhy.wcwt.network.PatternEncodingOptionPacket;
import com.lhy.wcwt.network.PatternModePacket;
import com.lhy.wcwt.network.PatternProviderFocusPacket;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.lhy.wcwt.network.TopActionPacket;
import com.lhy.wcwt.network.WcwtPullRecipeInputsPacket.RequestedIngredient;
import com.lhy.wcwt.pull.WcwtIngredientPriorities;
import com.lhy.wcwt.pull.WcwtMeIngredientExtraction;
import com.lhy.wcwt.pull.WcwtStackMatching;
import com.lhy.wcwt.util.PatternUploadMetadata;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.anti_ad.mc.ipn.api.IPNIgnore;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import com.google.common.math.LongMath;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

@IPNIgnore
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
public class WirelessComprehensiveWorkTerminalMenu extends CraftingTermMenu implements IOptionalSlotHost {
    private static final boolean DEBUG_PERF = Boolean.getBoolean("wcwt.debug.perf");
    private static final boolean DEBUG_BLANK_PATTERN_SYNC =
            Boolean.getBoolean("wcwt.debug.blankPatternSync");
    private static final boolean DEBUG_QUICKMOVE_UPGRADE =
            Boolean.getBoolean("wcwt.debug.quickMoveUpgrade");
    private static final long PERF_LOG_THRESHOLD_NS = 1_000_000L;
    private static final int PATTERN_PROVIDER_SYNC_INTERVAL_TICKS = 20;
    private static final long PATTERN_PROVIDER_SYNC_SUBSCRIPTION_TICKS = 100L;
    private static final long INVENTORY_SYNC_INTERVAL_TICKS =
            Math.max(1L, Long.getLong("wcwt.inventorySyncIntervalTicks", 1L));
    private static final boolean DEBUG_PERF_SKIPPED_INVENTORY_SYNC =
            Boolean.getBoolean("wcwt.debug.perfSkippedInventorySync");
    public static final int PATTERN_PROVIDER_VISIBLE_SLOTS = 36;

    public static final String TYPE_ID = "wireless_comprehensive_work_terminal";
    public static final String TOP_ACTION = "topAction";
    private static final String ACTION_CLEAR_MANUAL_TO_PLAYER = "clearManualToPlayer";
    private static final boolean DEBUG_ENCODE = Boolean.getBoolean("wcwt.debug.encode");
    private static final boolean DEBUG_ADVANCED = Boolean.getBoolean("wcwt.debug.advanced");
    private static final boolean DEBUG_PATTERN_UPLOAD = Boolean.getBoolean("wcwt.debug.patternUpload");
    private static final String DEFAULT_CRAFTING_PROVIDER_SEARCH_KEY = "crafting";

    /** 元件可装升级卡的最大格数（与 AE2 CellWorkbenchMenu 保持一致：8）。*/
    public static final int CELL_UPGRADE_SLOTS = 8;
    private static final int TOOLKIT_MEMORY_ITEM_MATCH_LIMIT = 256;
    private static final int OPTIONAL_SLOT_GROUP_RESONATING_STORAGE_BASE = CELL_UPGRADE_SLOTS;
    private static final EquipmentSlot[] ARMOR_EQUIPMENT_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final ResourceLocation[] ARMOR_SLOT_TEXTURES = {
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET
    };

    public interface WcwtActivatableSlot {
        void setWcwtActive(boolean active);
    }

    public enum ManualWorkspaceMode {
        CRAFTING,
        SMITHING,
        ANVIL,
        STONECUTTER;

        public static ManualWorkspaceMode fromOrdinal(int ordinal) {
            if (ordinal < 0 || ordinal >= values().length) {
                return CRAFTING;
            }
            return values()[ordinal];
        }
    }

    /**
     * 元件工作台复制模式，通过自定义 DataSlot 同步给客户端。
     * 客户端读取此字段来更新复制模式按钮图标。
     */
    public CopyMode cellCopyMode = CopyMode.CLEAR_ON_REMOVE;
    private int syncedExtendedUiOrdinal = IExtendedUIHost.ExtendedUIType.NONE.ordinal();
    private boolean syncedPatternManagementUploadEnabled = true;
    private @Nullable String transferredProviderSearchKey;
    private int syncedPatternManagementDisplayMode = 1;
    private boolean syncedPatternManagementShowSlots = true;
    private int syncedPatternManagementSearchMode = 2;

    private final WirelessComprehensiveWorkTerminalMenuHost menuHost;
    private final PatternEncodingLogic patternEncodingLogic;
    @Nullable
    private com.lhy.wcwt.compat.UselessModCompat.Selection pendingOmniversalRecipe;
    private final FakeSlot[] patternCraftingSlots = new FakeSlot[9];
    private final FakeSlot[] processingInputSlots = new FakeSlot[appeng.crafting.pattern.AEProcessingPattern.MAX_INPUT_SLOTS];
    private final FakeSlot[] processingOutputSlots = new FakeSlot[appeng.crafting.pattern.AEProcessingPattern.MAX_OUTPUT_SLOTS];
    private FakeSlot smithingTableTemplateSlot;
    private FakeSlot smithingTableBaseSlot;
    private FakeSlot smithingTableAdditionSlot;
    private FakeSlot stonecuttingInputSlot;
    private AppEngSlot manualSmithingTemplateSlot;
    private AppEngSlot manualSmithingBaseSlot;
    private AppEngSlot manualSmithingAdditionSlot;
    private Slot manualSmithingResultSlot;
    private AppEngSlot manualAnvilLeftSlot;
    private AppEngSlot manualAnvilRightSlot;
    private Slot manualAnvilResultSlot;
    private AppEngSlot manualStonecutterInputSlot;
    private Slot manualStonecutterResultSlot;
    private final ResultContainer manualStonecutterResultContainer = new ResultContainer();
    private final List<RecipeHolder<StonecutterRecipe>> manualStonecutterRecipes = new ArrayList<>();
    @Nullable
    private AEItemKey manualStonecutterRecipesInputKey;
    @Nullable
    private RecipeManager manualStonecutterRecipesManager;
    @Nullable
    private ResourceLocation manualStonecutterRecipeId;
    private int manualStonecutterSelectedIndex = -1;
    private int manualStonecutterPendingSyncedIndex = -1;
    private boolean syncedTerminalCollapsed = true;
    private long lastManualStonecutterSoundTime = Long.MIN_VALUE;
    private long lastManualSmithingSoundTime = Long.MIN_VALUE;
    private long lastManualAnvilSoundTime = Long.MIN_VALUE;
    private PatternTermSlot patternPreviewSlot;
    private RestrictedInputSlot blankPatternSlot;
    private RestrictedInputSlot encodedPatternSlot;
    private final PatternProviderSlot[] patternProviderSlots =
            new PatternProviderSlot[PATTERN_PROVIDER_VISIBLE_SLOTS];
    private int syncedPatternEncodingMode = EncodingMode.PROCESSING.ordinal();
    private boolean syncedPatternSubstitution;
    private boolean syncedPatternFluidSubstitution;
    private final List<RecipeHolder<StonecutterRecipe>> stonecuttingRecipes = new ArrayList<>();
    @Nullable
    private RecipeHolder<CraftingRecipe> currentPatternCraftingRecipe;
    /** Input the stonecutting list was last computed for; the client asks for that list every frame. */
    @Nullable
    private AEItemKey stonecuttingRecipesInputKey;
    @Nullable
    private RecipeManager stonecuttingRecipesManager;
    /** What the pattern preview was last computed for; the client asks for the preview every frame. */
    @Nullable
    private List<GenericStack> lastPatternPreviewInputs;
    @Nullable
    private EncodingMode lastPatternPreviewMode;
    @Nullable
    private ResourceLocation lastPatternPreviewStonecuttingRecipe;
    /** Config inventory parsed from the current cell item; the advanced coding panel reads it ~20 times per frame. */
    private ItemStack cachedCellConfigStack = ItemStack.EMPTY;
    @Nullable
    private ConfigInventory cachedCellConfigInventory;
    private boolean cachedCellConfigIsCell;
    private boolean cachedCellConfigResolved;
    /** Network snapshot shared by every craft of one manual crafting action; {@code null} outside an action. */
    @Nullable
    private WcwtMeIngredientExtraction.AvailableItems manualCraftingActionSnapshot;
    /** Encoding inputs the processing merge last saw; it runs every server tick while merging is on. */
    @Nullable
    private List<GenericStack> lastMergedProcessingInputs;

    /** 处理样板：合并相同输入材料（JEI 编码与手动编辑时行为对齐 AE2 EncodingHelper）。 */
    private boolean processingMaterialsMerge;

    /**
     * 防止合并写入触发 {@link #broadcastChanges()} 时递归合并。
     */
    private boolean wcwtMergeProcessingGuard;
    /**
     * 样板管理区不是实时容器，而是服务端构建的供应器快照。
     * 打开界面期间定期推送一次，避免只能重开终端才能看到外部变化。
     */
    private final com.lhy.wcwt.helpers.WcwtDriveSession driveSession = new com.lhy.wcwt.helpers.WcwtDriveSession();
    private int patternProviderSyncCooldown;
    private long patternProviderSyncSubscriptionUntilTick;
    private long lastPatternProviderRequestTick = Long.MIN_VALUE;
    private long lastInventorySyncTick = Long.MIN_VALUE;
    private final List<List<ItemStack>> manualCraftingSlotAlternatives = createEmptyManualCraftingAlternatives();
    private boolean manualCraftingItemSubstitution;
    private boolean manualCraftingFluidSubstitution;
    private final WcwtPatternUploadTargets uploadTargets = new WcwtPatternUploadTargets(
            this::getMenuGrid, this::getPlayer, this::isServerSide, this::returnBlankPatternFromMatrixUpload);
    /**
     * 上一次推送给客户端的样板供应器内容签名。
     * 订阅期间原本每 20 tick 雷打不动全量推一次，无论内容是否变化——这会在网络线程上重复序列化
     * 上千个带 NBT 的样板 ItemStack（profiler 中 MapCodec.encode 占 ~20%）。
     * 改为：先算一个轻量签名（遍历供应器槽做哈希，不拷贝/不序列化），与上次相同就整包跳过，
     * 内容变化时才构建并即时推送。客户端可见数据与刷新及时性完全不变，纯去掉重复推送的浪费。
     * {@link Long#MIN_VALUE} 表示「本会话尚未推送过」，用于保证订阅后至少推一次。
     */
    private long lastSyncedProviderSignature = Long.MIN_VALUE;
    /** Set by management actions; the next {@code broadcastChanges} pushes one list for all of them. */
    private boolean pendingProviderListRefresh;
    @Nullable
    private PatternProviderListPacket deferredClientProviderList;
    @Nullable
    private String pendingProviderListSearchText;
    private boolean initializingMenu = true;
    private final ManualSmithingMenuBridge manualSmithingBridge;
    private final ManualAnvilMenuBridge manualAnvilBridge;
    private int manualAnvilCost;
    private String manualAnvilName = "";
    private int syncedManualWorkspaceMode = ManualWorkspaceMode.CRAFTING.ordinal();
    private int syncedManualAnvilCost;

    public WirelessComprehensiveWorkTerminalMenu(int id, Inventory ip, WirelessComprehensiveWorkTerminalMenuHost host) {
        super(com.lhy.wcwt.init.ModMenus.WCWT_MENU_TYPE, id, ip, host, false);
        this.menuHost = host;
        this.patternEncodingLogic = host.getLogic();
        this.syncedPatternSubstitution = patternEncodingLogic != null && patternEncodingLogic.isSubstitution();
        this.syncedPatternFluidSubstitution = patternEncodingLogic != null && patternEncodingLogic.isFluidSubstitution();
        this.manualSmithingBridge = new ManualSmithingMenuBridge();
        this.manualAnvilBridge = new ManualAnvilMenuBridge();
        this.manualCraftingItemSubstitution = host.isManualCraftingItemSubstitution();
        this.manualCraftingFluidSubstitution = host.isManualCraftingFluidSubstitution();
        this.processingMaterialsMerge = host.isProcessingMaterialsMerge();
        // 注意：不要在这里 new ToolboxMenu(this)！
        // 父类 MEStorageMenu 的构造器已经 new ToolboxMenu(this) 并添加了 9 个 TOOLBOX 槽，
        // 若在此重复创建则共有 18 个槽，界面会显示"两重"效果。

        addPlayerEquipmentSlots(ip);
        addCosmeticArmorSlots(ip);
        
        addCuriosSlots(ip);
        addManualWorkspaceSlots();

        addPatternEncodingSlots();
        tryFillBlankPatternFromNetwork();
        
        // 添加高级样板编码槽 (复制样板, 替换输入, 替换输出) - 3个槽位
        var advancedPatternInv = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_ADVANCED_PATTERN);
        if (advancedPatternInv != null) {
            addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN, advancedPatternInv, 0), 
                    WcwtSlotSemantics.COPY_PATTERN);
        }

        // 添加元件工作台存储元件槽 (1个槽位)
        var storageCellInv = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_STORAGE_CELL);
        if (storageCellInv != null) {
            addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.WORKBENCH_CELL, storageCellInv, 0),
                    WcwtSlotSemantics.WCWT_STORAGE_CELL);
        }

        // 元件升级卡槽（最多 8 格，按元件实际可用升级数 isSlotEnabled 动态显示，参考 AE2 CellWorkbenchMenu.setupUpgrades）
        // 用 SupplierInternalInventory 包一层，保证元件换出/换入时返回最新的 IUpgradeInventory。
        var cellUpgradeSupplier = new appeng.util.inv.SupplierInternalInventory<>(host::getCellUpgrades);
        for (int i = 0; i < CELL_UPGRADE_SLOTS; i++) {
            addSlot(new OptionalRestrictedInputSlot(
                            RestrictedInputSlot.PlacableItemType.UPGRADES,
                            cellUpgradeSupplier, this, i, i, ip),
                    WcwtSlotSemantics.WCWT_CELL_UPGRADE);
        }

        // 注意：曾经在这里注册过 63 个 CellPartitionSlot（SlotSemantics.CONFIG），
        // 用来直接复用 AE2 CellWorkbench 的点击逻辑。但是这会让 AbstractContainerScreen.findSlot()
        // 把这 63 个 fake-slot 也纳入命中检测，叠加 widgets.hitTest() 后导致：
        //   - 玩家任意点击都能"碰到"一个 CONFIG 槽（即便位置在 -9999），从而吃掉点击。
        //   - 鼠标拿着任意物品在玩家背包/丢弃区域点击，都因为命中 fake-slot 而无法落下。
        // 因此现在改回 AdvancedCodingPanel 内部纯自绘 + CellConfigSetPacket 直接处理 ghost 标记，
        // 真正的过滤数据写到 menuHost.cellConfigInv，对元件 ItemStack 的同步由 host 端负责。
        
        // 添加样板缓存区 (36个槽位，界面每次显示2行×9列)
        var patternCacheInv = host.getPatternCacheInventory();
        if (patternCacheInv != null) {
            for (int i = 0; i < patternCacheInv.size(); i++) {
                var slot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN,
                        patternCacheInv, i);
                addSlot(slot, WcwtSlotSemantics.WCWT_PATTERN_CACHE);
            }
        }
        for (int i = 0; i < patternProviderSlots.length; i++) {
            var slot = new PatternProviderSlot(i);
            patternProviderSlots[i] = slot;
            addSlot(slot, WcwtSlotSemantics.WCWT_PATTERN_PROVIDER);
        }

        var toolkitInv = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_TOOLKIT);
        if (toolkitInv != null) {
            if (ip.player instanceof ServerPlayer serverPlayer) {
                // The client sizes its toolkit from this sync, which must arrive before the open-screen packet.
                toolkitInv.size();
                com.lhy.wcwt.helpers.WcwtToolkitSync.ensureLayoutSynced(serverPlayer);
            }
            for (int i = 0; i < toolkitInv.size(); i++) {
                addSlot(new ToolkitSlot(toolkitInv, i), WcwtSlotSemantics.WCWT_TOOLKIT);
            }
        }

        var resonatingStorageInv = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_RESONATING_PATTERN_CACHE);
        if (resonatingStorageInv != null) {
            for (int i = 0; i < resonatingStorageInv.size(); i++) {
                addSlot(new OptionalRestrictedInputSlot(
                                RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN,
                                resonatingStorageInv, this, i,
                                OPTIONAL_SLOT_GROUP_RESONATING_STORAGE_BASE + i, ip),
                        WcwtSlotSemantics.WCWT_RESONATING_STORAGE);
            }
        }

        // 添加缠绕态奇点槽（放在升级槽最前，ScrollingUpgradesPanel 约定第一槽为奇点槽）
        // 使用 RestrictedInputSlot.QE_SINGULARITY：
        //   1. 限制只能放入「量子缠绕态奇点」物品；
        //   2. 空槽时自动显示奇点占位图标（AppEngSlot 不会画占位图标）。
        // WTLib 自家 WCT/WAT/WET 也都是这么写的。
        var singularityInv = host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_SINGULARITY);
        if (singularityInv != null) {
            addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.QE_SINGULARITY,
                    singularityInv, 0), AE2wtlibSlotSemantics.SINGULARITY);
        }

        // 注意：UPGRADE 槽已经由父类 MEStorageMenu 在构造器里通过 setupUpgrades(host.getUpgrades()) 自动添加，
        // 不要在这里重复添加，否则会出现两组槽指向同一个 IUpgradeInventory，
        // 视觉上看就像"放第 N 格，第 N±size 格也同时出现"。
        
        // 同步复制模式到客户端（用 DataSlot 传输 ordinal）
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return cellCopyMode.ordinal(); }
            @Override public void set(int v) {
                cellCopyMode = (v >= 0 && v < CopyMode.values().length)
                        ? CopyMode.values()[v] : CopyMode.CLEAR_ON_REMOVE;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() {
                return patternEncodingLogic == null ? syncedPatternEncodingMode : patternEncodingLogic.getMode().ordinal();
            }

            @Override public void set(int v) {
                syncedPatternEncodingMode = isValidEncodingModeOrdinal(v) ? v : EncodingMode.PROCESSING.ordinal();
            }
        });
        // These flags are server-owned; button clicks only send C2S requests and need an S2C reply.
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return patternEncodingLogic != null && patternEncodingLogic.isSubstitution() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                syncedPatternSubstitution = value != 0;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return patternEncodingLogic != null && patternEncodingLogic.isFluidSubstitution() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                syncedPatternFluidSubstitution = value != 0;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return processingMaterialsMerge ? 1 : 0;
            }

            @Override
            public void set(int value) {
                processingMaterialsMerge = value != 0;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost == null ? syncedExtendedUiOrdinal : menuHost.getCurrentExtendedUI().ordinal();
            }

            @Override
            public void set(int value) {
                syncedExtendedUiOrdinal = isValidExtendedUiOrdinal(value)
                        ? value
                        : IExtendedUIHost.ExtendedUIType.NONE.ordinal();
                if (menuHost != null) {
                    menuHost.setCurrentExtendedUI(IExtendedUIHost.ExtendedUIType.values()[syncedExtendedUiOrdinal]);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null && menuHost.isPatternManagementUploadEnabled() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                syncedPatternManagementUploadEnabled = value != 0;
                // The getters prefer the host, so the client host must follow or the synced value is never read.
                if (isClientSide() && menuHost != null) {
                    menuHost.setPatternManagementUploadEnabled(syncedPatternManagementUploadEnabled);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null ? menuHost.getPatternManagementDisplayMode() : syncedPatternManagementDisplayMode;
            }

            @Override
            public void set(int value) {
                syncedPatternManagementDisplayMode = value;
                if (isClientSide() && menuHost != null) {
                    menuHost.setPatternManagementDisplayMode(value);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null && menuHost.isPatternManagementShowSlots() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                syncedPatternManagementShowSlots = value != 0;
                if (isClientSide() && menuHost != null) {
                    menuHost.setPatternManagementShowSlots(syncedPatternManagementShowSlots);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null ? menuHost.getPatternManagementSearchMode() : syncedPatternManagementSearchMode;
            }

            @Override
            public void set(int value) {
                syncedPatternManagementSearchMode = value;
                if (isClientSide() && menuHost != null) {
                    menuHost.setPatternManagementSearchMode(value);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null ? menuHost.getManualWorkspaceMode() : syncedManualWorkspaceMode;
            }

            @Override
            public void set(int value) {
                syncedManualWorkspaceMode = value;
                if (isClientSide() && menuHost != null) {
                    menuHost.setManualWorkspaceMode(value);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return manualCraftingItemSubstitution ? 1 : 0;
            }

            @Override
            public void set(int value) {
                manualCraftingItemSubstitution = value != 0;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return manualCraftingFluidSubstitution ? 1 : 0;
            }

            @Override
            public void set(int value) {
                manualCraftingFluidSubstitution = value != 0;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return manualAnvilCost;
            }

            @Override
            public void set(int value) {
                syncedManualAnvilCost = value;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return menuHost != null
                        ? (menuHost.isTerminalCollapsed() ? 1 : 0)
                        : (syncedTerminalCollapsed ? 1 : 0);
            }

            @Override
            public void set(int value) {
                syncedTerminalCollapsed = value != 0;
                if (isClientSide() && menuHost != null) {
                    menuHost.setTerminalCollapsed(syncedTerminalCollapsed);
                }
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return manualStonecutterSelectedIndex;
            }

            @Override
            public void set(int value) {
                manualStonecutterPendingSyncedIndex = value;
                if (manualStonecutterSelectedIndex != value) {
                    manualStonecutterSelectedIndex = value;
                    syncManualStonecutterRecipeIdFromIndex();
                    updateManualStonecutterResult();
                }
            }
        });
        registerClientAction(TOP_ACTION, TopActionPacket.Action.class, this::handleTopAction);
        registerClientAction(ACTION_CLEAR_MANUAL_TO_PLAYER, this::clearManualWorkspaceToPlayerInventory);

        // 创建玩家物品栏槽位
        this.createPlayerInventorySlots(ip);
        if (menuHost != null) {
            manualAnvilName = menuHost.getManualAnvilName();
            syncedManualWorkspaceMode = menuHost.getManualWorkspaceMode();
            syncedTerminalCollapsed = menuHost.isTerminalCollapsed();
        }
        applyManualWorkspaceSlotActivation(ManualWorkspaceMode.fromOrdinal(syncedManualWorkspaceMode));
        updateManualWorkspaceResults();
        initializingMenu = false;
    }

    private void addPlayerEquipmentSlots(Inventory inventory) {
        Player player = inventory.player;
        addSlot(new PlayerArmorSlot(inventory, 39, ARMOR_EQUIPMENT_SLOTS[0], player),
                WcwtSlotSemantics.AE2WTLIB_HELMET);
        addSlot(new PlayerArmorSlot(inventory, 38, ARMOR_EQUIPMENT_SLOTS[1], player),
                WcwtSlotSemantics.AE2WTLIB_CHESTPLATE);
        addSlot(new PlayerArmorSlot(inventory, 37, ARMOR_EQUIPMENT_SLOTS[2], player),
                WcwtSlotSemantics.AE2WTLIB_LEGGINGS);
        addSlot(new PlayerArmorSlot(inventory, 36, ARMOR_EQUIPMENT_SLOTS[3], player),
                WcwtSlotSemantics.AE2WTLIB_BOOTS);
        addSlot(new OffhandSlot(inventory), WcwtSlotSemantics.AE2WTLIB_OFFHAND);
    }

    public static final class ToolkitSlot extends AppEngSlot {
        private final int toolkitIndex;

        ToolkitSlot(InternalInventory inventory, int toolkitIndex) {
            super(inventory, toolkitIndex);
            this.toolkitIndex = toolkitIndex;
        }

        /** 客户端命中检测／双击网络工具槽等用。 */
        public int toolkitLogicalIndex() {
            return toolkitIndex;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return ToolkitItemRules.mayPlace(toolkitIndex, stack);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    }

    public IExtendedUIHost.ExtendedUIType getSyncedExtendedUIType() {
        if (menuHost != null) {
            return menuHost.getCurrentExtendedUI();
        }
        return isValidExtendedUiOrdinal(syncedExtendedUiOrdinal)
                ? IExtendedUIHost.ExtendedUIType.values()[syncedExtendedUiOrdinal]
                : IExtendedUIHost.ExtendedUIType.NONE;
    }

    public boolean isPatternManagementUploadEnabled() {
        return menuHost != null ? menuHost.isPatternManagementUploadEnabled() : syncedPatternManagementUploadEnabled;
    }

    public void setTransferredProviderSearchKey(@Nullable String key) {
        transferredProviderSearchKey = key;
    }

    @Nullable
    public String takeTransferredProviderSearchKey() {
        String key = transferredProviderSearchKey;
        transferredProviderSearchKey = null;
        return key;
    }

    public void setPatternManagementUploadEnabled(boolean enabled) {
        syncedPatternManagementUploadEnabled = enabled;
        if (menuHost != null) {
            menuHost.setPatternManagementUploadEnabled(enabled);
        }
        broadcastChanges();
    }

    public int getPatternManagementDisplayMode() {
        return menuHost != null ? menuHost.getPatternManagementDisplayMode() : syncedPatternManagementDisplayMode;
    }

    public void setPatternManagementDisplayMode(int mode) {
        syncedPatternManagementDisplayMode = mode;
        if (menuHost != null) {
            menuHost.setPatternManagementDisplayMode(mode);
        }
        broadcastChanges();
    }

    public boolean isPatternManagementShowSlots() {
        return menuHost != null ? menuHost.isPatternManagementShowSlots() : syncedPatternManagementShowSlots;
    }

    public void setPatternManagementShowSlots(boolean showSlots) {
        syncedPatternManagementShowSlots = showSlots;
        if (menuHost != null) {
            menuHost.setPatternManagementShowSlots(showSlots);
        }
        broadcastChanges();
    }

    public int getPatternManagementSearchMode() {
        return menuHost != null ? menuHost.getPatternManagementSearchMode() : syncedPatternManagementSearchMode;
    }

    public void setPatternManagementSearchMode(int mode) {
        syncedPatternManagementSearchMode = mode;
        if (menuHost != null) {
            menuHost.setPatternManagementSearchMode(mode);
        }
        broadcastChanges();
    }

    private static boolean isValidExtendedUiOrdinal(int value) {
        return value >= 0 && value < IExtendedUIHost.ExtendedUIType.values().length;
    }

    private void addCosmeticArmorSlots(Inventory inventory) {
        Container cosmeticArmorInv = CosmeticArmorReworkedBridge.getCosmeticArmorInventory(inventory.player);
        if (cosmeticArmorInv != null) {
            for (int i = 0; i < 4; i++) {
                CosmeticArmorReworkedBridge.syncSlotToClient(inventory.player, i);
            }
            addSlot(new CosmeticArmorSlot(cosmeticArmorInv, 3, ARMOR_EQUIPMENT_SLOTS[0], inventory.player),
                    WcwtSlotSemantics.DECORATIVE_HELMET);
            addSlot(new CosmeticArmorSlot(cosmeticArmorInv, 2, ARMOR_EQUIPMENT_SLOTS[1], inventory.player),
                    WcwtSlotSemantics.DECORATIVE_ARMOR);
            addSlot(new CosmeticArmorSlot(cosmeticArmorInv, 1, ARMOR_EQUIPMENT_SLOTS[2], inventory.player),
                    WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS);
            addSlot(new CosmeticArmorSlot(cosmeticArmorInv, 0, ARMOR_EQUIPMENT_SLOTS[3], inventory.player),
                    WcwtSlotSemantics.DECORATIVE_BOOTS);
            return;
        }

        // 没有安装 Cosmetic Armor Reworked 时保留旧的终端内置库存，避免槽位语义缺失导致界面异常。
        var decorativeArmorInv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_DECORATIVE_ARMOR);
        if (decorativeArmorInv != null) {
            addSlot(new AppEngSlot(decorativeArmorInv, 0), WcwtSlotSemantics.DECORATIVE_HELMET);
            addSlot(new AppEngSlot(decorativeArmorInv, 1), WcwtSlotSemantics.DECORATIVE_ARMOR);
            addSlot(new AppEngSlot(decorativeArmorInv, 2), WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS);
            addSlot(new AppEngSlot(decorativeArmorInv, 3), WcwtSlotSemantics.DECORATIVE_BOOTS);
        }
    }

    private void addCuriosSlots(Inventory inventory) {
        var curiosSlots = CuriosBridge.getVisibleSlots(inventory.player);
        if (!curiosSlots.isEmpty()) {
            for (var spec : curiosSlots) {
                addSlot(new WcwtCurioSlot(spec), WcwtSlotSemantics.AE_CURIOS);
            }
        }
    }

    private void addManualWorkspaceSlots() {
        if (menuHost == null) {
            return;
        }

        var smithingInv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_SMITHING);
        if (smithingInv != null) {
            manualSmithingTemplateSlot = new ManualWorkspaceAppEngSlot(smithingInv, 0,
                    stack -> manualSmithingBridge.mayPlaceInInputSlot(0, stack));
            manualSmithingTemplateSlot.setActive(false);
            addSlot(manualSmithingTemplateSlot, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE);

            manualSmithingBaseSlot = new ManualWorkspaceAppEngSlot(smithingInv, 1,
                    stack -> manualSmithingBridge.mayPlaceInInputSlot(1, stack));
            manualSmithingBaseSlot.setActive(false);
            addSlot(manualSmithingBaseSlot, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE);

            manualSmithingAdditionSlot = new ManualWorkspaceAppEngSlot(smithingInv, 2,
                    stack -> manualSmithingBridge.mayPlaceInInputSlot(2, stack));
            manualSmithingAdditionSlot.setActive(false);
            addSlot(manualSmithingAdditionSlot, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION);
        }

        manualSmithingResultSlot = new ManualSmithingResultSlot();
        addSlot(manualSmithingResultSlot, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_RESULT);

        var anvilInv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_ANVIL);
        if (anvilInv != null) {
            manualAnvilLeftSlot = new ManualWorkspaceAppEngSlot(anvilInv, 0, stack -> true);
            manualAnvilLeftSlot.setActive(false);
            addSlot(manualAnvilLeftSlot, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT);

            manualAnvilRightSlot = new ManualWorkspaceAppEngSlot(anvilInv, 1, stack -> true);
            manualAnvilRightSlot.setActive(false);
            addSlot(manualAnvilRightSlot, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT);
        }

        manualAnvilResultSlot = new ManualAnvilResultSlot();
        addSlot(manualAnvilResultSlot, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT);

        var stonecutterInv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        if (stonecutterInv != null) {
            manualStonecutterInputSlot = new ManualWorkspaceAppEngSlot(stonecutterInv, 0, stack -> true);
            manualStonecutterInputSlot.setActive(false);
            addSlot(manualStonecutterInputSlot, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT);
        }

        manualStonecutterResultSlot = new ManualStonecutterResultSlot();
        addSlot(manualStonecutterResultSlot, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
    }

    private static class PlayerArmorSlot extends Slot implements WcwtActivatableSlot {
        private final EquipmentSlot equipmentSlot;
        private final Player player;
        private boolean active = true;

        PlayerArmorSlot(Container inventory, int slot, EquipmentSlot equipmentSlot, Player player) {
            super(inventory, slot, 0, 0);
            this.equipmentSlot = equipmentSlot;
            this.player = player;
        }

        @Override
        public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
            player.onEquipItem(equipmentSlot, oldStack, newStack);
            super.setByPlayer(newStack, oldStack);
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack stack = getItem();
            return (stack.isEmpty()
                    || player.isCreative()
                    || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                    && super.mayPickup(player);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, ARMOR_SLOT_TEXTURES[equipmentSlot.getIndex()]);
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return Math.min(stack.getMaxStackSize(), 64);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.canEquip(equipmentSlot, player);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private static class CosmeticArmorSlot extends Slot implements WcwtActivatableSlot {
        private final EquipmentSlot equipmentSlot;
        private final Player player;
        private boolean active = true;

        CosmeticArmorSlot(Container inventory, int slot, EquipmentSlot equipmentSlot, Player player) {
            super(inventory, slot, 0, 0);
            this.equipmentSlot = equipmentSlot;
            this.player = player;
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, ARMOR_SLOT_TEXTURES[equipmentSlot.getIndex()]);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.canEquip(equipmentSlot, player);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private static class OffhandSlot extends AppEngSlot implements WcwtActivatableSlot {
        private boolean active = true;

        OffhandSlot(Inventory inventory) {
            super(new WrappedPlayerEquipmentInventory(inventory), 40);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
        }

        @Override
        public boolean isActive() {
            return active && super.isActive();
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
            setActive(active);
        }
    }

    private static final class WrappedPlayerEquipmentInventory implements InternalInventory {
        private final Inventory playerInventory;

        private WrappedPlayerEquipmentInventory(Inventory playerInventory) {
            this.playerInventory = playerInventory;
        }

        @Override
        public int size() {
            return playerInventory.getContainerSize();
        }

        @Override
        public ItemStack getStackInSlot(int slotIndex) {
            return slotIndex == 40 ? playerInventory.getItem(slotIndex) : ItemStack.EMPTY;
        }

        @Override
        public void setItemDirect(int slotIndex, ItemStack stack) {
            if (slotIndex == 40) {
                playerInventory.setItem(slotIndex, stack);
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 40 ? playerInventory.getMaxStackSize() : 0;
        }
    }

    public final class WcwtCurioSlot extends SlotItemHandler implements WcwtActivatableSlot {
        private final String identifier;
        private final boolean canToggleRendering;
        private boolean renderStatus;
        private boolean active = true;

        WcwtCurioSlot(CuriosBridge.CurioSlotSpec spec) {
            super(spec.handler(), spec.slotIndex(), 0, 0);
            this.identifier = spec.identifier();
            this.canToggleRendering = spec.canToggleRendering();
            this.renderStatus = spec.renderStatus();
            setBackground(InventoryMenu.BLOCK_ATLAS, spec.icon());
        }

        public String getIdentifier() {
            return identifier;
        }

        public boolean canToggleRendering() {
            return canToggleRendering;
        }

        public boolean getRenderStatus() {
            return renderStatus;
        }

        public void toggleRenderStatus() {
            renderStatus = !renderStatus;
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack currentTerminal = menuHost != null ? menuHost.getItemStack() : ItemStack.EMPTY;
            return getItem() != currentTerminal && super.mayPickup(player);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    public final class PatternProviderSlot extends Slot implements WcwtActivatableSlot {
        private final int visibleIndex;
        private boolean active;
        private long providerId = -1L;
        private int providerSlot = -1;
        private ItemStack clientDisplayStack = ItemStack.EMPTY;
        private boolean clientDisplayDirty;

        private PatternProviderSlot(int visibleIndex) {
            super(new SimpleContainer(1), 0, 0, 0);
            this.visibleIndex = visibleIndex;
        }

        public int visibleIndex() {
            return visibleIndex;
        }

        public long providerId() {
            return providerId;
        }

        public int providerSlot() {
            return providerSlot;
        }

        public void setClientDisplayStack(ItemStack stack) {
            ItemStack next = stack == null ? ItemStack.EMPTY : stack.copy();
            if (clientDisplayDirty && !ItemStack.matches(clientDisplayStack, next)) {
                return;
            }
            this.clientDisplayStack = next;
            this.clientDisplayDirty = false;
        }

        public void forceClientDisplayStack(ItemStack stack) {
            this.clientDisplayStack = stack == null ? ItemStack.EMPTY : stack.copy();
            this.clientDisplayDirty = false;
        }

        public void setMapping(long providerId, int providerSlot) {
            if (this.providerId != providerId || this.providerSlot != providerSlot) {
                this.clientDisplayStack = ItemStack.EMPTY;
                this.clientDisplayDirty = false;
            }
            this.providerId = providerId;
            this.providerSlot = providerSlot;
            this.active = providerId > 0 && providerSlot >= 0;
        }

        public void clearMapping() {
            this.providerId = -1L;
            this.providerSlot = -1;
            this.clientDisplayStack = ItemStack.EMPTY;
            this.clientDisplayDirty = false;
            this.active = false;
        }

        @Nullable
        private InternalInventory resolveInventory() {
            if (providerId <= 0 || providerSlot < 0 || isClientSide()) {
                return null;
            }
            var provider = uploadTargets.providerById(providerId);
            if (provider == null) {
                return null;
            }
            var inv = provider.getTerminalPatternInventory();
            return inv != null && providerSlot < inv.size() ? inv : null;
        }

        @Override
        public ItemStack getItem() {
            var inv = resolveInventory();
            if (inv == null) {
                return clientDisplayStack;
            }
            return inv.getStackInSlot(providerSlot);
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        public void set(ItemStack stack) {
            var inv = resolveInventory();
            if (inv == null) {
                clientDisplayStack = stack == null ? ItemStack.EMPTY : stack.copy();
                clientDisplayDirty = true;
                return;
            }
            inv.setItemDirect(providerSlot, stack == null ? ItemStack.EMPTY : stack.copy());
        }

        @Override
        public ItemStack remove(int amount) {
            var inv = resolveInventory();
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (inv == null) {
                ItemStack extracted = clientDisplayStack.split(amount);
                if (!extracted.isEmpty()) {
                    clientDisplayDirty = true;
                }
                return extracted;
            }
            return inv.extractItem(providerSlot, amount, false);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return active
                    && !stack.isEmpty()
                    && appeng.api.crafting.PatternDetailsHelper.isEncodedPattern(stack)
                    && (isClientSide() || canPlaceInProviderRow());
        }

        private boolean canPlaceInProviderRow() {
            var inventory = resolveInventory();
            return inventory != null && !com.lhy.wcwt.compat.PatternDiskUploadCompat.isDiskRow(inventory, providerSlot);
        }

        @Override
        public boolean mayPickup(Player player) {
            if (!active) {
                return false;
            }
            if (isClientSide()) {
                return !clientDisplayStack.isEmpty();
            }
            var inv = resolveInventory();
            return inv != null && !inv.getStackInSlot(providerSlot).isEmpty();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private static final class ManualWorkspaceAppEngSlot extends AppEngSlot {
        private final java.util.function.Predicate<ItemStack> mayPlacePredicate;

        private ManualWorkspaceAppEngSlot(InternalInventory inventory, int invSlot,
                                          java.util.function.Predicate<ItemStack> mayPlacePredicate) {
            super(inventory, invSlot);
            this.mayPlacePredicate = mayPlacePredicate;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return super.mayPlace(stack) && mayPlacePredicate.test(stack);
        }
    }

    private final class ManualSmithingResultSlot extends Slot implements WcwtActivatableSlot {
        private boolean active;

        private ManualSmithingResultSlot() {
            super(manualSmithingBridge.getResultContainer(), 0, 0, 0);
            this.active = false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        private boolean canCraft(Player player) {
            return active && !getItem().isEmpty() && manualSmithingBridge.mayPickupResult(player);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            manualSmithingBridge.takeResult(player, stack);
            updateManualWorkspaceResults();
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private final class ManualAnvilResultSlot extends Slot implements WcwtActivatableSlot {
        private boolean active;

        private ManualAnvilResultSlot() {
            super(manualAnvilBridge.getResultContainer(), 0, 0, 0);
            this.active = false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        private boolean canCraft(Player player) {
            return active && !getItem().isEmpty() && manualAnvilBridge.mayPickupResult(player);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            manualAnvilBridge.takeResult(player, stack);
            updateManualWorkspaceResults();
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private final class ManualStonecutterResultSlot extends Slot implements WcwtActivatableSlot {
        private boolean active;

        private ManualStonecutterResultSlot() {
            super(manualStonecutterResultContainer, 0, 0, 0);
            this.active = false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        private boolean canCraft(Player player) {
            return active && !getItem().isEmpty();
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            takeManualStonecutterResult(player, stack);
            updateManualWorkspaceResults();
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void setWcwtActive(boolean active) {
            this.active = active;
        }
    }

    private final class ManualSmithingMenuBridge extends SmithingMenu {
        private ManualSmithingMenuBridge() {
            super(-1, WirelessComprehensiveWorkTerminalMenu.this.getPlayerInventory(), ContainerLevelAccess.NULL);
        }

        private ResultContainer getResultContainer() {
            return this.resultSlots;
        }

        private boolean mayPlaceInInputSlot(int slotIndex, ItemStack stack) {
            return slotIndex >= 0 && slotIndex < 3 && this.slots.get(slotIndex).mayPlace(stack);
        }

        private void syncFrom(InternalInventory inventory) {
            this.inputSlots.setItem(0, inventory.getStackInSlot(0).copy());
            this.inputSlots.setItem(1, inventory.getStackInSlot(1).copy());
            this.inputSlots.setItem(2, inventory.getStackInSlot(2).copy());
            this.createResult();
        }

        private void setSelectedRecipe(@Nullable RecipeHolder<SmithingRecipe> recipe) {
            setSmithingMenuSelectedRecipe(this, recipe);
        }

        private boolean mayPickupResult(Player player) {
            return this.getSlot(3).mayPickup(player);
        }

        private void takeResult(Player player, ItemStack stack) {
            var inv = menuHost == null ? null
                    : menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_SMITHING);
            ItemStack[] before = new ItemStack[3];
            if (inv != null) {
                for (int i = 0; i < before.length; i++) {
                    before[i] = inv.getStackInSlot(i).copy();
                }
            }
            var resultSlot = this.getSlot(3);
            this.resultSlots.setItem(0, stack.copy());
            resultSlot.remove(stack.getCount());
            resultSlot.onTake(player, stack);
            long gameTime = player.level().getGameTime();
            if (lastManualSmithingSoundTime != gameTime) {
                lastManualSmithingSoundTime = gameTime;
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F,
                        player.level().random.nextFloat() * 0.1F + 0.9F);
            }
            if (inv != null) {
                for (int i = 0; i < 3; i++) {
                    inv.setItemDirect(i, this.inputSlots.getItem(i).copy());
                }
                restockManualWorkspaceInputsAeStyle(inv, before);
                this.syncFrom(inv);
            }
        }
    }

    private final class ManualAnvilMenuBridge extends AnvilMenu {
        ManualAnvilMenuBridge() {
            super(-1, WirelessComprehensiveWorkTerminalMenu.this.getPlayerInventory(), ContainerLevelAccess.NULL);
        }

        @Override
        protected boolean isValidBlock(net.minecraft.world.level.block.state.BlockState state) {
            return true;
        }

        @Override
        protected boolean mayPickup(Player player, boolean hasStack) {
            return super.mayPickup(player, hasStack);
        }

        @Override
        protected void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
        }

        private void syncFrom(ItemStack left, ItemStack right, String name) {
            this.inputSlots.setItem(0, left.copy());
            this.inputSlots.setItem(1, right.copy());
            this.setItemName(name);
            this.createResult();
        }

        private ResultContainer getResultContainer() {
            return this.resultSlots;
        }

        private boolean mayPickupResult(Player player) {
            return this.getSlot(2).mayPickup(player);
        }

        private void takeResult(Player player, ItemStack stack) {
            var inv = menuHost == null ? null
                    : menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_ANVIL);
            ItemStack[] before = new ItemStack[2];
            if (inv != null) {
                for (int i = 0; i < before.length; i++) {
                    before[i] = inv.getStackInSlot(i).copy();
                }
            }
            // 直接走 AnvilMenu.onTake，确保原版经验消耗与输入扣除逻辑生效。
            this.onTake(player, stack);
            long gameTime = player.level().getGameTime();
            if (lastManualAnvilSoundTime != gameTime) {
                lastManualAnvilSoundTime = gameTime;
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F,
                        player.level().random.nextFloat() * 0.1F + 0.9F);
            }
            if (inv != null) {
                inv.setItemDirect(0, this.inputSlots.getItem(0).copy());
                inv.setItemDirect(1, this.inputSlots.getItem(1).copy());
                restockManualWorkspaceInputsAeStyle(inv, before);
                this.syncFrom(inv.getStackInSlot(0), inv.getStackInSlot(1), manualAnvilName);
            }
            manualAnvilCost = this.getCost();
        }
    }
    
    public WirelessComprehensiveWorkTerminalMenu(MenuType<?> menuType, int id, Inventory ip, ITerminalHost host) {
        super(menuType, id, ip, host, true);
        this.menuHost = null;
        this.patternEncodingLogic = host instanceof appeng.helpers.IPatternTerminalMenuHost patternHost
                ? patternHost.getLogic()
                : null;
        this.manualSmithingBridge = new ManualSmithingMenuBridge();
        this.manualAnvilBridge = new ManualAnvilMenuBridge();
    }
    
    public WirelessComprehensiveWorkTerminalMenuHost getMenuHost() {
        return menuHost;
    }

    private static List<List<ItemStack>> createEmptyManualCraftingAlternatives() {
        List<List<ItemStack>> result = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            result.add(List.of());
        }
        return result;
    }

    public void rememberManualCraftingAlternatives(List<RequestedIngredient> requestedIngredients) {
        if (isClientSide()) {
            return;
        }
        for (int i = 0; i < manualCraftingSlotAlternatives.size(); i++) {
            manualCraftingSlotAlternatives.set(i, List.of());
        }
        for (RequestedIngredient requested : requestedIngredients) {
            if (requested == null || requested.slotIndex() < 0 || requested.slotIndex() >= 9) {
                continue;
            }
            List<ItemStack> alternatives = WcwtIngredientPriorities.deduplicateItemAlternatives(
                    requested.alternatives().stream()
                            .filter(stack -> stack != null && !stack.isEmpty())
                            .map(stack -> stack.copyWithCount(1))
                            .toList());
            manualCraftingSlotAlternatives.set(requested.slotIndex(), alternatives);
        }
    }

    public ItemStack getToolkitMemoryStack(int toolkitIndex) {
        if (!isToolkitMemorySlot(toolkitIndex)) {
            return ItemStack.EMPTY;
        }
        var memory = toolkitMemoryInventory();
        if (memory == null || toolkitIndex < 0 || toolkitIndex >= memory.size()) {
            return ItemStack.EMPTY;
        }
        return memory.getStackInSlot(toolkitIndex);
    }

    public boolean hasToolkitMemory(int toolkitIndex) {
        return !getToolkitMemoryStack(toolkitIndex).isEmpty();
    }

    public void setToolkitMemorySlot(int toolkitIndex, boolean rememberFromSlot) {
        if (!isToolkitMemorySlot(toolkitIndex)) {
            return;
        }
        var memory = toolkitMemoryInventory();
        var toolkit = toolkitInventory();
        if (memory == null || toolkit == null || toolkitIndex < 0 || toolkitIndex >= memory.size()
                || toolkitIndex >= toolkit.size()) {
            return;
        }
        if (!rememberFromSlot) {
            memory.setItemDirect(toolkitIndex, ItemStack.EMPTY);
            broadcastChanges();
            return;
        }
        ItemStack stack = toolkit.getStackInSlot(toolkitIndex);
        if (stack.isEmpty()) {
            return;
        }
        memory.setItemDirect(toolkitIndex, stack.copyWithCount(1));
        broadcastChanges();
    }

    private boolean toolkitMemoryMatches(int toolkitIndex, ItemStack stack) {
        if (!isToolkitMemorySlot(toolkitIndex)) {
            return true;
        }
        ItemStack memory = getToolkitMemoryStack(toolkitIndex);
        return memory.isEmpty() || (!stack.isEmpty() && memory.is(stack.getItem()));
    }

    private boolean isToolkitMemorySlot(int toolkitIndex) {
        return toolkitIndex >= 0;
    }

    @Nullable
    private InternalInventory toolkitInventory() {
        return menuHost == null ? null : menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_TOOLKIT);
    }

    @Nullable
    private InternalInventory toolkitMemoryInventory() {
        return menuHost == null ? null : menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_TOOLKIT_MEMORY);
    }

    public void setPatternProviderSlotSync(List<PatternProviderSlotSyncPacket.Mapping> mappings) {
        for (var slot : patternProviderSlots) {
            if (slot != null) {
                slot.clearMapping();
            }
        }
        for (var mapping : mappings) {
            int visibleSlot = mapping.visibleSlot();
            if (visibleSlot < 0 || visibleSlot >= patternProviderSlots.length) {
                continue;
            }
            patternProviderSlots[visibleSlot].setMapping(mapping.providerId(), mapping.providerSlot());
        }
    }

    public ManualWorkspaceMode getManualWorkspaceMode() {
        if (!isClientSide() && menuHost != null) {
            return ManualWorkspaceMode.fromOrdinal(menuHost.getManualWorkspaceMode());
        }
        return ManualWorkspaceMode.fromOrdinal(syncedManualWorkspaceMode);
    }

    public void setManualWorkspaceMode(ManualWorkspaceMode mode) {
        if (mode == null) {
            mode = ManualWorkspaceMode.CRAFTING;
        }
        syncedManualWorkspaceMode = mode.ordinal();
        applyManualWorkspaceSlotActivation(mode);
        if (isClientSide()) {
            if (menuHost != null) {
                menuHost.setManualWorkspaceMode(syncedManualWorkspaceMode);
            }
            updateManualWorkspaceResults();
            return;
        }
        if (menuHost != null) {
            menuHost.setManualWorkspaceMode(mode.ordinal());
        }
        updateManualWorkspaceResults();
        broadcastChanges();
    }

    public String getManualAnvilName() {
        return manualAnvilName;
    }

    public boolean setManualAnvilName(String name) {
        String normalized = normalizeManualAnvilName(name);
        if (Objects.equals(normalized, manualAnvilName)) {
            return false;
        }
        manualAnvilName = normalized;
        if (menuHost != null) {
            menuHost.setManualAnvilName(normalized);
        }
        manualAnvilBridge.setItemName(normalized);
        updateManualAnvilResult();
        broadcastChanges();
        return true;
    }

    public int getManualAnvilCost() {
        return isClientSide() ? syncedManualAnvilCost : manualAnvilCost;
    }

    @Override
    public void doAction(ServerPlayer player, InventoryAction action, int slot, long id) {
        if (DEBUG_QUICKMOVE_UPGRADE) {
            Slot targetSlot = slot >= 0 && slot < this.slots.size() ? this.getSlot(slot) : null;
            logQuickMoveUpgrade("doAction player={}, action={}, slot={}, id={}, target={}",
                    player.getScoreboardName(), action, slot, id, describeSlot(targetSlot));
        }
        if (shouldHandleManualCraftingResultAction(action, slot)) {
            handleManualCraftingResultAction(player, action);
            return;
        }
        if (shouldHandleManualWorkspaceResultAction(action, slot)) {
            handleManualWorkspaceResultAction(player, action, this.slots.get(slot));
            return;
        }
        super.doAction(player, action, slot, id);
    }

    @Override
    public boolean hasIngredient(net.minecraft.world.item.crafting.Ingredient ingredient,
                                 it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<Object> reservedAmounts) {
        if (getManualWorkspaceMode() == ManualWorkspaceMode.CRAFTING) {
            return super.hasIngredient(ingredient, reservedAmounts);
        }
        for (var slot : getCurrentManualWorkspaceInputSlots()) {
            var stackInSlot = slot.getItem();
            if (!stackInSlot.isEmpty() && ingredient.test(stackInSlot)) {
                var reservedAmount = reservedAmounts.getOrDefault(slot, 0);
                if (stackInSlot.getCount() > reservedAmount) {
                    reservedAmounts.merge(slot, 1, Integer::sum);
                    return true;
                }
            }
        }
        var clientRepo = getClientRepo();
        if (clientRepo != null && getLinkStatus().connected()) {
            for (var stack : clientRepo.getByIngredient(ingredient)) {
                var reservedAmount = reservedAmounts.getOrDefault(stack, 0);
                if (stack.getStoredAmount() - reservedAmount >= 1) {
                    reservedAmounts.merge(stack, 1, Integer::sum);
                    return true;
                }
            }
        }
        return false;
    }

    private List<Slot> getCurrentManualWorkspaceInputSlots() {
        List<Slot> slots = new ArrayList<>();
        switch (getManualWorkspaceMode()) {
            case CRAFTING -> slots.addAll(getSlots(SlotSemantics.CRAFTING_GRID));
            case SMITHING -> {
                addIfNotNull(slots, manualSmithingTemplateSlot);
                addIfNotNull(slots, manualSmithingBaseSlot);
                addIfNotNull(slots, manualSmithingAdditionSlot);
            }
            case ANVIL -> {
                addIfNotNull(slots, manualAnvilLeftSlot);
                addIfNotNull(slots, manualAnvilRightSlot);
            }
            case STONECUTTER -> addIfNotNull(slots, manualStonecutterInputSlot);
        }
        return slots;
    }

    private static void addIfNotNull(List<Slot> slots, @Nullable Slot slot) {
        if (slot != null) {
            slots.add(slot);
        }
    }

    public EncodingMode getPatternEncodingMode() {
        if (isClientSide()) {
            return EncodingMode.values()[syncedPatternEncodingMode];
        }
        return patternEncodingLogic == null ? EncodingMode.PROCESSING : patternEncodingLogic.getMode();
    }

    @Contract("null -> false")
    public boolean canModifyAmountForSlot(@Nullable Slot slot) {
        return isProcessingPatternSlot(slot) && slot.hasItem();
    }

    @Contract("null -> false")
    public boolean isProcessingPatternSlot(@Nullable Slot slot) {
        if (slot == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return false;
        }

        for (var processingOutputSlot : processingOutputSlots) {
            if (processingOutputSlot == slot) {
                return true;
            }
        }

        for (var processingInputSlot : processingInputSlots) {
            if (processingInputSlot == slot) {
                return true;
            }
        }

        return false;
    }

    public void setPatternEncodingMode(EncodingMode mode) {
        if (mode != EncodingMode.PROCESSING) pendingOmniversalRecipe = null;
        if (isClientSide()) {
            syncedPatternEncodingMode = mode.ordinal();
            PacketDistributor.sendToServer(new PatternEncodingModePacket(containerId, mode));
            return;
        }
        if (patternEncodingLogic != null) {
            patternEncodingLogic.setMode(mode);
            syncedPatternEncodingMode = mode.ordinal();
            updatePatternPreview(mode);
            broadcastChanges();
        }
    }

    @Override
    public void slotsChanged(Container inventory) {
        updateManualWorkspaceResults();
        updatePatternPreview(getPatternEncodingMode());
        super.slotsChanged(inventory);
    }

    private void updateManualWorkspaceResults() {
        updateManualCraftingResult();
        updateManualSmithingResult();
        updateManualAnvilResult();
        updateManualStonecutterResult();
    }


    private void applyManualWorkspaceSlotActivation(ManualWorkspaceMode mode) {
        boolean crafting = mode == ManualWorkspaceMode.CRAFTING;
        boolean smithing = mode == ManualWorkspaceMode.SMITHING;
        boolean anvil = mode == ManualWorkspaceMode.ANVIL;
        boolean stonecutter = mode == ManualWorkspaceMode.STONECUTTER;

        setManualSlotActive(manualSmithingTemplateSlot, smithing);
        setManualSlotActive(manualSmithingBaseSlot, smithing);
        setManualSlotActive(manualSmithingAdditionSlot, smithing);
        setManualSlotActive(manualSmithingResultSlot, smithing);

        setManualSlotActive(manualAnvilLeftSlot, anvil);
        setManualSlotActive(manualAnvilRightSlot, anvil);
        setManualSlotActive(manualAnvilResultSlot, anvil);

        setManualSlotActive(manualStonecutterInputSlot, stonecutter);
        setManualSlotActive(manualStonecutterResultSlot, stonecutter);

        for (var slot : getSlots(SlotSemantics.CRAFTING_GRID)) {
            setManualSlotActive(slot, crafting);
        }
        for (var slot : getSlots(SlotSemantics.CRAFTING_RESULT)) {
            setManualSlotActive(slot, crafting);
        }
    }

    private static void setManualSlotActive(@Nullable Slot slot, boolean active) {
        if (slot == null) {
            return;
        }
        if (slot instanceof AppEngSlot appEngSlot) {
            appEngSlot.setActive(active);
        } else if (slot instanceof WcwtActivatableSlot activatableSlot) {
            activatableSlot.setWcwtActive(active);
        }
    }

    private void updateManualCraftingResult() {
        if (getManualWorkspaceMode() != ManualWorkspaceMode.CRAFTING) {
            return;
        }

        var ingredients = new ArrayList<ItemStack>(9);
        for (Slot slot : getSlots(SlotSemantics.CRAFTING_GRID)) {
            ingredients.add(slot.getItem().copy());
        }

        var input = CraftingInput.of(3, 3, ingredients);
        var level = getPlayer().level();
        RecipeHolder<CraftingRecipe> recipe =
                WcwtPolymorphCompat.getCraftingRecipe(this, input, level, getPlayer()).orElse(null);
        setCraftingTermCurrentRecipe(this, recipe);

        ItemStack result = recipe == null
                ? ItemStack.EMPTY
                : recipe.value().assemble(input, level.registryAccess());
        for (Slot slot : getSlots(SlotSemantics.CRAFTING_RESULT)) {
            slot.set(result.copy());
        }
    }

    private void updateManualSmithingResult() {
        if (menuHost == null) {
            return;
        }
        var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_SMITHING);
        if (inv == null) {
            return;
        }
        manualSmithingBridge.syncFrom(inv);
        updateManualSmithingPolymorphResult(inv);
    }

    private void updateManualSmithingPolymorphResult(InternalInventory inventory) {
        if (getManualWorkspaceMode() != ManualWorkspaceMode.SMITHING) {
            return;
        }
        var input = new SmithingRecipeInput(
                inventory.getStackInSlot(0).copy(),
                inventory.getStackInSlot(1).copy(),
                inventory.getStackInSlot(2).copy());
        var level = getPlayer().level();
        RecipeHolder<SmithingRecipe> recipe =
                WcwtPolymorphCompat.getSmithingRecipe(this, input, level, getPlayer()).orElse(null);
        if (recipe == null) {
            manualSmithingBridge.setSelectedRecipe(null);
            manualSmithingBridge.getResultContainer().setItem(0, ItemStack.EMPTY);
            return;
        }

        ItemStack result = recipe.value().assemble(input, level.registryAccess());
        if (!result.isItemEnabled(level.enabledFeatures())) {
            manualSmithingBridge.setSelectedRecipe(null);
            manualSmithingBridge.getResultContainer().setItem(0, ItemStack.EMPTY);
            return;
        }
        manualSmithingBridge.setSelectedRecipe(recipe);
        manualSmithingBridge.getResultContainer().setRecipeUsed(recipe);
        manualSmithingBridge.getResultContainer().setItem(0, result);
    }

    private void updateManualAnvilResult() {
        if (menuHost == null) {
            return;
        }
        var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_ANVIL);
        if (inv == null) {
            return;
        }

        var left = inv.getStackInSlot(0);
        var right = inv.getStackInSlot(1);
        if (left.isEmpty()) {
            manualAnvilBridge.syncFrom(ItemStack.EMPTY, ItemStack.EMPTY, manualAnvilName);
            manualAnvilCost = 0;
            return;
        }

        manualAnvilBridge.syncFrom(left, right, manualAnvilName);
        manualAnvilCost = manualAnvilBridge.getCost();
    }

    public boolean isTerminalCollapsed() {
        if (menuHost != null) {
            return menuHost.isTerminalCollapsed();
        }
        return syncedTerminalCollapsed;
    }

    public void setTerminalCollapsed(boolean collapsed) {
        syncedTerminalCollapsed = collapsed;
        if (menuHost != null) {
            menuHost.setTerminalCollapsed(collapsed);
        }
        if (!isClientSide()) {
            broadcastChanges();
        }
    }

    @Nullable
    public Slot getEncodedPatternSlot() {
        return encodedPatternSlot;
    }

    public List<RecipeHolder<StonecutterRecipe>> getManualStonecutterRecipes() {
        updateManualStonecutterRecipes();
        return manualStonecutterRecipes;
    }

    @Nullable
    public ResourceLocation getManualStonecutterRecipeId() {
        updateManualStonecutterRecipes();
        return manualStonecutterRecipeId;
    }

    public void setManualStonecutterRecipeId(@Nullable ResourceLocation recipeId) {
        manualStonecutterPendingSyncedIndex = -1;
        updateManualStonecutterRecipes();
        if (recipeId == null) {
            manualStonecutterRecipeId = null;
            manualStonecutterSelectedIndex = -1;
        } else {
            int found = -1;
            for (int i = 0; i < manualStonecutterRecipes.size(); i++) {
                if (manualStonecutterRecipes.get(i).id().equals(recipeId)) {
                    found = i;
                    break;
                }
            }
            manualStonecutterSelectedIndex = found;
            manualStonecutterRecipeId = found >= 0 ? manualStonecutterRecipes.get(found).id() : null;
        }
        updateManualStonecutterResult();
        if (!isClientSide()) {
            broadcastChanges();
        }
    }

    private void syncManualStonecutterRecipeIdFromIndex() {
        updateManualStonecutterRecipes();
        if (manualStonecutterSelectedIndex >= 0 && manualStonecutterSelectedIndex < manualStonecutterRecipes.size()) {
            manualStonecutterRecipeId = manualStonecutterRecipes.get(manualStonecutterSelectedIndex).id();
        } else {
            manualStonecutterRecipeId = null;
        }
    }

    private void updateManualStonecutterRecipes() {
        ItemStack inputStack = ItemStack.EMPTY;
        if (menuHost != null) {
            var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
            if (inv != null) {
                inputStack = inv.getStackInSlot(0);
            }
        }
        AEItemKey inputKey = inputStack.isEmpty() ? null : AEItemKey.of(inputStack);
        RecipeManager recipeManager = inputKey == null ? null : getPlayer().level().getRecipeManager();
        if (Objects.equals(inputKey, manualStonecutterRecipesInputKey)
                && recipeManager == manualStonecutterRecipesManager) {
            validateManualStonecutterSelection();
            return;
        }
        manualStonecutterRecipesInputKey = inputKey;
        manualStonecutterRecipesManager = recipeManager;
        manualStonecutterRecipes.clear();
        if (inputKey == null) {
            manualStonecutterRecipeId = null;
            manualStonecutterSelectedIndex = -1;
            return;
        }
        var level = getPlayer().level();
        var recipeInput = new SingleRecipeInput(inputStack.copyWithCount(1));
        manualStonecutterRecipes.addAll(
                level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, recipeInput, level));
        if (manualStonecutterRecipeId == null && manualStonecutterSelectedIndex < 0
                && manualStonecutterPendingSyncedIndex >= 0
                && manualStonecutterPendingSyncedIndex < manualStonecutterRecipes.size()) {
            manualStonecutterSelectedIndex = manualStonecutterPendingSyncedIndex;
            manualStonecutterPendingSyncedIndex = -1;
        }
        validateManualStonecutterSelection();
    }

    private void validateManualStonecutterSelection() {
        if (manualStonecutterRecipes.isEmpty()) {
            manualStonecutterRecipeId = null;
            manualStonecutterSelectedIndex = -1;
            return;
        }
        if (manualStonecutterRecipeId != null) {
            for (int i = 0; i < manualStonecutterRecipes.size(); i++) {
                if (manualStonecutterRecipes.get(i).id().equals(manualStonecutterRecipeId)) {
                    manualStonecutterSelectedIndex = i;
                    return;
                }
            }
        }
        if (manualStonecutterSelectedIndex >= 0 && manualStonecutterSelectedIndex < manualStonecutterRecipes.size()) {
            manualStonecutterRecipeId = manualStonecutterRecipes.get(manualStonecutterSelectedIndex).id();
            return;
        }
        manualStonecutterRecipeId = null;
        manualStonecutterSelectedIndex = -1;
    }

    private void updateManualStonecutterResult() {
        updateManualStonecutterRecipes();
        if (menuHost == null) {
            manualStonecutterResultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        if (inv == null || inv.getStackInSlot(0).isEmpty()
                || manualStonecutterSelectedIndex < 0
                || manualStonecutterSelectedIndex >= manualStonecutterRecipes.size()) {
            manualStonecutterResultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        var recipe = manualStonecutterRecipes.get(manualStonecutterSelectedIndex);
        var level = getPlayer().level();
        ItemStack result = recipe.value().assemble(
                new SingleRecipeInput(inv.getStackInSlot(0).copyWithCount(1)), level.registryAccess());
        if (!result.isItemEnabled(level.enabledFeatures())) {
            manualStonecutterResultContainer.setItem(0, ItemStack.EMPTY);
            return;
        }
        manualStonecutterResultContainer.setRecipeUsed(recipe);
        manualStonecutterResultContainer.setItem(0, result);
    }

    private void takeManualStonecutterResult(Player player, ItemStack stack) {
        var inv = menuHost == null ? null
                : menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        if (inv == null) {
            return;
        }
        ItemStack current = inv.getStackInSlot(0);
        if (current.isEmpty()) {
            return;
        }
        ItemStack[] before = new ItemStack[] { current.copy() };
        stack.onCraftedBy(player.level(), player, stack.getCount());
        manualStonecutterResultContainer.awardUsedRecipes(player, List.of(current.copy()));
        ItemStack remaining = current.copy();
        remaining.shrink(1);
        inv.setItemDirect(0, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        playManualStonecutterSound(player);
        if (remaining.isEmpty()) {
            restockManualWorkspaceInputsAeStyle(inv, before);
        }
        updateManualStonecutterResult();
    }

    private void playManualStonecutterSound(Player player) {
        long gameTime = player.level().getGameTime();
        if (lastManualStonecutterSoundTime != gameTime) {
            lastManualStonecutterSoundTime = gameTime;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    private static String normalizeManualAnvilName(String name) {
        if (name == null) {
            return "";
        }
        String filtered = net.minecraft.util.StringUtil.filterText(name);
        return filtered.length() <= AnvilMenu.MAX_NAME_LENGTH
                ? filtered
                : filtered.substring(0, AnvilMenu.MAX_NAME_LENGTH);
    }

    public List<RecipeHolder<StonecutterRecipe>> getStonecuttingRecipes() {
        updateStonecuttingRecipes();
        return stonecuttingRecipes;
    }

    @Nullable
    public ResourceLocation getStonecuttingRecipeId() {
        return patternEncodingLogic == null ? null : patternEncodingLogic.getStonecuttingRecipeId();
    }

    public void setStonecuttingRecipeId(ResourceLocation id) {
        if (patternEncodingLogic != null) {
            patternEncodingLogic.setStonecuttingRecipeId(id);
            updatePatternPreview(EncodingMode.STONECUTTING);
            broadcastChanges();
        }
    }

    public void cycleProcessingOutput() {
        if (isClientSide() || patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }

        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        var newOutputs = new GenericStack[outputInv.size()];
        for (int i = 0; i < outputInv.size(); i++) {
            if (outputInv.getStack(i) == null) {
                continue;
            }

            // Match AE2: rotate only populated output slots and skip empty gaps.
            for (int j = 1; j < outputInv.size(); j++) {
                var next = outputInv.getStack((i + j) % outputInv.size());
                if (next != null) {
                    newOutputs[i] = next;
                    break;
                }
            }
        }

        for (int i = 0; i < newOutputs.length; i++) {
            outputInv.setStack(i, newOutputs[i]);
        }
        broadcastChanges();
    }

    public boolean canCycleProcessingOutputs() {
        if (patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return false;
        }

        int outputs = 0;
        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        for (int i = 0; i < outputInv.size(); i++) {
            if (outputInv.getStack(i) != null) {
                outputs++;
            }
        }
        return outputs > 1;
    }

    public void clearPatternEncoding() {
        pendingOmniversalRecipe = null;
        if (patternEncodingLogic == null) {
            return;
        }

        if (encodedPatternSlot != null) {
            var encodedPattern = encodedPatternSlot.getItem();
            if (PatternDetailsHelper.isEncodedPattern(encodedPattern)) {
                encodedPatternSlot.set(AEItems.BLANK_PATTERN.stack(encodedPattern.getCount()));
            }
        }

        patternEncodingLogic.getEncodedInputInv().clear();
        patternEncodingLogic.getEncodedOutputInv().clear();
        updatePatternPreview(getPatternEncodingMode());
        broadcastChanges();
    }

    public boolean isPatternSubstitute() {
        return isClientSide() ? syncedPatternSubstitution
                : patternEncodingLogic != null && patternEncodingLogic.isSubstitution();
    }

    public void setPatternSubstitute(boolean substitute) {
        if (patternEncodingLogic != null) {
            patternEncodingLogic.setSubstitution(substitute);
            broadcastChanges();
        }
    }

    public boolean isPatternFluidSubstitute() {
        return isClientSide() ? syncedPatternFluidSubstitution
                : patternEncodingLogic != null && patternEncodingLogic.isFluidSubstitution();
    }

    public void setPatternFluidSubstitute(boolean substitute) {
        if (patternEncodingLogic != null) {
            patternEncodingLogic.setFluidSubstitution(substitute);
            broadcastChanges();
        }
    }

    public boolean isManualCraftingItemSubstitution() {
        return manualCraftingItemSubstitution;
    }

    public void setManualCraftingItemSubstitution(boolean substitute) {
        if (manualCraftingItemSubstitution != substitute) {
            manualCraftingItemSubstitution = substitute;
            if (menuHost != null) {
                menuHost.setManualCraftingItemSubstitution(substitute);
            }
            broadcastChanges();
        }
    }

    public boolean isManualCraftingFluidSubstitution() {
        return manualCraftingFluidSubstitution;
    }

    public void setManualCraftingFluidSubstitution(boolean substitute) {
        if (manualCraftingFluidSubstitution != substitute) {
            manualCraftingFluidSubstitution = substitute;
            if (menuHost != null) {
                menuHost.setManualCraftingFluidSubstitution(substitute);
            }
            broadcastChanges();
        }
    }

    public void handlePatternEncodingOption(int action, boolean value) {
        switch (action) {
            case PatternEncodingOptionPacket.ACTION_CLEAR -> clearPatternEncoding();
            case PatternEncodingOptionPacket.ACTION_SUBSTITUTE -> setPatternSubstitute(value);
            case PatternEncodingOptionPacket.ACTION_FLUID_SUBSTITUTE -> setPatternFluidSubstitute(value);
            case PatternEncodingOptionPacket.ACTION_PROCESSING_MERGE_MATERIALS -> {
                processingMaterialsMerge = value;
                if (menuHost != null) {
                    menuHost.setProcessingMaterialsMerge(value);
                }
                if (value && patternEncodingLogic != null && getPatternEncodingMode() == EncodingMode.PROCESSING) {
                    wcwtMergeProcessingGuard = true;
                    try {
                        mergeProcessingPatternInputs();
                    } finally {
                        wcwtMergeProcessingGuard = false;
                    }
                }
            }
            default -> {
            }
        }
    }

    public boolean isProcessingMaterialsMerge() {
        return processingMaterialsMerge;
    }

    @Override
    public void broadcastChanges() {
        long totalStartNs = 0L;
        long preSuperNs = 0L;
        long superNs = 0L;
        long refreshNs = 0L;
        long mergeNs = 0L;
        long providerSyncNs = 0L;
        boolean didProviderSync = false;
        int cooldownBefore = patternProviderSyncCooldown;
        int skippedConnectionRefreshes = 0;
        if (DEBUG_PERF && isServerSide()) {
            totalStartNs = System.nanoTime();
        }
        if (isServerSide() && menuHost != null) {
            long stageStartNs = DEBUG_PERF ? System.nanoTime() : 0L;
            menuHost.refreshMenuSyncState();
            if (DEBUG_PERF) {
                refreshNs = System.nanoTime() - stageStartNs;
            }
        }
        if (isServerSide() && !wcwtMergeProcessingGuard && processingMaterialsMerge
                && getPatternEncodingMode() == EncodingMode.PROCESSING && patternEncodingLogic != null) {
            wcwtMergeProcessingGuard = true;
            try {
                long stageStartNs = DEBUG_PERF ? System.nanoTime() : 0L;
                mergeProcessingPatternInputs();
                if (DEBUG_PERF) {
                    mergeNs = System.nanoTime() - stageStartNs;
                }
            } finally {
                wcwtMergeProcessingGuard = false;
            }
        }
        if (isServerSide() && pendingProviderListRefresh && getPlayer() instanceof ServerPlayer serverPlayer) {
            pendingProviderListRefresh = false;
            sendPatternProviderList(serverPlayer, pendingProviderListSearchText, true);
            patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        }
        if (isServerSide() && getPlayer() instanceof ServerPlayer serverPlayer) {
            boolean shouldSyncProviders = shouldSyncPatternProviders(serverPlayer);
            if (shouldSyncProviders && patternProviderSyncCooldown <= 0) {
                long stageStartNs = DEBUG_PERF ? System.nanoTime() : 0L;
                didProviderSync = sendPatternProviderList(serverPlayer, "", false);
                patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
                if (DEBUG_PERF) {
                    providerSyncNs = System.nanoTime() - stageStartNs;
                }
            } else if (shouldSyncProviders) {
                patternProviderSyncCooldown--;
            } else {
                patternProviderSyncCooldown = 0;
            }
        }
        if (isServerSide() && menuHost != null && getPlayer() instanceof ServerPlayer drivePlayer) {
            driveSession.tick(drivePlayer, getMenuGrid(),
                    menuHost.getCurrentExtendedUI() == IExtendedUIHost.ExtendedUIType.DRIVE
                            && menuHost.getUpgrades().isInstalled(com.lhy.wcwt.init.ModItems.DRIVE_CARD.get()));
        }
        if (DEBUG_PERF && isServerSide()) {
            preSuperNs = System.nanoTime() - totalStartNs;
        }
        long superStartNs = DEBUG_PERF && isServerSide() ? System.nanoTime() : 0L;
        boolean didInventorySync = shouldRunInventorySync();
        if (DEBUG_BLANK_PATTERN_SYNC && isServerSide()) {
            logBlankPatternSync("broadcast.preSuper",
                    "didInventorySync={}, lastInventorySyncTick={}, gameTick={}, blankSlot={}, encodedSlot={}, linkStatus={}",
                    didInventorySync,
                    lastInventorySyncTick,
                    getPlayer() != null ? getPlayer().level().getGameTime() : -1L,
                    summarizeItem(blankPatternSlot != null ? blankPatternSlot.getItem() : ItemStack.EMPTY),
                    summarizeItem(encodedPatternSlot != null ? encodedPatternSlot.getItem() : ItemStack.EMPTY),
                    getLinkStatus());
        }
        if (didInventorySync) {
            super.broadcastChanges();
        } else if (menuHost != null) {
            menuHost.consumeSkippedConnectedAccessPointUpdates();
        }
        if (DEBUG_PERF && isServerSide() && menuHost != null) {
            skippedConnectionRefreshes = menuHost.consumeSkippedConnectedAccessPointUpdates();
        }
        if (DEBUG_PERF && isServerSide()) {
            superNs = System.nanoTime() - superStartNs;
        }
        if (DEBUG_PERF && isServerSide()) {
            long totalNs = System.nanoTime() - totalStartNs;
            if (totalNs >= PERF_LOG_THRESHOLD_NS
                    || preSuperNs >= PERF_LOG_THRESHOLD_NS
                    || superNs >= PERF_LOG_THRESHOLD_NS
                    || refreshNs >= PERF_LOG_THRESHOLD_NS
                    || mergeNs >= PERF_LOG_THRESHOLD_NS
                    || providerSyncNs >= PERF_LOG_THRESHOLD_NS
                    || didProviderSync
                    || (!didInventorySync && DEBUG_PERF_SKIPPED_INVENTORY_SYNC)) {
                String playerName = getPlayer() != null ? getPlayer().getScoreboardName() : "<unknown>";
                WcwtMod.LOGGER.info(
                        "WCWT perf: broadcastChanges player={}, totalMs={}, preSuperMs={}, superMs={}, refreshMs={}, mergeMs={}, providerSyncMs={}, providerSync={}, inventorySync={}, inventorySyncInterval={}, skippedConnectionRefreshes={}, cooldownBefore={}, cooldownAfter={}, mode={}, processingMerge={}",
                        playerName,
                        formatPerfMs(totalNs),
                        formatPerfMs(preSuperNs),
                        formatPerfMs(superNs),
                        formatPerfMs(refreshNs),
                        formatPerfMs(mergeNs),
                        formatPerfMs(providerSyncNs),
                        didProviderSync,
                        didInventorySync,
                        INVENTORY_SYNC_INTERVAL_TICKS,
                        skippedConnectionRefreshes,
                        cooldownBefore,
                        patternProviderSyncCooldown,
                        getPatternEncodingMode(),
                        processingMaterialsMerge);
            }
        }
    }

    private boolean shouldRunInventorySync() {
        if (!isServerSide() || INVENTORY_SYNC_INTERVAL_TICKS <= 1L) {
            return true;
        }
        long tick = getPlayer().level().getGameTime();
        if (lastInventorySyncTick == Long.MIN_VALUE
                || tick - lastInventorySyncTick >= INVENTORY_SYNC_INTERVAL_TICKS) {
            lastInventorySyncTick = tick;
            return true;
        }
        return false;
    }

    private static String formatPerfMs(long nanos) {
        return String.format(java.util.Locale.ROOT, "%.3f", nanos / 1_000_000.0D);
    }

    public void requestPatternProviderSyncSubscription() {
        if (isServerSide() && getPlayer() instanceof ServerPlayer serverPlayer) {
            renewPatternProviderSubscription(serverPlayer.serverLevel().getGameTime());
        }
    }

    private void renewPatternProviderSubscription(long gameTime) {
        patternProviderSyncSubscriptionUntilTick = Math.max(
                patternProviderSyncSubscriptionUntilTick,
                gameTime + PATTERN_PROVIDER_SYNC_SUBSCRIPTION_TICKS);
    }

    private boolean canServePatternProviderRequest(long gameTime) {
        return lastPatternProviderRequestTick == Long.MIN_VALUE || gameTime - lastPatternProviderRequestTick >= 5L;
    }

    public void requestPatternProviderList(ServerPlayer player, boolean subscribe, String searchText, boolean onlyWhenChanged) {
        long gameTime = player.serverLevel().getGameTime();
        if (subscribe) {
            renewPatternProviderSubscription(gameTime);
        }
        // The regular sync already checks for changes while the subscription is active.
        if ((!onlyWhenChanged || !shouldSyncPatternProviders(player)) && canServePatternProviderRequest(gameTime)) {
            lastPatternProviderRequestTick = gameTime;
            sendPatternProviderList(player, searchText, !onlyWhenChanged);
            patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        }
    }

    private boolean sendPatternProviderList(ServerPlayer player, @Nullable String searchText, boolean force) {
        long signature = uploadTargets.signature();
        if (!force && signature == lastSyncedProviderSignature) {
            return false;
        }
        PacketDistributor.sendToPlayer(player,
                PatternProviderListPacket.buildForPlayer(player, searchText, uploadTargets.providers()));
        lastSyncedProviderSignature = signature;
        return true;
    }

    public void deferClientPatternProviderList(PatternProviderListPacket packet) {
        deferredClientProviderList = packet;
    }

    public @Nullable PatternProviderListPacket takeDeferredClientPatternProviderList() {
        var packet = deferredClientProviderList;
        deferredClientProviderList = null;
        return packet;
    }

    /** Visible pattern providers in terminal order, scanned at most once per server tick. */
    public boolean undoDiskPatternUpload(ServerPlayer player) {
        return uploadTargets.undoDiskUpload(player);
    }

    public List<PatternContainer> getPatternProviders() {
        return uploadTargets.providers();
    }

    @Nullable
    public PatternContainer findPatternProvider(long providerId) {
        return uploadTargets.providerById(providerId);
    }

    /** Pushes a fresh provider list on the next {@code broadcastChanges}, coalescing several actions per tick. */
    public void markPatternProvidersDirty(@Nullable String searchText) {
        pendingProviderListRefresh = true;
        pendingProviderListSearchText = searchText;
    }

    private boolean shouldSyncPatternProviders(ServerPlayer serverPlayer) {
        return WcwtServerConfig.patternProviderActiveRefresh()
                && serverPlayer.serverLevel().getGameTime() <= patternProviderSyncSubscriptionUntilTick;
    }

    private static boolean isValidEncodingModeOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < EncodingMode.values().length;
    }

    private boolean returnBlankPatternFromMatrixUpload(int count) {
        if (count <= 0) {
            return true;
        }

        ItemStack remainingBlanks = AEItems.BLANK_PATTERN.stack(count);
        if (blankPatternSlot != null && blankPatternSlot.mayPlace(remainingBlanks)) {
            remainingBlanks = blankPatternSlot.safeInsert(remainingBlanks);
            if (remainingBlanks.isEmpty()) {
                return true;
            }
        }

        try {
            var blankKey = AEItemKey.of(AEItems.BLANK_PATTERN.asItem());
            long inserted = StorageHelper.poweredInsert(energySource, storage, blankKey,
                    remainingBlanks.getCount(), getActionSource());
            return inserted >= remainingBlanks.getCount();
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Server: one drive panel action; the session validates drive and slot against this grid. */
    public void handleDriveAction(ServerPlayer player, com.lhy.wcwt.network.DriveActionPacket packet) {
        if (menuHost == null || menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.DRIVE) {
            return;
        }
        driveSession.handle(player, this, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: batch-import JEI/EMI bookmarks into the currently selected drive cell's config inventory. */
    public void handleDriveImportBookmarks(ServerPlayer player,
                                           com.lhy.wcwt.network.DriveImportBookmarksPacket packet) {
        if (menuHost == null || menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.DRIVE) {
            return;
        }
        driveSession.importBookmarks(player, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: records the client's currently visible/filtered drive order for Shift-click cell insertion. */
    public void handleDriveVisibleOrder(com.lhy.wcwt.network.DriveVisibleOrderPacket packet) {
        if (menuHost == null || menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.DRIVE) {
            return;
        }
        driveSession.setVisibleDriveOrder(packet.positions());
    }

    @Nullable
    private appeng.api.networking.IGrid getMenuGrid() {
        if (menuHost instanceof appeng.api.networking.security.IActionHost host) {
            var node = host.getActionableNode();
            if (node != null) {
                return node.getGrid();
            }
        }
        Object target = getTarget();
        if (target instanceof appeng.api.networking.security.IActionHost host
                && host.getActionableNode() != null) {
            return host.getActionableNode().getGrid();
        }
        return null;
    }

    public long practiceStoredLogs() {
        var grid = getMenuGrid();
        return grid == null ? 0 : grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.OAK_LOG));
    }

    public List<GenericStack> practiceEncodingInputs() {
        return patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING
                ? List.of() : Arrays.asList(copyConfigStacks(patternEncodingLogic.getEncodedInputInv()));
    }

    public List<GenericStack> practiceEncodingOutputs() {
        return patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING
                ? List.of() : Arrays.asList(copyConfigStacks(patternEncodingLogic.getEncodedOutputInv()));
    }

    public boolean practiceHasEncodedPattern() {
        return PatternDetailsHelper.isEncodedPattern(getEncodedPatternSlot().getItem())
                || getPatternCacheSlots().stream().anyMatch(slot -> PatternDetailsHelper.isEncodedPattern(slot.getItem()));
    }

    private void addPatternEncodingSlots() {
        if (patternEncodingLogic == null) {
            return;
        }

        var encodedInputs = patternEncodingLogic.getEncodedInputInv().createMenuWrapper();
        var encodedOutputs = patternEncodingLogic.getEncodedOutputInv().createMenuWrapper();

        for (int i = 0; i < patternCraftingSlots.length; i++) {
            addSlot(patternCraftingSlots[i] = new FakeSlot(encodedInputs, i), WcwtSlotSemantics.WCWT_PATTERN_CRAFTING_GRID);
            patternCraftingSlots[i].setHideAmount(true);
        }
        for (int i = 0; i < processingInputSlots.length; i++) {
            addSlot(processingInputSlots[i] = new FakeSlot(encodedInputs, i), WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS);
        }
        for (int i = 0; i < processingOutputSlots.length; i++) {
            addSlot(processingOutputSlots[i] = new FakeSlot(encodedOutputs, i), WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS);
        }
        processingOutputSlots[0].setIcon(appeng.client.gui.Icon.BACKGROUND_PRIMARY_OUTPUT);

        addSlot(stonecuttingInputSlot = new FakeSlot(encodedInputs, 0), WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT);
        stonecuttingInputSlot.setHideAmount(true);

        addSlot(smithingTableTemplateSlot = new FakeSlot(encodedInputs, 0), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_TEMPLATE);
        smithingTableTemplateSlot.setHideAmount(true);
        addSlot(smithingTableBaseSlot = new FakeSlot(encodedInputs, 1), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_BASE);
        smithingTableBaseSlot.setHideAmount(true);
        addSlot(smithingTableAdditionSlot = new FakeSlot(encodedInputs, 2), WcwtSlotSemantics.WCWT_PATTERN_SMITHING_ADDITION);
        smithingTableAdditionSlot.setHideAmount(true);

        patternPreviewSlot = new PatternTermSlot();
        patternPreviewSlot.setActive(false);
        addSlot(patternPreviewSlot, WcwtSlotSemantics.WCWT_PATTERN_PREVIEW);

        blankPatternSlot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.BLANK_PATTERN,
                patternEncodingLogic.getBlankPatternInv(), 0);
        addSlot(blankPatternSlot, SlotSemantics.BLANK_PATTERN);

        encodedPatternSlot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN,
                patternEncodingLogic.getEncodedPatternInv(), 0);
        encodedPatternSlot.setStackLimit(1);
        encodedPatternSlot.setIcon(null);
        addSlot(encodedPatternSlot, SlotSemantics.ENCODED_PATTERN);
    }

    @Override
    public void setItem(int slotID, int stateId, ItemStack stack) {
        super.setItem(slotID, stateId, stack);
        updatePatternPreview(getPatternEncodingMode());
    }

    @Override
    public void initializeContents(int stateId, List<ItemStack> items, ItemStack carried) {
        super.initializeContents(stateId, items, carried);
        updatePatternPreview(getPatternEncodingMode());
    }

    public void encodePattern(EncodingMode mode) {
        encodePattern(mode, false, "", false);
    }

    public void encodePattern(EncodingMode mode, boolean uploadEnabled, String providerSearchText,
                              boolean fallbackToEditSlot) {
        encodePattern(mode, uploadEnabled, providerSearchText, fallbackToEditSlot, List.of());
    }

    public void encodePattern(EncodingMode mode, boolean uploadEnabled, String providerSearchText,
                              boolean fallbackToEditSlot, List<Component> localizedProviderMatches) {
        if (isClientSide()) {
            logEncode("client clicked encode, mode={}", mode);
            PacketDistributor.sendToServer(new EncodePatternPacket(mode, uploadEnabled, providerSearchText,
                    fallbackToEditSlot));
            return;
        }

        tryFillBlankPatternFromNetwork();

        if (patternEncodingLogic == null || blankPatternSlot == null || encodedPatternSlot == null) {
            logEncode("missing patternEncodingLogic or pattern slots, mode={}", mode);
            return;
        }

        logEncode("start mode={}, blank={}, inputs={}, outputs={}",
                mode, blankPatternSlot.getItem(), summarizeConfig(patternEncodingLogic.getEncodedInputInv()),
                summarizeConfig(patternEncodingLogic.getEncodedOutputInv()));

        ItemStack encodedPattern;
        try {
            encodedPattern = createEncodedPattern(mode);
            if (mode == EncodingMode.PROCESSING && pendingOmniversalRecipe != null
                    && encodedPattern != null && !encodedPattern.isEmpty()) {
                encodedPattern = com.lhy.wcwt.compat.UselessModCompat.encode(
                        encodedPattern, pendingOmniversalRecipe, getPlayer().level());
                // A stale/mismatched selection must not consume a blank or overwrite an existing pattern.
                if (encodedPattern.isEmpty()) return;
            }
        } catch (Exception e) {
            if (DEBUG_ENCODE) {
                com.lhy.wcwt.WcwtMod.LOGGER.warn("WCWT encode debug: exception mode={}", mode, e);
            }
            return;
        }
        if (encodedPattern == null || encodedPattern.isEmpty()) {
            logEncode("encoded pattern is empty, mode={}", mode);
            if (pendingOmniversalRecipe != null) return;
            clearEncodedPatternOnly();
            return;
        }

        ItemStack encodeOutput = encodedPatternSlot.getItem();
        if (!encodeOutput.isEmpty()
                && !PatternDetailsHelper.isEncodedPattern(encodeOutput)
                && !AEItems.BLANK_PATTERN.is(encodeOutput)) {
            logEncode("encoded pattern slot contains invalid item, mode={}, existing={}",
                    mode, encodeOutput);
            return;
        }
        if (encodeOutput.isEmpty()) {
            if (!hasBlankPatternForEncoding()) {
                logEncode("no consumable pattern source, mode={}, blank={}",
                        mode, blankPatternSlot.getItem());
                return;
            }
            consumeBlankPatternForEncoding();
        }

        ResourceLocation recipeId = resolveEncodedPatternRecipeId(mode);
        String rawProviderSearchText = resolvePatternUploadSearchText(mode, providerSearchText, recipeId);
        String resolvedProviderSearchText = normalizeProviderSearchText(rawProviderSearchText);
        logPatternUploadDebug(
                "server encode resolved player={}, mode={}, uploadEnabled={}, fallbackToEditSlot={}, packetSearchText={}, recipeId={}, rawSearchText={}, resolvedSearchText={}",
                getPlayer().getScoreboardName(), mode, uploadEnabled, fallbackToEditSlot, providerSearchText,
                recipeId, rawProviderSearchText, resolvedProviderSearchText);
        ExtendedAePlusPatternMetadata.writeEncoder(encodedPattern, getPlayer().getScoreboardName());
        writePatternUploadMetadata(encodedPattern, resolvedProviderSearchText);
        logPatternUploadDebug("server encoded metadata player={}, metadata={}, encoded={}",
                getPlayer().getScoreboardName(), PatternUploadMetadata.getProviderSearchText(encodedPattern), encodedPattern);

        boolean editingExisting = PatternDetailsHelper.isEncodedPattern(encodeOutput);
        boolean omniversal = mode == EncodingMode.PROCESSING && pendingOmniversalRecipe != null;
        pendingOmniversalRecipe = null;
        encodedPatternSlot.set(encodedPattern);
        // Inventory callbacks may convert or upload the result; always use the actual output slot.
        encodedPattern = encodedPatternSlot.getItem();
        updatePatternPreview(mode);

        if (encodedPattern.isEmpty()) {
            tryFillBlankPatternFromNetwork();
            broadcastChanges();
            return;
        }
        if (omniversal && getPlayer() instanceof ServerPlayer serverPlayer) {
            var result = com.lhy.wcwt.compat.UselessModCompat.upload(menuHost, encodedPattern, serverPlayer);
            if (result != com.lhy.wcwt.compat.UselessModCompat.UploadResult.SKIPPED) {
                encodedPatternSlot.set(ItemStack.EMPTY);
                if (result == com.lhy.wcwt.compat.UselessModCompat.UploadResult.DUPLICATE) {
                    var remainder = patternEncodingLogic.getBlankPatternInv().addItems(AEItems.BLANK_PATTERN.stack());
                    if (!remainder.isEmpty()) serverPlayer.getInventory().placeItemBackInInventory(remainder, false);
                }
                tryFillBlankPatternFromNetwork();
                broadcastChanges();
                return;
            }
        }
        if (uploadEnabled && !omniversal) {
            boolean uploaded;
            try {
                uploaded = tryUploadEncodedPattern(mode, encodedPattern, resolvedProviderSearchText, localizedProviderMatches);
            } catch (RuntimeException | LinkageError e) {
                // The pattern is already in the output slot. An upload integration failing must not leave the
                // encode half done, so it ends as a plain "not uploaded" encode and the cause is reported once.
                warnUploadFailureOnce(e);
                uploaded = false;
            }
            if (uploaded) {
                encodedPatternSlot.set(ItemStack.EMPTY);
                tryFillBlankPatternFromNetwork();
                broadcastChanges();
                return;
            }
        }

        boolean cached = false;
        boolean preferEditSlot = isTerminalCollapsed() || (uploadEnabled && fallbackToEditSlot);
        if (!preferEditSlot && !editingExisting) {
            Slot cacheSlot = findEmptyPatternCacheSlot();
            if (cacheSlot != null) {
                cacheSlot.set(encodedPatternSlot.getItem());
                encodedPatternSlot.set(ItemStack.EMPTY);
                cached = true;
                logEncode("success mode={}, targetSlot=pattern_cache_{}, encoded={}",
                        mode, cacheSlot.index, encodedPattern);
            }
        }
        if (uploadEnabled && mode == EncodingMode.PROCESSING && !omniversal
                && com.lhy.wcwt.compat.plus.PlusPresence.available() && getPlayer() instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable(cached
                    ? "message.wcwt.upload.in_cache" : "message.wcwt.upload.in_editor"), true);
        }
        tryFillBlankPatternFromNetwork();
        logEncode("success mode={}, targetSlot=encoded_edit_slot, encoded={}", mode, encodedPattern);
        broadcastChanges();
    }

    @Nullable
    private ItemStack createEncodedPattern(EncodingMode mode) {
        return switch (mode) {
            case CRAFTING -> encodeCraftingPattern();
            case PROCESSING -> encodeProcessingPattern();
            case SMITHING_TABLE -> encodeSmithingTablePattern();
            case STONECUTTING -> encodeStonecuttingPattern();
        };
    }

    private static final java.util.concurrent.atomic.AtomicBoolean UPLOAD_FAILURE_WARNED =
            new java.util.concurrent.atomic.AtomicBoolean();

    private static void warnUploadFailureOnce(Throwable cause) {
        if (UPLOAD_FAILURE_WARNED.compareAndSet(false, true)) {
            WcwtMod.LOGGER.warn("WCWT pattern auto-upload failed; the pattern stays in the output slot. Further failures are logged at debug level.", cause);
        } else {
            WcwtMod.LOGGER.debug("WCWT pattern auto-upload failed", cause);
        }
    }

    private boolean tryUploadEncodedPattern(EncodingMode mode, ItemStack encodedPattern,
                                            @Nullable String resolvedProviderSearchText,
                                            List<Component> localizedProviderMatches) {
        if (getPlayer() instanceof ServerPlayer serverPlayer
                && serverPlayer.level().dimension().equals(com.lhy.wcwt.practice.WcwtPractice.DIMENSION)) {
            return com.lhy.wcwt.practice.WcwtPractice.upload(serverPlayer, encodedPattern, mode,
                    resolvedProviderSearchText, practiceEncodingInputs(), practiceEncodingOutputs());
        }
        if (mode != EncodingMode.PROCESSING) {
            var matrixUploadResult = uploadTargets.uploadToMatrix(encodedPattern);
            if (matrixUploadResult.state() == WcwtPatternUploadTargets.MatrixUploadState.UPLOADED
                    || matrixUploadResult.state() == WcwtPatternUploadTargets.MatrixUploadState.DUPLICATE_RETURNED) {
                notifyEncodedPatternUpload(resolvedProviderSearchText, matrixUploadResult.providerId(),
                        matrixUploadResult.slot(), null);
                logEncode("matrix upload result={}, mode={}, encoded={}",
                        matrixUploadResult.state(), mode, encodedPattern);
                return true;
            }
            if (!matrixUploadResult.state().allowsProviderFallback()) {
                if (matrixUploadResult.state() == WcwtPatternUploadTargets.MatrixUploadState.AMBIGUOUS
                        && getPlayer() instanceof ServerPlayer serverPlayer) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.wcwt.auto_upload_ambiguous"));
                }
                logEncode("matrix upload stopped result={}, mode={}, encoded={}",
                        matrixUploadResult.state(), mode, encodedPattern);
                return false;
            }
        }

        var uploadAttempt = uploadTargets.uploadToMatchingProvider(
                encodedPattern, resolvedProviderSearchText, localizedProviderMatches);
        if (uploadAttempt == null) {
            return false;
        }
        logPatternUploadDebug(
                "server unique upload attempt player={}, status={}, providerName={}, providerId={}, slot={}, resolvedSearchText={}",
                getPlayer().getScoreboardName(), uploadAttempt.status(),
                uploadAttempt.providerName(), uploadAttempt.providerId(), uploadAttempt.slot(),
                resolvedProviderSearchText);
        if (uploadAttempt.uploaded()) {
            notifyEncodedPatternUpload(resolvedProviderSearchText, uploadAttempt.providerId(),
                    uploadAttempt.slot(), uploadAttempt.providerName());
            logEncode("uploaded mode={}, search={}, provider={}, encoded={}",
                    mode, resolvedProviderSearchText, uploadAttempt.providerName(), encodedPattern);
            return true;
        }
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            var reason = switch (uploadAttempt.status()) {
                case NO_SEARCH_KEY -> Component.translatable("message.wcwt.upload.no_search_key");
                case NO_MATCH -> Component.translatable("message.wcwt.upload.no_match",
                        resolvedProviderSearchText == null ? "" : resolvedProviderSearchText);
                case AMBIGUOUS -> Component.translatable("message.wcwt.upload.multiple_names", resolvedProviderSearchText);
                case NO_SPACE -> Component.translatable("message.wcwt.upload.no_space", uploadAttempt.providerName());
                case UPLOADED -> null;
            };
            if (reason != null) {
                serverPlayer.sendSystemMessage(reason);
            }
        }
        return false;
    }

    private void notifyEncodedPatternUpload(@Nullable String resolvedProviderSearchText, long providerId, int slot,
                                            @Nullable String providerName) {
        if (!(getPlayer() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (providerName != null) {
            serverPlayer.sendSystemMessage(Component.translatable(
                    "extendedae_plus.screen.upload.auto_upload_success", providerName));
        }
        sendPatternProviderList(serverPlayer, resolvedProviderSearchText, true);
        patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        if (providerId > 0 && slot >= 0) {
            PacketDistributor.sendToPlayer(serverPlayer, new PatternProviderFocusPacket(providerId, slot));
        }
    }

    private void clearEncodedPatternOnly() {
        if (encodedPatternSlot == null) {
            return;
        }
        ItemStack encodedPattern = encodedPatternSlot.getItem();
        if (PatternDetailsHelper.isEncodedPattern(encodedPattern)) {
            encodedPatternSlot.set(AEItems.BLANK_PATTERN.stack(encodedPattern.getCount()));
        }
    }

    private boolean hasBlankPatternForEncoding() {
        return AEItems.BLANK_PATTERN.is(blankPatternSlot.getItem());
    }

    private void writePatternUploadMetadata(ItemStack encodedPattern,
                                            @Nullable String providerSearchText) {
        PatternUploadMetadata.write(encodedPattern, providerSearchText);
    }

    @Nullable
    private String resolvePatternUploadSearchText(EncodingMode mode,
                                                  @Nullable String providerSearchText,
                                                  @Nullable ResourceLocation recipeId) {
        String normalized = normalizeProviderSearchText(providerSearchText);
        if (normalized != null) {
            return normalized;
        }
        String fromRecipe = recipeId != null ? normalizeProviderSearchText(recipeId.toString()) : null;
        if (fromRecipe != null) {
            return fromRecipe;
        }
        if (mode != EncodingMode.PROCESSING) {
            return DEFAULT_CRAFTING_PROVIDER_SEARCH_KEY;
        }
        return null;
    }

    @Nullable
    private ResourceLocation resolveEncodedPatternRecipeId(EncodingMode mode) {
        return switch (mode) {
            case CRAFTING -> resolveCraftingRecipeId();
            case SMITHING_TABLE -> resolveSmithingRecipeId();
            case STONECUTTING -> patternEncodingLogic != null ? patternEncodingLogic.getStonecuttingRecipeId() : null;
            case PROCESSING -> null;
        };
    }

    @Nullable
    private ResourceLocation resolveCraftingRecipeId() {
        getCraftingPatternPreview();
        return currentPatternCraftingRecipe == null ? null : currentPatternCraftingRecipe.id();
    }

    @Nullable
    private ResourceLocation resolveSmithingRecipeId() {
        if (patternEncodingLogic == null
                || !(patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey template)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(1) instanceof AEItemKey base)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(2) instanceof AEItemKey addition)) {
            return null;
        }
        var input = new SmithingRecipeInput(template.toStack(), base.toStack(), addition.toStack());
        var level = getPlayer().level();
        var recipe = WcwtPolymorphCompat.getSmithingRecipe(this, input, level, getPlayer()).orElse(null);
        return recipe != null ? recipe.id() : null;
    }

    @Nullable
    private static String normalizeProviderSearchText(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void consumeBlankPatternForEncoding() {
        var blankPattern = blankPatternSlot.getItem();
        blankPattern.shrink(1);
        if (blankPattern.getCount() <= 0) {
            blankPatternSlot.set(ItemStack.EMPTY);
        }
    }



    private void tryFillBlankPatternFromNetwork() {
        if (isClientSide() || patternEncodingLogic == null || blankPatternSlot == null) {
            return;
        }

        try {
            InternalInventory blankInv = patternEncodingLogic.getBlankPatternInv();
            ItemStack current = blankInv.getStackInSlot(0);
            int space = Math.max(0, blankInv.getSlotLimit(0) - current.getCount());
            space = Math.min(space, AEItems.BLANK_PATTERN.stack().getMaxStackSize());
            if (space <= 0) {
                if (DEBUG_BLANK_PATTERN_SYNC) {
                    logBlankPatternSync("autofill.skip_full",
                            "current={}, slotLimit={}",
                            summarizeItem(current),
                            blankInv.getSlotLimit(0));
                }
                return;
            }

            AEItemKey blankKey = AEItemKey.of(AEItems.BLANK_PATTERN.asItem());
            long extracted = StorageHelper.poweredExtraction(energySource, storage, blankKey, space, getActionSource());
            if (extracted <= 0) {
                if (DEBUG_BLANK_PATTERN_SYNC) {
                    logBlankPatternSync("autofill.skip_no_extract",
                            "space={}, current={}, linkStatus={}",
                            space,
                            summarizeItem(current),
                            getLinkStatus());
                }
                return;
            }

            int toInsert = (int) Math.min(extracted, space);
            ItemStack slotStack = blankPatternSlot.getItem();
            if (slotStack.isEmpty()) {
                blankPatternSlot.set(AEItems.BLANK_PATTERN.stack(toInsert));
            } else if (AEItems.BLANK_PATTERN.is(slotStack)) {
                slotStack.grow(toInsert);
                blankPatternSlot.set(slotStack);
            } else {
                returnExtracted(energySource, storage, blankKey, extracted);
                return;
            }

            long leftover = extracted - toInsert;
            if (leftover > 0) {
                returnExtracted(energySource, storage, blankKey, leftover);
            }
            if (DEBUG_BLANK_PATTERN_SYNC) {
                logBlankPatternSync("autofill.success",
                        "space={}, extracted={}, toInsert={}, leftover={}, before={}, after={}, linkStatus={}",
                        space,
                        extracted,
                        toInsert,
                        leftover,
                        summarizeItem(current),
                        summarizeItem(blankPatternSlot.getItem()),
                        getLinkStatus());
            }
            if (initializingMenu) {
                if (DEBUG_BLANK_PATTERN_SYNC) {
                    logBlankPatternSync("autofill.defer_broadcast",
                            "initializingMenu=true, blankSlot={}, encodedSlot={}",
                            summarizeItem(blankPatternSlot.getItem()),
                            summarizeItem(encodedPatternSlot != null ? encodedPatternSlot.getItem() : ItemStack.EMPTY));
                }
                forceInventorySyncOnNextBroadcast();
                return;
            }
            forceInventorySyncOnNextBroadcast();
            broadcastChanges();
        } catch (Exception e) {
            com.lhy.wcwt.WcwtMod.LOGGER.debug("WCWT blank pattern auto-fill failed", e);
        }
    }

    /**
     * 自动回填空白样板会同时改动 blank slot 和底层 ME 库存。
     * 这里强制下一次 broadcastChanges 走完整 AE 菜单同步，避免库存同步节流让客户端 repo/link 状态滞后一拍，
     * 出现“空白样板已补回，但主网络区仍整片发灰”的假断线显示。
     */
    private void forceInventorySyncOnNextBroadcast() {
        if (DEBUG_BLANK_PATTERN_SYNC) {
            logBlankPatternSync("force_inventory_sync",
                    "previousLastInventorySyncTick={}, gameTick={}, blankSlot={}, encodedSlot={}",
                    lastInventorySyncTick,
                    getPlayer() != null ? getPlayer().level().getGameTime() : -1L,
                    summarizeItem(blankPatternSlot != null ? blankPatternSlot.getItem() : ItemStack.EMPTY),
                    summarizeItem(encodedPatternSlot != null ? encodedPatternSlot.getItem() : ItemStack.EMPTY));
        }
        lastInventorySyncTick = Long.MIN_VALUE;
    }

    private void logBlankPatternSync(String stage, String message, Object... args) {
        if (!DEBUG_BLANK_PATTERN_SYNC || !isServerSide()) {
            return;
        }
        Object[] finalArgs = new Object[args.length + 2];
        finalArgs[0] = getPlayer() != null ? getPlayer().getScoreboardName() : "<unknown>";
        finalArgs[1] = stage;
        System.arraycopy(args, 0, finalArgs, 2, args.length);
        WcwtMod.LOGGER.info("WCWT blank sync: player={}, stage={}, " + message, finalArgs);
    }

    private static String summarizeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "<empty>";
        }
        return stack.getHoverName().getString() + " x" + stack.getCount();
    }

    public void handleTopAction(TopActionPacket.Action action) {
        if (isClientSide()) {
            sendClientAction(TOP_ACTION, action);
        }
        if (menuHost == null) {
            return;
        }
        switch (action) {
            case TOGGLE_PICKUP_MODE -> menuHost.toggleMagnetPickupMode();
            case TOGGLE_INSERT_MODE -> menuHost.toggleMagnetInsertMode();
            case COPY_UP -> menuHost.copyMagnetInsertToPickup();
            case COPY_DOWN -> menuHost.copyMagnetPickupToInsert();
            case SWITCH_FILTERS -> menuHost.switchMagnetFilters();
            case OPEN_MAGNET_MENU -> openWcwtSubMenu(ModMenus.WCWT_MAGNET_MENU.get());
            case OPEN_TRASH_MENU -> openWcwtSubMenu(ModMenus.WCWT_TRASH_MENU.get());
            case CLEAR_MANUAL_WORKSPACE -> clearManualWorkspaceToNetwork();
            default -> {
            }
        }
    }

    @Override
    public void clearCraftingGrid() {
        if (getManualWorkspaceMode() == ManualWorkspaceMode.CRAFTING) {
            super.clearCraftingGrid();
            return;
        }
        if (isClientSide()) {
            PacketDistributor.sendToServer(new TopActionPacket(containerId, TopActionPacket.Action.CLEAR_MANUAL_WORKSPACE));
            return;
        }
        clearManualWorkspaceToNetwork();
    }

    @Override
    public void clearToPlayerInventory() {
        if (getManualWorkspaceMode() == ManualWorkspaceMode.CRAFTING) {
            super.clearToPlayerInventory();
            return;
        }
        if (isClientSide()) {
            sendClientAction(ACTION_CLEAR_MANUAL_TO_PLAYER);
            return;
        }
        clearManualWorkspaceToPlayerInventory();
    }

    private void clearManualWorkspaceToNetwork() {
        moveManualWorkspaceToNetwork(getManualWorkspaceMode());
    }

    private void clearManualWorkspaceToPlayerInventory() {
        if (menuHost == null) {
            return;
        }
        var target = getCurrentManualWorkspaceInputInventory();
        if (target == null) {
            return;
        }
        var playerInv = new PlayerInternalInventory(getPlayerInventory());
        for (int i = 0; i < target.size(); ++i) {
            for (int emptyLoop = 0; emptyLoop < 2; ++emptyLoop) {
                boolean allowEmpty = emptyLoop == 1;
                final int hotbarSize = 9;
                for (int j = hotbarSize; j-- > 0;) {
                    if (playerInv.getStackInSlot(j).isEmpty() == allowEmpty) {
                        target.setItemDirect(i, playerInv.getSlotInv(j).addItems(target.getStackInSlot(i)));
                    }
                }
                for (int j = hotbarSize; j < Inventory.INVENTORY_SIZE; ++j) {
                    if (playerInv.getStackInSlot(j).isEmpty() == allowEmpty) {
                        target.setItemDirect(i, playerInv.getSlotInv(j).addItems(target.getStackInSlot(i)));
                    }
                }
            }
        }
        updateManualWorkspaceResults();
        broadcastChanges();
    }

    /**
     * Puts back something this menu already took out of the network. A powered insert can fall short when
     * energy runs out, so the rest goes in unpowered (the energy was paid on extraction), and whatever the
     * network still refuses goes to the player rather than vanishing.
     */
    private void returnExtracted(appeng.api.networking.energy.IEnergySource energy,
                                 appeng.api.storage.MEStorage storage, AEKey key, long amount) {
        if (amount <= 0) {
            return;
        }
        long remaining = amount - StorageHelper.poweredInsert(energy, storage, key, amount, getActionSource());
        if (remaining > 0) {
            remaining -= storage.insert(key, remaining, Actionable.MODULATE, getActionSource());
        }
        if (remaining <= 0) {
            return;
        }
        if (key instanceof AEItemKey itemKey) {
            while (remaining > 0) {
                int count = (int) Math.min(remaining, itemKey.getMaxStackSize());
                ItemStack stack = itemKey.toStack(count);
                if (!getPlayer().getInventory().add(stack)) {
                    getPlayer().drop(stack, false);
                }
                remaining -= count;
            }
        } else {
            WcwtMod.LOGGER.warn("WCWT could not return {} x {} to the network", remaining, key);
        }
    }

    private void restockManualWorkspaceInputsAeStyle(InternalInventory inventory, ItemStack[] before) {
        if (isClientSide() || menuHost == null || before == null) {
            return;
        }
        var filter = ViewCellItem.createItemFilter(getViewCells());
        for (int slot = 0; slot < Math.min(inventory.size(), before.length); slot++) {
            ItemStack previous = before[slot];
            if (previous == null || previous.isEmpty()) {
                continue;
            }
            ItemStack current = inventory.getStackInSlot(slot);
            // 对齐 AE 工作台结果槽逻辑：
            // 只有当本次操作把该输入槽真正耗空时，才从网络补回 1 个相同材料；
            // 不维持输入槽原有堆叠数量。
            if (!current.isEmpty()) {
                continue;
            }
            AEItemKey key = AEItemKey.of(previous);
            if (key == null || filter != null && !filter.isListed(key)) {
                continue;
            }
            long extracted = StorageHelper.poweredExtraction(energySource, storage, key, 1, getActionSource());
            if (extracted <= 0) {
                continue;
            }
            ItemStack remainder = inventory.insertItem(slot, key.toStack(1), false);
            if (!remainder.isEmpty()) {
                returnExtracted(energySource, storage, key, remainder.getCount());
            }
        }
    }

    @Nullable
    private InternalInventory getCurrentManualWorkspaceInputInventory() {
        return getManualWorkspaceInputInventory(getManualWorkspaceMode());
    }

    @Nullable
    private InternalInventory getManualWorkspaceInputInventory(ManualWorkspaceMode mode) {
        if (menuHost == null) {
            return null;
        }
        return switch (mode) {
            case CRAFTING -> getCraftingMatrix();
            case SMITHING -> menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_SMITHING);
            case ANVIL -> menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_ANVIL);
            case STONECUTTER -> menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        };
    }

    public boolean moveManualWorkspaceToNetwork(ManualWorkspaceMode mode) {
        if (menuHost == null || mode == null) {
            return false;
        }
        var target = getManualWorkspaceInputInventory(mode);
        if (target == null) {
            return false;
        }
        boolean changed = false;
        var storage = menuHost.getInventory();
        var energy = getEnergySource();
        var source = getActionSource();
        for (int i = 0; i < target.size(); i++) {
            ItemStack stack = target.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            var key = AEItemKey.of(stack);
            if (key == null) {
                continue;
            }
            long inserted = StorageHelper.poweredInsert(energy, storage, key, stack.getCount(), source);
            if (inserted <= 0) {
                continue;
            }
            ItemStack remaining = stack.copy();
            remaining.shrink((int) Math.min(inserted, Integer.MAX_VALUE));
            target.setItemDirect(i, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            changed = true;
        }
        if (changed) {
            updateManualWorkspaceResults();
            broadcastChanges();
        }
        return changed;
    }

    private void openWcwtSubMenu(MenuType<?> menuType) {
        if (isClientSide()) {
            return;
        }
        if (getLocator() != null && !MenuOpener.open(menuType, getPlayer(), getLocator())) {
            getPlayer().displayClientMessage(Component.translatable("gui.wcwt.top_action.unavailable"), true);
        }
    }

    public void openWcwtMagnetMenu() {
        if (isClientSide()) {
            PacketDistributor.sendToServer(new TopActionPacket(containerId, TopActionPacket.Action.OPEN_MAGNET_MENU));
            return;
        }
        openWcwtSubMenu(ModMenus.WCWT_MAGNET_MENU.get());
    }

    public void openWcwtTrashMenu() {
        if (isClientSide()) {
            PacketDistributor.sendToServer(new TopActionPacket(containerId, TopActionPacket.Action.OPEN_TRASH_MENU));
            return;
        }
        openWcwtSubMenu(ModMenus.WCWT_TRASH_MENU.get());
    }

    public void updatePatternPreview(EncodingMode mode) {
        if (patternPreviewSlot == null || patternEncodingLogic == null) {
            return;
        }
        lastPatternPreviewMode = mode;
        lastPatternPreviewInputs = snapshotPatternPreviewInputs();
        lastPatternPreviewStonecuttingRecipe = patternEncodingLogic.getStonecuttingRecipeId();

        ItemStack preview = switch (mode) {
            case CRAFTING -> getCraftingPatternPreview();
            case SMITHING_TABLE -> getSmithingPatternPreview();
            case STONECUTTING -> getStonecuttingPatternPreview();
            case PROCESSING -> ItemStack.EMPTY;
        };
        patternPreviewSlot.setResultItem(preview);
        patternPreviewSlot.setActive(mode != EncodingMode.PROCESSING);
    }

    /**
     * Client: the screen asks for the preview every frame, but it only changes with the mode, the encoding
     * inputs or the selected stonecutting recipe. Recomputing it each frame meant a full crafting recipe
     * lookup per frame while the grid held no matching recipe. Server-side callers use
     * {@link #updatePatternPreview} directly so recipe selection changes always recompute.
     */
    public void updatePatternPreviewIfInputsChanged(EncodingMode mode) {
        if (patternPreviewSlot == null || patternEncodingLogic == null) {
            return;
        }
        if (mode == lastPatternPreviewMode
                && Objects.equals(patternEncodingLogic.getStonecuttingRecipeId(), lastPatternPreviewStonecuttingRecipe)
                && snapshotPatternPreviewInputs().equals(lastPatternPreviewInputs)) {
            return;
        }
        updatePatternPreview(mode);
    }

    private List<GenericStack> snapshotPatternPreviewInputs() {
        var inv = patternEncodingLogic.getEncodedInputInv();
        List<GenericStack> inputs = new ArrayList<>(inv.size());
        for (int i = 0; i < inv.size(); i++) {
            inputs.add(inv.getStack(i));
        }
        return inputs;
    }

    private ItemStack getCraftingPatternPreview() {
        var ingredients = new ItemStack[9];
        boolean invalidIngredients = false;
        boolean valid = false;
        for (int slot = 0; slot < ingredients.length; slot++) {
            ItemStack stack = getEncodedCraftingIngredient(slot);
            if (stack == null) {
                invalidIngredients = true;
                ingredients[slot] = ItemStack.EMPTY;
            } else {
                ingredients[slot] = stack;
                if (!stack.isEmpty()) {
                    valid = true;
                }
            }
        }
        if (!valid || invalidIngredients) {
            currentPatternCraftingRecipe = null;
            return ItemStack.EMPTY;
        }

        var input = CraftingInput.of(3, 3, java.util.Arrays.asList(ingredients));
        var level = getPlayer().level();
        if (currentPatternCraftingRecipe == null || !currentPatternCraftingRecipe.value().matches(input, level)) {
            currentPatternCraftingRecipe = WcwtPolymorphCompat.getCraftingRecipe(this, input, level, getPlayer())
                    .orElse(null);
        }
        return currentPatternCraftingRecipe == null
                ? ItemStack.EMPTY
                : currentPatternCraftingRecipe.value().assemble(input, level.registryAccess());
    }

    private ItemStack getSmithingPatternPreview() {
        if (!(patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey template)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(1) instanceof AEItemKey base)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(2) instanceof AEItemKey addition)) {
            return ItemStack.EMPTY;
        }

        var input = new SmithingRecipeInput(template.toStack(), base.toStack(), addition.toStack());
        var level = getPlayer().level();
        var recipe = WcwtPolymorphCompat.getSmithingRecipe(this, input, level, getPlayer()).orElse(null);
        return recipe == null ? ItemStack.EMPTY : recipe.value().assemble(input, level.registryAccess());
    }

    private ItemStack getStonecuttingPatternPreview() {
        if (!(patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey inputKey)) {
            return ItemStack.EMPTY;
        }

        updateStonecuttingRecipes();
        var selectedRecipeId = patternEncodingLogic.getStonecuttingRecipeId();
        if (selectedRecipeId == null) {
            return ItemStack.EMPTY;
        }

        var input = new SingleRecipeInput(inputKey.toStack());
        var level = getPlayer().level();
        var recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.STONECUTTING, input, level, selectedRecipeId)
                .orElse(null);
        return recipe == null ? ItemStack.EMPTY : recipe.value().getResultItem(level.registryAccess()).copy();
    }

    @Nullable
    private ItemStack encodeCraftingPattern() {
        var ingredients = new ItemStack[9];
        boolean valid = false;
        for (int slot = 0; slot < ingredients.length; slot++) {
            ingredients[slot] = getEncodedCraftingIngredient(slot);
            if (ingredients[slot] == null) {
                logEncode("crafting slot {} is not an item key", slot);
                return null;
            }
            if (!ingredients[slot].isEmpty()) {
                valid = true;
            }
        }
        if (!valid) {
            logEncode("crafting has no valid inputs");
            return null;
        }

        ItemStack result = getCraftingPatternPreview();
        if (result.isEmpty() || currentPatternCraftingRecipe == null) {
            logEncode("crafting recipe not found, ingredients={}", java.util.Arrays.toString(ingredients));
            return null;
        }
        logEncode("crafting recipe found id={}, result={}", currentPatternCraftingRecipe.id(), result);
        return PatternDetailsHelper.encodeCraftingPattern(currentPatternCraftingRecipe, ingredients, result,
                patternEncodingLogic.isSubstitution(), patternEncodingLogic.isFluidSubstitution());
    }

    @Nullable
    private ItemStack encodeSmithingTablePattern() {
        if (!(patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey template)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(1) instanceof AEItemKey base)
                || !(patternEncodingLogic.getEncodedInputInv().getKey(2) instanceof AEItemKey addition)) {
            logEncode("smithing missing item inputs, inputs={}",
                    summarizeConfig(patternEncodingLogic.getEncodedInputInv()));
            return null;
        }

        var input = new SmithingRecipeInput(template.toStack(), base.toStack(), addition.toStack());
        var level = getPlayer().level();
        var recipe = WcwtPolymorphCompat.getSmithingRecipe(this, input, level, getPlayer()).orElse(null);
        if (recipe == null) {
            logEncode("smithing recipe not found, template={}, base={}, addition={}",
                    template, base, addition);
            return null;
        }
        var output = AEItemKey.of(recipe.value().assemble(input, level.registryAccess()));
        logEncode("smithing recipe found id={}, output={}", recipe.id(), output);
        return PatternDetailsHelper.encodeSmithingTablePattern(recipe, template, base, addition, output,
                patternEncodingLogic.isSubstitution());
    }

    @Nullable
    private ItemStack encodeStonecuttingPattern() {
        if (patternEncodingLogic.getStonecuttingRecipeId() == null) {
            logEncode("stonecutting recipe id is missing");
            return null;
        }
        if (!(patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey inputKey)) {
            logEncode("stonecutting missing item input, inputs={}",
                    summarizeConfig(patternEncodingLogic.getEncodedInputInv()));
            return null;
        }

        var input = new SingleRecipeInput(inputKey.toStack());
        var level = getPlayer().level();
        var recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.STONECUTTING, input, level, patternEncodingLogic.getStonecuttingRecipeId())
                .orElse(null);
        if (recipe == null) {
            logEncode("stonecutting recipe not found, input={}", inputKey);
            return null;
        }
        var output = AEItemKey.of(recipe.value().getResultItem(level.registryAccess()));
        logEncode("stonecutting recipe found id={}, output={}", recipe.id(), output);
        return PatternDetailsHelper.encodeStonecuttingPattern(recipe, inputKey, output,
                patternEncodingLogic.isSubstitution());
    }

    @Nullable
    private ItemStack encodeProcessingPattern() {
        if (patternEncodingLogic == null) {
            logEncode("processing missing patternEncodingLogic");
            return null;
        }

        var inputs = new GenericStack[patternEncodingLogic.getEncodedInputInv().size()];
        boolean valid = false;
        for (int slot = 0; slot < inputs.length; slot++) {
            inputs[slot] = patternEncodingLogic.getEncodedInputInv().getStack(slot);
            if (inputs[slot] != null) {
                valid = true;
            }
        }
        if (!valid) {
            logEncode("processing has no inputs");
            return null;
        }

        var outputs = new GenericStack[patternEncodingLogic.getEncodedOutputInv().size()];
        for (int slot = 0; slot < outputs.length; slot++) {
            outputs[slot] = patternEncodingLogic.getEncodedOutputInv().getStack(slot);
        }
        if (outputs[0] == null) {
            logEncode("processing primary output is empty, outputs={}",
                    summarizeConfig(patternEncodingLogic.getEncodedOutputInv()));
            return null;
        }

        logEncode("processing encode inputs={}, outputs={}",
                java.util.Arrays.toString(inputs), java.util.Arrays.toString(outputs));
        var inputList = java.util.Arrays.asList(inputs);
        var outputList = java.util.Arrays.asList(outputs);
        ItemStack encodedSlotPattern = encodedPatternSlot == null ? ItemStack.EMPTY : encodedPatternSlot.getItem();
        if (pendingOmniversalRecipe != null) {
            return PatternDetailsHelper.encodeProcessingPattern(inputList, outputList);
        }
        ItemStack advPattern = AdvancedAePatternCompat.encodeProcessingPattern(
                encodedSlotPattern, inputList, outputList, getPlayer().level());
        if (advPattern != null && !advPattern.isEmpty()) {
            return advPattern;
        }
        return PatternDetailsHelper.encodeProcessingPattern(inputList, outputList);
    }

    @Nullable
    private ItemStack getEncodedCraftingIngredient(int slot) {
        AEKey what = patternEncodingLogic.getEncodedInputInv().getKey(slot);
        if (what == null) {
            return ItemStack.EMPTY;
        }
        if (what instanceof AEItemKey itemKey) {
            return itemKey.toStack(1);
        }
        return null;
    }

    private static String summarizeConfig(appeng.util.ConfigInventory inventory) {
        StringBuilder result = new StringBuilder("[");
        boolean first = true;
        for (int i = 0; i < inventory.size(); i++) {
            var stack = inventory.getStack(i);
            if (stack == null) {
                continue;
            }
            if (!first) {
                result.append(", ");
            }
            first = false;
            result.append(i).append('=').append(stack);
        }
        return result.append(']').toString();
    }

    private static void logEncode(String message, Object... args) {
        if (DEBUG_ENCODE) {
            com.lhy.wcwt.WcwtMod.LOGGER.info("WCWT encode debug: " + message, args);
        }
    }

    private static void logPatternUploadDebug(String message, Object... args) {
        if (DEBUG_PATTERN_UPLOAD) {
            com.lhy.wcwt.WcwtMod.LOGGER.info("WCWT pattern upload debug: " + message, args);
        }
    }

    private static void logAdvanced(String message, Object... args) {
        if (DEBUG_ADVANCED) {
            com.lhy.wcwt.WcwtMod.LOGGER.info("WCWT advanced debug: " + message, args);
        }
    }

    private static void logQuickMoveUpgrade(String message, Object... args) {
        if (DEBUG_QUICKMOVE_UPGRADE) {
            com.lhy.wcwt.WcwtMod.LOGGER.info("WCWT quickMove upgrade debug: " + message, args);
        }
    }

    private boolean isUpgradeLikeSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
        return semantic == SlotSemantics.UPGRADE
                || semantic == SlotSemantics.VIEW_CELL
                || semantic == AE2wtlibSlotSemantics.SINGULARITY
                || semantic == WcwtSlotSemantics.WCWT_CELL_UPGRADE;
    }

    private String describeSlot(@Nullable Slot slot) {
        if (slot == null) {
            return "<null>";
        }
        int menuPos = this.slots.indexOf(slot);
        var semantic = getSlotSemantic(slot);
        String semanticName = semantic == null ? "<null>" : semantic.toString();
        return "menuPos=" + menuPos + ",slotIdx=" + slot.index + ",semantic=" + semanticName
                + ",stack=" + describeStack(slot.getItem());
    }

    private static String describeStack(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "<empty>";
        }
        var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.getCount() + "x" + (key == null ? stack.getItem().toString() : key.toString());
    }

    private void updateStonecuttingRecipes() {
        AEItemKey inputKey = patternEncodingLogic != null
                && patternEncodingLogic.getEncodedInputInv().getKey(0) instanceof AEItemKey key ? key : null;
        RecipeManager recipeManager = inputKey == null ? null : getPlayer().level().getRecipeManager();
        // The list only changes with the input or a recipe reload; the client asks for it every frame.
        if (Objects.equals(inputKey, stonecuttingRecipesInputKey) && recipeManager == stonecuttingRecipesManager) {
            validateStonecuttingSelection();
            return;
        }
        stonecuttingRecipesInputKey = inputKey;
        stonecuttingRecipesManager = recipeManager;
        stonecuttingRecipes.clear();
        if (inputKey == null) {
            return;
        }

        var level = getPlayer().level();
        var recipeInput = new SingleRecipeInput(inputKey.toStack());
        stonecuttingRecipes.addAll(level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, recipeInput, level));
        validateStonecuttingSelection();
    }

    private void validateStonecuttingSelection() {
        if (patternEncodingLogic == null) {
            return;
        }
        var selected = patternEncodingLogic.getStonecuttingRecipeId();
        if (selected != null && stonecuttingRecipes.stream().noneMatch(recipe -> recipe.id().equals(selected))) {
            patternEncodingLogic.setStonecuttingRecipeId(null);
        }
    }

    private boolean mergeProcessingPatternInputs() {
        if (patternEncodingLogic == null) {
            return false;
        }
        ConfigInventory inputInv = patternEncodingLogic.getEncodedInputInv();
        List<GenericStack> inputs = snapshotPatternPreviewInputs();
        if (inputs.equals(lastMergedProcessingInputs)) {
            return false;
        }
        List<GenericStack> merged = mergeDenseProcessingInputsFromInventory(inputInv);
        if (slotsMatchMergedProcessingInputs(inputInv, merged)) {
            lastMergedProcessingInputs = inputs;
            return false;
        }
        inputInv.beginBatch();
        try {
            for (int i = 0; i < inputInv.size(); i++) {
                inputInv.setStack(i, i < merged.size() ? merged.get(i) : null);
            }
        } finally {
            inputInv.endBatch();
        }
        lastMergedProcessingInputs = snapshotPatternPreviewInputs();
        return true;
    }

    private static boolean slotsMatchMergedProcessingInputs(ConfigInventory inputInv, List<GenericStack> merged) {
        for (int i = 0; i < inputInv.size(); i++) {
            GenericStack expected = i < merged.size() ? merged.get(i) : null;
            if (!Objects.equals(inputInv.getStack(i), expected)) {
                return false;
            }
        }
        return true;
    }

    private static List<GenericStack> mergeDenseProcessingInputsFromInventory(ConfigInventory inputInv) {
        List<GenericStack> merged = new ArrayList<>();
        for (int i = 0; i < inputInv.size(); i++) {
            GenericStack s = inputInv.getStack(i);
            if (s != null) {
                addOrMergeProcessingStacks(merged, s);
            }
        }
        return merged;
    }

    private static List<GenericStack> mergeDenseProcessingInputsFromSparseList(List<@Nullable GenericStack> sparse) {
        List<GenericStack> merged = new ArrayList<>();
        for (GenericStack s : sparse) {
            if (s != null) {
                addOrMergeProcessingStacks(merged, s);
            }
        }
        return merged;
    }

    /** 与 AE2 {@code EncodingHelper#addOrMerge} 相同逻辑。 */
    private static void addOrMergeProcessingStacks(List<GenericStack> stacks, GenericStack newStack) {
        for (int i = 0; i < stacks.size(); i++) {
            var existingStack = stacks.get(i);
            if (Objects.equals(existingStack.what(), newStack.what())) {
                long newAmount = LongMath.saturatedAdd(existingStack.amount(), newStack.amount());
                stacks.set(i, new GenericStack(newStack.what(), newAmount));
                long overflow = newStack.amount() - (newAmount - existingStack.amount());
                if (overflow > 0) {
                    stacks.add(new GenericStack(newStack.what(), overflow));
                }
                return;
            }
        }
        stacks.add(newStack);
    }

    public void transferJeiRecipe(List<@Nullable GenericStack> inputs, List<@Nullable GenericStack> outputs,
                                  boolean toCraftingGrid, EncodingMode mode) {
        if (!toCraftingGrid) pendingOmniversalRecipe = null;
        if (inputs.stream().allMatch(java.util.Objects::isNull)
                && outputs.stream().allMatch(java.util.Objects::isNull)) {
            return;
        }
        if (toCraftingGrid) {
            if (mode != EncodingMode.CRAFTING) {
                return;
            }
            if (getPlayer() instanceof ServerPlayer sp) {
                var templates = NonNullList.<ItemStack>withSize(9, ItemStack.EMPTY);
                for (int i = 0; i < Math.min(9, inputs.size()); i++) {
                    templates.set(i, toItemStack(inputs.get(i)));
                }
                new FillCraftingGridFromRecipePacket(null, templates, false).handleOnServer(sp);
            }
            return;
        }

        if (patternEncodingLogic == null) {
            return;
        }
        patternEncodingLogic.setMode(mode);
        var inputInv = patternEncodingLogic.getEncodedInputInv();
        List<GenericStack> mergedInputs = null;
        if (mode == EncodingMode.PROCESSING && processingMaterialsMerge) {
            mergedInputs = mergeDenseProcessingInputsFromSparseList(inputs);
        }
        for (int i = 0; i < inputInv.size(); i++) {
            GenericStack stack = mergedInputs != null
                    ? (i < mergedInputs.size() ? mergedInputs.get(i) : null)
                    : (i < inputs.size() ? inputs.get(i) : null);
            inputInv.setStack(i, stack);
        }
        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        for (int i = 0; i < outputInv.size(); i++) {
            outputInv.setStack(i, i < outputs.size() ? outputs.get(i) : null);
        }
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            com.lhy.wcwt.practice.WcwtPractice.onRecipeTransfer(serverPlayer, inputs, outputs, toCraftingGrid, mode);
        }
        broadcastChanges();
    }

    public void transferOmniversalRecipe(List<@Nullable GenericStack> inputs, List<@Nullable GenericStack> outputs,
                                        com.lhy.wcwt.compat.UselessModCompat.Selection selection) {
        if (patternEncodingLogic == null || inputs.isEmpty() || outputs.isEmpty()
                || inputs.size() > patternEncodingLogic.getEncodedInputInv().size()
                || outputs.size() > patternEncodingLogic.getEncodedOutputInv().size()) return;
        transferJeiRecipe(inputs, outputs, false, EncodingMode.PROCESSING);
        pendingOmniversalRecipe = selection;
    }

    private static ItemStack toItemStack(@Nullable GenericStack stack) {
        if (stack != null && stack.what() instanceof AEItemKey itemKey) {
            return itemKey.toStack((int) Math.min(Math.max(1, stack.amount()), itemKey.getMaxStackSize()));
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    private Slot findEmptyPatternCacheSlot() {
        for (Slot slot : getPatternCacheSlots()) {
            if (slot.getItem().isEmpty()) {
                return slot;
            }
        }
        return null;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        long startNs = DEBUG_PERF && isServerSide() ? System.nanoTime() : 0L;
        ItemStack result = wcwtQuickMoveStackUnchecked(player, slotIndex);
        if (DEBUG_PERF && isServerSide()) {
            long totalNs = System.nanoTime() - startNs;
            if (totalNs >= PERF_LOG_THRESHOLD_NS) {
                Slot sourceSlot = slotIndex >= 0 && slotIndex < slots.size() ? slots.get(slotIndex) : null;
                ItemStack sourceStack = sourceSlot != null ? sourceSlot.getItem() : ItemStack.EMPTY;
                WcwtMod.LOGGER.info(
                        "WCWT perf: quickMoveStack player={}, slotIndex={}, sourceEmpty={}, sourceItem={}, resultEmpty={}, totalMs={}",
                        player.getScoreboardName(),
                        slotIndex,
                        sourceStack.isEmpty(),
                        sourceStack.isEmpty() ? "<empty>" : sourceStack.getItem().toString(),
                        result.isEmpty(),
                        formatPerfMs(totalNs));
            }
        }
        return result;
    }

    private ItemStack wcwtQuickMoveStackUnchecked(Player player, int slotIndex) {
        if (slotIndex >= 0 && slotIndex < slots.size()) {
            Slot sourceSlot = slots.get(slotIndex);
            if (DEBUG_QUICKMOVE_UPGRADE && sourceSlot.hasItem()) {
                logQuickMoveUpgrade("start player={}, slotIndex={}, source={}",
                        player.getScoreboardName(), slotIndex, describeSlot(sourceSlot));
            }
            // 禁止从升级类/显示元件类槽位 shift 快速移出物品。原版客户端 shift 点击只发包，
            // 而像 Inventory Essentials 这类整理/批量转移模组会程序化地遍历槽位直接调用
            // quickMoveStack，从而把升级卡或显示元件误当成可批量转移的物品掏出来。在服务端源头拦截，
            // 不影响往这些槽内 shift 放入物品（那走的是 canMoveTo 目标判定）。
            if (isUpgradeLikeSemantic(getSlotSemantic(sourceSlot))
                    || isManualOnlyEquipmentSlot(sourceSlot)) {
                return ItemStack.EMPTY;
            }
            if (isPlayerArmorSlot(sourceSlot)) {
                return quickMovePlayerEquipmentToInventory(player, sourceSlot);
            }
            if (sourceSlot == manualAnvilResultSlot) {
                ItemStack result = quickMoveManualAnvilResult(player);
                updateManualAnvilResult();
                return result;
            }
            if (sourceSlot == manualSmithingResultSlot) {
                ItemStack result = quickMoveManualSmithingResult(player);
                updateManualSmithingResult();
                return result;
            }
            if (sourceSlot == manualStonecutterResultSlot) {
                ItemStack result = quickMoveManualStonecutterResult(player);
                updateManualStonecutterResult();
                return result;
            }
            if (sourceSlot instanceof PatternProviderSlot patternProviderSlot) {
                return quickMovePatternProviderSlot(player, patternProviderSlot);
            }
            if (sourceSlot.hasItem() && !isPlayerArmorSlot(sourceSlot)) {
                ItemStack sourceStack = sourceSlot.getItem();
                boolean fromPlayerInventory = isPlayerHotbarOrStorageSemanticSlot(sourceSlot);
                ItemStack movedCurioToPlayer = tryMoveCurioToPlayerInventoryFirst(player, sourceSlot, sourceStack);
                if (!movedCurioToPlayer.isEmpty()) {
                    return movedCurioToPlayer;
                }

                if (!fromPlayerInventory) {
                    EquipmentSlot equipmentSlot = player.getEquipmentSlotForItem(sourceStack);
                    if (equipmentSlot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                        Slot targetSlot = getPlayerArmorSlot(equipmentSlot);
                        if (targetSlot != null && !isManualOnlyEquipmentSlot(targetSlot)
                                && !targetSlot.hasItem() && targetSlot.mayPlace(sourceStack)) {
                            ItemStack original = sourceStack.copy();
                            if (moveItemStackTo(sourceStack, targetSlot.index, targetSlot.index + 1, false)) {
                                finishPriorityQuickMove(player, sourceSlot, sourceStack);
                                return original;
                            }
                        }
                    }
                }

                if (fromPlayerInventory && menuHost != null
                        && menuHost.getCurrentExtendedUI() == IExtendedUIHost.ExtendedUIType.DRIVE) {
                    ItemStack original = sourceStack.copy();
                    if (driveSession.tryQuickInsertCell(getMenuGrid(), sourceStack)) {
                        finishPriorityQuickMove(player, sourceSlot, sourceStack);
                        forceInventorySyncOnNextBroadcast();
                        broadcastChanges();
                        return original;
                    }
                }

                ItemStack movedToCurio = tryMoveStackToCurioSlot(player, sourceSlot, sourceStack);
                if (!movedToCurio.isEmpty()) {
                    return movedToCurio;
                }

                ItemStack toolkitMove = tryToolkitQuickMoveShortcuts(player, sourceSlot, sourceStack);
                if (!toolkitMove.isEmpty()) {
                    return toolkitMove;
                }
            }
        }
        return super.quickMoveStack(player, slotIndex);
    }

    private ItemStack quickMovePatternProviderSlot(Player player, PatternProviderSlot sourceSlot) {
        if (!sourceSlot.isActive() || !sourceSlot.hasItem() || !sourceSlot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack original = sourceSlot.getItem().copy();
        int playerInventoryStart = getPlayerInventoryStartMenuIndex();
        if (playerInventoryStart < 0) {
            return ItemStack.EMPTY;
        }
        // Take from the provider first and hand out only what it actually released: a third-party pattern
        // container may refuse or shorten the extraction.
        ItemStack removed = sourceSlot.remove(original.getCount());
        if (removed.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack toInsert = removed.copy();
        moveItemStackTo(toInsert, playerInventoryStart, slots.size(), true);
        boolean movedAny = toInsert.getCount() < removed.getCount();
        if (!toInsert.isEmpty()) {
            ItemStack rest = sourceSlot.safeInsert(toInsert);
            if (!rest.isEmpty() && !getPlayer().getInventory().add(rest)) {
                getPlayer().drop(rest, false);
            }
        }
        sourceSlot.setChanged();
        return movedAny ? original : ItemStack.EMPTY;
    }

    private ItemStack quickMovePlayerEquipmentToInventory(Player player, Slot sourceSlot) {
        if (!sourceSlot.hasItem() || !sourceSlot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        int playerInventoryStart = getPlayerInventoryStartMenuIndex();
        if (playerInventoryStart < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack original = sourceStack.copy();
        if (!moveItemStackTo(sourceStack, playerInventoryStart, slots.size(), false)) {
            return ItemStack.EMPTY;
        }
        finishPriorityQuickMove(player, sourceSlot, sourceStack);
        return original;
    }

    private ItemStack quickMoveManualSmithingResult(Player player) {
        if (!canCraftManualWorkspaceResult(player, manualSmithingResultSlot)) {
            return ItemStack.EMPTY;
        }

        ItemStack resultStack = manualSmithingResultSlot.getItem().copy();
        if (!moveWholeStackToPlayerInventory(resultStack)) {
            return ItemStack.EMPTY;
        }

        manualSmithingBridge.takeResult(player, resultStack.copy());
        return resultStack;
    }

    private ItemStack quickMoveManualAnvilResult(Player player) {
        if (!canCraftManualWorkspaceResult(player, manualAnvilResultSlot)) {
            return ItemStack.EMPTY;
        }

        ItemStack resultStack = manualAnvilResultSlot.getItem().copy();
        if (!moveWholeStackToPlayerInventory(resultStack)) {
            return ItemStack.EMPTY;
        }

        manualAnvilBridge.takeResult(player, resultStack.copy());
        return resultStack;
    }

    private ItemStack quickMoveManualStonecutterResult(Player player) {
        if (!canCraftManualWorkspaceResult(player, manualStonecutterResultSlot)
                || menuHost == null) {
            return ItemStack.EMPTY;
        }
        var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        if (inv == null) {
            return ItemStack.EMPTY;
        }
        ItemStack input = inv.getStackInSlot(0);
        if (input.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack unitResult = manualStonecutterResultSlot.getItem().copy();
        int perCraft = Math.max(1, unitResult.getCount());
        int maxStackSize = Math.max(1, unitResult.getMaxStackSize());
        int roomInPlayer = countInventoryCapacityFor(player, unitResult);
        int maxCraftsByRoom = roomInPlayer / perCraft;
        if (maxCraftsByRoom <= 0) {
            return ItemStack.EMPTY;
        }

        // Batch up to one full output stack (at least 1 craft) per quickMoveStack call so shift-clicking
        // a full inventory avoids thousands of per-item inventory snapshots and AE extractions.
        int targetCrafts = Math.min(maxCraftsByRoom, Math.max(1, maxStackSize / perCraft));
        int fromSlot = Math.min(input.getCount(), targetCrafts);
        int fromNetwork = 0;
        AEItemKey inputKey = AEItemKey.of(input);
        if (fromSlot < targetCrafts && !isClientSide() && inputKey != null) {
            var filter = ViewCellItem.createItemFilter(getViewCells());
            if (filter == null || filter.isListed(inputKey)) {
                long extracted = StorageHelper.poweredExtraction(energySource, storage, inputKey,
                        targetCrafts - fromSlot, getActionSource());
                fromNetwork = (int) Math.min(extracted, targetCrafts - fromSlot);
            }
        }

        int totalCrafts = fromSlot + fromNetwork;
        if (totalCrafts <= 0) {
            return ItemStack.EMPTY;
        }

        int totalOutputs = totalCrafts * perCraft;
        var playerTarget = new PlayerInternalInventory(player.getInventory());
        int remainingOutputs = totalOutputs;
        while (remainingOutputs > 0) {
            int chunk = Math.min(maxStackSize, remainingOutputs);
            ItemStack chunkStack = unitResult.copyWithCount(chunk);
            chunkStack.onCraftedBy(player.level(), player, chunk);
            ItemStack leftover = playerTarget.addItems(chunkStack);
            remainingOutputs -= (chunk - leftover.getCount());
            if (!leftover.isEmpty()) {
                // Unexpectedly ran out of room; return any excess we couldn't insert.
                int uncraftedOutputs = remainingOutputs + leftover.getCount();
                int refundCrafts = uncraftedOutputs / perCraft;
                if (refundCrafts > 0 && inputKey != null && !isClientSide()) {
                    returnExtracted(energySource, storage, inputKey, refundCrafts);
                }
                totalCrafts -= refundCrafts;
                break;
            }
        }
        if (totalCrafts <= 0) {
            return ItemStack.EMPTY;
        }

        int consumeFromSlot = Math.min(fromSlot, totalCrafts);
        ItemStack[] before = new ItemStack[] { input.copy() };
        manualStonecutterResultContainer.awardUsedRecipes(player, List.of(input.copy()));
        ItemStack remainingInput = input.copy();
        remainingInput.shrink(consumeFromSlot);
        inv.setItemDirect(0, remainingInput.isEmpty() ? ItemStack.EMPTY : remainingInput);
        playManualStonecutterSound(player);
        if (remainingInput.isEmpty()) {
            restockManualWorkspaceInputsAeStyle(inv, before);
        }
        return unitResult;
    }

    private int countInventoryCapacityFor(Player player, ItemStack template) {
        if (player == null || template.isEmpty()) {
            return 0;
        }
        var items = player.getInventory().items;
        int maxStack = Math.max(1, template.getMaxStackSize());
        int capacity = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack existing = items.get(i);
            if (existing.isEmpty()) {
                capacity += maxStack;
            } else if (ItemStack.isSameItemSameComponents(existing, template) && existing.getCount() < maxStack) {
                capacity += maxStack - existing.getCount();
            }
        }
        return capacity;
    }

    /**
     * Moves a whole crafted result into the player inventory, or nothing at all. Workspace results consume
     * their inputs as one unit, so a partial insert would either lose the remainder or skip the consumption.
     */
    private boolean moveWholeStackToPlayerInventory(ItemStack stack) {
        int start = getPlayerInventoryStartMenuIndex();
        if (start < 0 || stack.isEmpty()) {
            return false;
        }
        int end = slots.size();
        ItemStack[] snapshot = new ItemStack[end - start];
        for (int i = start; i < end; i++) {
            snapshot[i - start] = slots.get(i).getItem().copy();
        }
        ItemStack toInsert = stack.copy();
        moveItemStackTo(toInsert, start, end, true);
        if (toInsert.isEmpty()) {
            return true;
        }
        for (int i = start; i < end; i++) {
            Slot slot = slots.get(i);
            if (!ItemStack.matches(slot.getItem(), snapshot[i - start])) {
                slot.set(snapshot[i - start]);
            }
        }
        return false;
    }

    private ItemStack tryMoveStackToCurioSlot(Player player, Slot sourceSlot, ItemStack sourceStack) {
        if (sourceStack.isEmpty() || isCurioSlot(sourceSlot)) {
            return ItemStack.EMPTY;
        }
        if (menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.CURIOS) {
            return ItemStack.EMPTY;
        }

        for (var targetSlot : getSlots(WcwtSlotSemantics.AE_CURIOS)) {
            if (targetSlot == sourceSlot || isManualOnlyEquipmentSlot(targetSlot)
                    || targetSlot.hasItem() || !targetSlot.mayPlace(sourceStack)) {
                continue;
            }

            ItemStack original = sourceStack.copy();
            if (moveItemStackTo(sourceStack, targetSlot.index, targetSlot.index + 1, false)) {
                finishPriorityQuickMove(player, sourceSlot, sourceStack);
                return original;
            }
        }

        return ItemStack.EMPTY;
    }

    private void finishPriorityQuickMove(Player player, Slot sourceSlot, ItemStack remainingStack) {
        if (remainingStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(player, remainingStack);
    }

    @Nullable
    private Slot getPlayerArmorSlot(EquipmentSlot equipmentSlot) {
        var semantic = switch (equipmentSlot) {
            case HEAD -> WcwtSlotSemantics.AE2WTLIB_HELMET;
            case CHEST -> WcwtSlotSemantics.AE2WTLIB_CHESTPLATE;
            case LEGS -> WcwtSlotSemantics.AE2WTLIB_LEGGINGS;
            case FEET -> WcwtSlotSemantics.AE2WTLIB_BOOTS;
            default -> null;
        };
        if (semantic == null) {
            return null;
        }
        var armorSlots = getSlots(semantic);
        return armorSlots.isEmpty() ? null : armorSlots.get(0);
    }

    private boolean isPlayerArmorSlot(Slot slot) {
        return slot == getPlayerArmorSlot(EquipmentSlot.HEAD)
                || slot == getPlayerArmorSlot(EquipmentSlot.CHEST)
                || slot == getPlayerArmorSlot(EquipmentSlot.LEGS)
                || slot == getPlayerArmorSlot(EquipmentSlot.FEET);
    }

    private boolean isManualOnlyEquipmentSlot(Slot slot) {
        var semantic = getSlotSemantic(slot);
        return semantic == WcwtSlotSemantics.AE2WTLIB_HELMET
                || semantic == WcwtSlotSemantics.AE2WTLIB_CHESTPLATE
                || semantic == WcwtSlotSemantics.AE2WTLIB_LEGGINGS
                || semantic == WcwtSlotSemantics.AE2WTLIB_BOOTS
                || semantic == WcwtSlotSemantics.AE2WTLIB_OFFHAND
                || isDecorativeArmorSemantic(semantic)
                || semantic == WcwtSlotSemantics.AE_CURIOS;
    }

    private boolean isCurioSlot(Slot slot) {
        return getSlots(WcwtSlotSemantics.AE_CURIOS).contains(slot);
    }

    private boolean isExtendedUiSlotUnavailable(@Nullable appeng.menu.SlotSemantic semantic) {
        if (menuHost == null) {
            return false;
        }
        var currentUI = menuHost.getCurrentExtendedUI();
        if (semantic == WcwtSlotSemantics.WCWT_TOOLKIT) {
            return currentUI != IExtendedUIHost.ExtendedUIType.TOOLKIT;
        }
        if (semantic == WcwtSlotSemantics.AE_CURIOS) {
            return currentUI != IExtendedUIHost.ExtendedUIType.CURIOS;
        }
        if (isDecorativeArmorSemantic(semantic)) {
            return currentUI != IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR;
        }
        if (semantic == WcwtSlotSemantics.COPY_PATTERN
                || semantic == WcwtSlotSemantics.WCWT_STORAGE_CELL
                || semantic == WcwtSlotSemantics.WCWT_CELL_UPGRADE) {
            return currentUI != IExtendedUIHost.ExtendedUIType.ADVANCED_CODING;
        }
        if (semantic == WcwtSlotSemantics.WCWT_RESONATING_STORAGE) {
            return currentUI != IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING;
        }
        return false;
    }

    private ItemStack tryToolkitQuickMoveShortcuts(Player player, Slot sourceSlot, ItemStack sourceStack) {
        if (isClientSide()) {
            return ItemStack.EMPTY;
        }
        if (menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.TOOLKIT) {
            return ItemStack.EMPTY;
        }
        var toolkitSlotsOrdered = getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
        if (toolkitSlotsOrdered.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (toolkitSlotsOrdered.contains(sourceSlot)) {
            return tryQuickMoveToolkitToPlayerBulk(sourceSlot, sourceStack);
        }
        if (isPlayerHotbarOrStorageSemanticSlot(sourceSlot)) {
            if (ToolkitItemRules.isEligibleForToolkitQuickFill(sourceStack)) {
                return tryQuickMovePlayerIntoToolkitSlots(sourceSlot, sourceStack);
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack tryMoveCurioToPlayerInventoryFirst(Player player, Slot sourceSlot, ItemStack sourceStack) {
        if (sourceStack.isEmpty() || !isCurioSlot(sourceSlot)) {
            return ItemStack.EMPTY;
        }
        if (menuHost.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.CURIOS) {
            return ItemStack.EMPTY;
        }
        int playerInventoryStart = getPlayerInventoryStartMenuIndex();
        if (playerInventoryStart < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack original = sourceStack.copy();
        if (moveItemStackTo(sourceStack, playerInventoryStart, slots.size(), false)) {
            finishPriorityQuickMove(player, sourceSlot, sourceStack);
            return original;
        }
        return ItemStack.EMPTY;
    }

    private boolean isPlayerHotbarOrStorageSemanticSlot(Slot slot) {
        var semantic = getSlotSemantic(slot);
        return semantic == SlotSemantics.PLAYER_HOTBAR || semantic == SlotSemantics.PLAYER_INVENTORY;
    }

    private boolean isOffhandSlot(Slot slot) {
        return getSlots(WcwtSlotSemantics.AE2WTLIB_OFFHAND).contains(slot);
    }

    private boolean isInactiveManualWorkspaceInputSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
        var mode = getManualWorkspaceMode();
        if (semantic == SlotSemantics.CRAFTING_GRID) {
            return mode != ManualWorkspaceMode.CRAFTING;
        }
        if (semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION) {
            return mode != ManualWorkspaceMode.SMITHING;
        }
        if (semantic == WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT) {
            return mode != ManualWorkspaceMode.ANVIL;
        }
        if (semantic == WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT) {
            return mode != ManualWorkspaceMode.STONECUTTER;
        }
        return false;
    }

    private static boolean isManualSmithingOrAnvilInputSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
        return semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RIGHT
                || semantic == WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT;
    }

    public boolean isManualWorkspaceResultSlot(@Nullable Slot slot) {
        return slot != null && (slot == manualStonecutterResultSlot
                || slot == manualSmithingResultSlot
                || slot == manualAnvilResultSlot);
    }

    private boolean shouldHandleManualWorkspaceResultAction(InventoryAction action, int slotIndex) {
        return isCraftingResultAction(action)
                && slotIndex >= 0
                && slotIndex < slots.size()
                && isManualWorkspaceResultSlot(slots.get(slotIndex));
    }

    private boolean canCraftManualWorkspaceResult(Player player, @Nullable Slot resultSlot) {
        if (resultSlot == null) {
            return false;
        }
        if (resultSlot instanceof ManualStonecutterResultSlot s) {
            return s.canCraft(player);
        }
        if (resultSlot instanceof ManualSmithingResultSlot s) {
            return s.canCraft(player);
        }
        if (resultSlot instanceof ManualAnvilResultSlot s) {
            return s.canCraft(player);
        }
        return resultSlot.isActive() && resultSlot.hasItem() && resultSlot.mayPickup(player);
    }

    private void handleManualWorkspaceResultAction(ServerPlayer player, InventoryAction action, Slot resultSlot) {
        if (!canCraftManualWorkspaceResult(player, resultSlot)) {
            return;
        }
        if (resultSlot == manualStonecutterResultSlot) {
            handleManualStonecutterAction(player, action);
            updateManualStonecutterResult();
            forceInventorySyncOnNextBroadcast();
            broadcastChanges();
            return;
        }
        if (resultSlot == manualSmithingResultSlot) {
            handleManualBridgeAction(player, action, manualSmithingResultSlot,
                    () -> manualSmithingBridge.takeResult(player, manualSmithingResultSlot.getItem().copy()),
                    this::updateManualSmithingResult);
            forceInventorySyncOnNextBroadcast();
            broadcastChanges();
            return;
        }
        if (resultSlot == manualAnvilResultSlot) {
            handleManualBridgeAction(player, action, manualAnvilResultSlot,
                    () -> manualAnvilBridge.takeResult(player, manualAnvilResultSlot.getItem().copy()),
                    this::updateManualAnvilResult);
            forceInventorySyncOnNextBroadcast();
            broadcastChanges();
        }
    }

    private void handleManualStonecutterAction(ServerPlayer player, InventoryAction action) {
        if (menuHost == null) {
            return;
        }
        var inv = menuHost.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_MANUAL_STONECUTTER);
        if (inv == null) {
            return;
        }
        ItemStack unitResult = manualStonecutterResultSlot.getItem().copy();
        if (unitResult.isEmpty()) {
            return;
        }
        int perCraft = Math.max(1, unitResult.getCount());
        int maxStackSize = Math.max(1, unitResult.getMaxStackSize());
        int craftsPerStack = Math.max(1, maxStackSize / perCraft);

        if (action == InventoryAction.CRAFT_ITEM || action == InventoryAction.CRAFT_STACK) {
            ItemStack carried = getCarried();
            if (!carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, unitResult)) {
                return;
            }
            int roomInHand = carried.isEmpty() ? maxStackSize : Math.max(0, maxStackSize - carried.getCount());
            int maxByHand = roomInHand / perCraft;
            int requested = action == InventoryAction.CRAFT_STACK ? Math.min(craftsPerStack, maxByHand) : (maxByHand > 0 ? 1 : 0);
            if (requested <= 0) {
                return;
            }
            int crafted = consumeManualStonecutterInputs(player, inv, requested);
            if (crafted <= 0) {
                return;
            }
            int totalOut = crafted * perCraft;
            ItemStack out = unitResult.copyWithCount(carried.isEmpty() ? totalOut : carried.getCount() + totalOut);
            out.onCraftedBy(player.level(), player, totalOut);
            setCarried(out);
            return;
        }

        // CRAFT_SHIFT -> up to 1 stack into player inventory; CRAFT_ALL (Space) -> fill player inventory.
        int roomInInv = countInventoryCapacityFor(player, unitResult);
        int maxByInv = roomInInv / perCraft;
        int requested = action == InventoryAction.CRAFT_ALL
                ? maxByInv
                : Math.min(craftsPerStack, maxByInv);
        if (requested <= 0) {
            return;
        }
        int crafted = consumeManualStonecutterInputs(player, inv, requested);
        if (crafted <= 0) {
            return;
        }
        var playerTarget = new PlayerInternalInventory(player.getInventory());
        int remainingOutputs = crafted * perCraft;
        while (remainingOutputs > 0) {
            int chunk = Math.min(maxStackSize, remainingOutputs);
            ItemStack chunkStack = unitResult.copyWithCount(chunk);
            chunkStack.onCraftedBy(player.level(), player, chunk);
            ItemStack leftover = playerTarget.addItems(chunkStack);
            remainingOutputs -= chunk;
            if (!leftover.isEmpty()) {
                Platform.spawnDrops(player.level(), player.blockPosition(), List.of(leftover));
            }
        }
    }

    private int consumeManualStonecutterInputs(Player player, InternalInventory inv, int requestedCrafts) {
        ItemStack input = inv.getStackInSlot(0);
        if (input.isEmpty() || requestedCrafts <= 0) {
            return 0;
        }
        int fromSlot = Math.min(input.getCount(), requestedCrafts);
        int fromNetwork = 0;
        AEItemKey inputKey = AEItemKey.of(input);
        if (fromSlot < requestedCrafts && !isClientSide() && inputKey != null) {
            var filter = ViewCellItem.createItemFilter(getViewCells());
            if (filter == null || filter.isListed(inputKey)) {
                long extracted = StorageHelper.poweredExtraction(energySource, storage, inputKey,
                        requestedCrafts - fromSlot, getActionSource());
                fromNetwork = (int) Math.min(extracted, requestedCrafts - fromSlot);
            }
        }
        int totalCrafts = fromSlot + fromNetwork;
        if (totalCrafts <= 0) {
            return 0;
        }
        ItemStack[] before = new ItemStack[] { input.copy() };
        manualStonecutterResultContainer.awardUsedRecipes(player, List.of(input.copy()));
        ItemStack remainingInput = input.copy();
        remainingInput.shrink(fromSlot);
        inv.setItemDirect(0, remainingInput.isEmpty() ? ItemStack.EMPTY : remainingInput);
        playManualStonecutterSound(player);
        if (remainingInput.isEmpty()) {
            restockManualWorkspaceInputsAeStyle(inv, before);
        }
        return totalCrafts;
    }

    private void handleManualBridgeAction(ServerPlayer player, InventoryAction action, Slot resultSlot,
                                          Runnable takeOne, Runnable refreshResult) {
        ItemStack template = resultSlot.getItem().copy();
        if (template.isEmpty()) {
            return;
        }
        int perCraft = Math.max(1, template.getCount());
        int maxStackSize = Math.max(1, template.getMaxStackSize());
        int craftsPerStack = Math.max(1, maxStackSize / perCraft);
        int maxCrafts = switch (action) {
            case CRAFT_ITEM -> 1;
            case CRAFT_STACK, CRAFT_SHIFT -> craftsPerStack;
            case CRAFT_ALL -> craftsPerStack * Inventory.INVENTORY_SIZE;
            default -> 0;
        };
        boolean toHand = action == InventoryAction.CRAFT_ITEM || action == InventoryAction.CRAFT_STACK;
        for (int i = 0; i < maxCrafts; i++) {
            if (!canCraftManualWorkspaceResult(player, resultSlot)) {
                break;
            }
            ItemStack current = resultSlot.getItem().copy();
            if (!ItemStack.isSameItemSameComponents(template, current)) {
                break;
            }
            if (toHand) {
                ItemStack carried = getCarried();
                if (!carried.isEmpty()
                        && (!ItemStack.isSameItemSameComponents(carried, current)
                                || carried.getCount() + current.getCount() > current.getMaxStackSize())) {
                    break;
                }
                takeOne.run();
                if (carried.isEmpty()) {
                    setCarried(current);
                } else {
                    ItemStack merged = carried.copy();
                    merged.grow(current.getCount());
                    setCarried(merged);
                }
            } else {
                if (!moveWholeStackToPlayerInventory(current)) {
                    break;
                }
                takeOne.run();
            }
            refreshResult.run();
        }
    }

    private boolean shouldHandleManualCraftingResultAction(InventoryAction action, int slotIndex) {
        if (getManualWorkspaceMode() != ManualWorkspaceMode.CRAFTING
                || !isCraftingResultAction(action)
                || !isManualCraftingReplacementEnabled()
                || slotIndex < 0
                || slotIndex >= slots.size()) {
            return false;
        }
        return getSlots(SlotSemantics.CRAFTING_RESULT).contains(slots.get(slotIndex));
    }

    private static boolean isCraftingResultAction(InventoryAction action) {
        return action == InventoryAction.CRAFT_SHIFT
                || action == InventoryAction.CRAFT_ALL
                || action == InventoryAction.CRAFT_ITEM
                || action == InventoryAction.CRAFT_STACK;
    }

    private boolean isManualCraftingReplacementEnabled() {
        return isManualCraftingItemSubstitution() || isManualCraftingFluidSubstitution();
    }

    private void handleManualCraftingResultAction(ServerPlayer player, InventoryAction action) {
        InternalInventory craftingMatrix = getCraftingMatrix();
        ItemStack initialOutput = getManualCraftingOutput();
        if (initialOutput.isEmpty()) {
            return;
        }

        int howManyPerCraft = Math.max(1, initialOutput.getCount());
        int maxTimesToCraft;
        InternalInventory target;
        if (action == InventoryAction.CRAFT_SHIFT || action == InventoryAction.CRAFT_ALL) {
            target = new PlayerInternalInventory(player.getInventory());
            if (action == InventoryAction.CRAFT_SHIFT) {
                maxTimesToCraft = Math.max(1, initialOutput.getMaxStackSize() / howManyPerCraft);
            } else {
                maxTimesToCraft = Math.max(1,
                        initialOutput.getMaxStackSize() / howManyPerCraft * Inventory.INVENTORY_SIZE);
            }
        } else {
            target = new CarriedItemInventory(this);
            maxTimesToCraft = action == InventoryAction.CRAFT_STACK
                    ? Math.max(1, initialOutput.getMaxStackSize() / howManyPerCraft)
                    : 1;
        }

        boolean craftedAny = false;
        RecipeHolder<CraftingRecipe> cachedAlternativesRecipe = null;
        ManualCraftingRecipeAlternatives cachedAlternatives = null;
        manualCraftingActionSnapshot = null;
        try {
            for (int crafted = 0; crafted < maxTimesToCraft; crafted++) {
                CraftingInput input = createManualCraftingInput(craftingMatrix);
                RecipeHolder<CraftingRecipe> recipe = getCurrentRecipe();
                if (recipe == null || !recipe.value().matches(input, player.level())) {
                    updateManualCraftingResult();
                    recipe = getCurrentRecipe();
                    input = createManualCraftingInput(craftingMatrix);
                    if (recipe == null || !recipe.value().matches(input, player.level())) {
                        return;
                    }
                }

                ItemStack output = recipe.value().assemble(input, player.level().registryAccess());
                if (output.isEmpty() || !ItemStack.isSameItemSameComponents(initialOutput, output)) {
                    return;
                }
                if (!target.simulateAdd(output).isEmpty()) {
                    return;
                }

                ManualCraftingRecipeAlternatives recipeAlternatives = null;
                if (isManualCraftingItemSubstitution()) {
                    if (cachedAlternatives == null || cachedAlternativesRecipe != recipe) {
                        cachedAlternativesRecipe = recipe;
                        cachedAlternatives = new ManualCraftingRecipeAlternatives(recipe);
                    }
                    recipeAlternatives = cachedAlternatives;
                }

                ItemStack craftedStack = craftManualCraftingItem(player, recipe, output, recipeAlternatives);
                if (craftedStack.isEmpty()) {
                    return;
                }
                craftedAny = true;

                ItemStack extra = target.addItems(craftedStack);
                if (!extra.isEmpty()) {
                    Platform.spawnDrops(player.level(), player.blockPosition(), List.of(extra));
                    return;
                }
            }
        } finally {
            manualCraftingActionSnapshot = null;
            if (craftedAny) {
                slotsChanged(craftingMatrix.toContainer());
                // Let the normal server menu tick perform the full inventory broadcast once for the whole action.
                forceInventorySyncOnNextBroadcast();
            }
        }
    }

    private ItemStack getManualCraftingOutput() {
        for (Slot resultSlot : getSlots(SlotSemantics.CRAFTING_RESULT)) {
            ItemStack stack = resultSlot.getItem();
            if (!stack.isEmpty()) {
                return stack.copy();
            }
        }
        return ItemStack.EMPTY;
    }

    private CraftingInput createManualCraftingInput(InternalInventory craftingMatrix) {
        List<ItemStack> items = new ArrayList<>(9);
        for (int i = 0; i < Math.min(9, craftingMatrix.size()); i++) {
            items.add(craftingMatrix.getStackInSlot(i).copy());
        }
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, items);
    }

    private ItemStack craftManualCraftingItem(Player player, RecipeHolder<CraftingRecipe> recipe, ItemStack output,
            @Nullable ManualCraftingRecipeAlternatives recipeAlternatives) {
        InternalInventory craftingMatrix = getCraftingMatrix();
        ItemStack[] before = snapshotManualCraftingGrid(craftingMatrix);
        ItemStack crafted = output.copy();

        crafted.onCraftedBy(player.level(), player, crafted.getCount());
        EventHooks.firePlayerCraftingEvent(player, crafted, craftingMatrix.toContainer());

        consumeManualCraftingIngredients(player, craftingMatrix, recipe);
        restockManualCraftingInputs(craftingMatrix, before, recipe, crafted, recipeAlternatives);
        return crafted;
    }

    private static ItemStack[] snapshotManualCraftingGrid(InternalInventory craftingMatrix) {
        ItemStack[] before = new ItemStack[Math.min(9, craftingMatrix.size())];
        for (int i = 0; i < before.length; i++) {
            before[i] = craftingMatrix.getStackInSlot(i).copy();
        }
        return before;
    }

    private void consumeManualCraftingIngredients(Player player, InternalInventory craftingMatrix,
            RecipeHolder<CraftingRecipe> recipe) {
        NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(9, craftingMatrix.size()); i++) {
            items.set(i, craftingMatrix.getStackInSlot(i).copy());
        }
        var positioned = CraftingInput.ofPositioned(3, 3, items);

        CommonHooks.setCraftingPlayer(player);
        NonNullList<ItemStack> remainingItems;
        try {
            remainingItems = recipe.value().getRemainingItems(positioned.input());
        } finally {
            CommonHooks.setCraftingPlayer(null);
        }

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int slotIndex = y * 3 + x;
                if (slotIndex >= craftingMatrix.size()) {
                    continue;
                }
                int remainderIndex = (y - positioned.top()) * 3 + (x - positioned.left());
                craftingMatrix.extractItem(slotIndex, 1, false);
                if (remainderIndex < 0 || remainderIndex >= remainingItems.size()) {
                    continue;
                }
                ItemStack remainingInSlot = remainingItems.get(remainderIndex);
                if (remainingInSlot.isEmpty()) {
                    continue;
                }
                if (craftingMatrix.getStackInSlot(slotIndex).isEmpty()) {
                    craftingMatrix.setItemDirect(slotIndex, remainingInSlot.copy());
                } else if (!player.getInventory().add(remainingInSlot.copy())) {
                    player.drop(remainingInSlot.copy(), false);
                }
            }
        }
    }

    private void restockManualCraftingInputs(InternalInventory craftingMatrix, ItemStack[] before,
            RecipeHolder<CraftingRecipe> recipe, ItemStack expectedOutput,
            @Nullable ManualCraftingRecipeAlternatives recipeAlternatives) {
        if (isClientSide() || menuHost == null || before == null) {
            return;
        }
        var filter = ViewCellItem.createItemFilter(getViewCells());
        WcwtMeIngredientExtraction.AvailableItems availableStacks = null;
        for (int slot = 0; slot < Math.min(craftingMatrix.size(), before.length); slot++) {
            ItemStack previous = before[slot];
            if (previous == null || previous.isEmpty()) {
                continue;
            }
            ItemStack current = craftingMatrix.getStackInSlot(slot);
            if (!current.isEmpty()) {
                if (isManualCraftingFluidSubstitution()
                        && tryFillManualCraftingContainerFromFluid(craftingMatrix, slot, previous, current, before, recipe,
                                expectedOutput)) {
                    continue;
                }
                continue;
            }
            if (availableStacks == null) {
                // One indexed snapshot per action: "craft all" used to copy the whole network inventory per craft
                // and then walk every key of it per emptied slot.
                if (manualCraftingActionSnapshot == null) {
                    manualCraftingActionSnapshot = WcwtMeIngredientExtraction.AvailableItems.of(
                            storage.getAvailableStacks(), filter);
                }
                availableStacks = manualCraftingActionSnapshot;
            }
            ItemStack replacement = extractManualCraftingReplacement(slot, previous, before, recipe, expectedOutput,
                    filter, availableStacks, recipeAlternatives);
            if (!replacement.isEmpty()) {
                craftingMatrix.setItemDirect(slot, replacement);
            }
        }
    }

    private ItemStack extractManualCraftingReplacement(int slot, ItemStack previous, ItemStack[] before,
            RecipeHolder<CraftingRecipe> recipe, ItemStack expectedOutput, @Nullable IPartitionList filter,
            WcwtMeIngredientExtraction.AvailableItems availableStacks, @Nullable ManualCraftingRecipeAlternatives recipeAlternatives) {
        ItemStack exact = extractManualCraftingExactReplacement(previous, filter);
        if (!exact.isEmpty()) {
            return exact;
        }
        if (!isManualCraftingItemSubstitution()) {
            return ItemStack.EMPTY;
        }

        List<ItemStack> alternatives = manualCraftingAlternativesFor(slot, previous);
        ItemStack rememberedReplacement = extractManualCraftingAlternativeReplacement(slot, before, recipe,
                expectedOutput, filter, availableStacks, alternatives);
        if (!rememberedReplacement.isEmpty()) {
            return rememberedReplacement;
        }

        List<ItemStack> recipeDerivedAlternatives = recipeAlternatives == null
                ? List.of()
                : recipeAlternatives.getAlternatives(previous);
        if (recipeDerivedAlternatives.isEmpty()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> expandedAlternatives = mergeManualCraftingAlternatives(alternatives, recipeDerivedAlternatives);
        if (expandedAlternatives.size() == alternatives.size()) {
            return ItemStack.EMPTY;
        }
        return extractManualCraftingAlternativeReplacement(slot, before, recipe, expectedOutput, filter,
                availableStacks, expandedAlternatives);
    }

    private ItemStack extractManualCraftingAlternativeReplacement(int slot, ItemStack[] before,
            RecipeHolder<CraftingRecipe> recipe, ItemStack expectedOutput, @Nullable IPartitionList filter,
            WcwtMeIngredientExtraction.AvailableItems availableStacks, List<ItemStack> alternatives) {
        if (alternatives.isEmpty()) {
            return ItemStack.EMPTY;
        }
        var wideIngredient = WcwtMeIngredientExtraction.ingredientFromItemStacks(alternatives);
        for (AEItemKey candidate : manualCraftingReplacementCandidates(alternatives, wideIngredient, filter,
                availableStacks)) {
            ItemStack candidateStack = candidate.toStack();
            if (!isManualCraftingReplacementValid(slot, candidateStack, before, recipe, expectedOutput)) {
                continue;
            }
            long extracted = StorageHelper.poweredExtraction(energySource, storage, candidate, 1, getActionSource());
            if (extracted > 0) {
                return candidate.toStack(1);
            }
        }
        return ItemStack.EMPTY;
    }

    private static List<ItemStack> mergeManualCraftingAlternatives(List<ItemStack> remembered,
            List<ItemStack> recipeDerived) {
        List<ItemStack> merged = new ArrayList<>(remembered.size() + recipeDerived.size());
        merged.addAll(WcwtIngredientPriorities.deduplicateItemAlternatives(remembered));
        for (ItemStack alternative : WcwtIngredientPriorities.deduplicateItemAlternatives(recipeDerived)) {
            if (!containsSameItemAndComponents(merged, alternative)) {
                merged.add(alternative.copyWithCount(1));
            }
        }
        return merged;
    }

    private static boolean containsSameItemAndComponents(List<ItemStack> stacks, ItemStack candidate) {
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItemSameComponents(stack, candidate)) {
                return true;
            }
        }
        return false;
    }

    private ItemStack extractManualCraftingExactReplacement(ItemStack previous, @Nullable IPartitionList filter) {
        AEItemKey key = AEItemKey.of(previous);
        if (key == null || filter != null && !filter.isListed(key)) {
            return ItemStack.EMPTY;
        }
        long extracted = StorageHelper.poweredExtraction(energySource, storage, key, 1, getActionSource());
        return extracted > 0 ? key.toStack(1) : ItemStack.EMPTY;
    }

    private List<ItemStack> manualCraftingAlternativesFor(int slot, ItemStack previous) {
        if (slot < 0 || slot >= manualCraftingSlotAlternatives.size()) {
            return List.of();
        }
        List<ItemStack> alternatives = manualCraftingSlotAlternatives.get(slot);
        if (alternatives.isEmpty()) {
            return List.of();
        }
        var wideIngredient = WcwtMeIngredientExtraction.ingredientFromItemStacks(alternatives);
        return WcwtStackMatching.matchesAnyAlternative(previous, alternatives, wideIngredient)
                ? alternatives
                : List.of();
    }

    private List<AEItemKey> manualCraftingReplacementCandidates(List<ItemStack> alternatives,
            @Nullable net.minecraft.world.item.crafting.Ingredient wideIngredient, @Nullable IPartitionList filter,
            WcwtMeIngredientExtraction.AvailableItems availableStacks) {
        List<ItemStack> orderedAlternatives = WcwtIngredientPriorities.deduplicateItemAlternatives(alternatives);
        java.util.LinkedHashSet<AEItemKey> candidates = new java.util.LinkedHashSet<>();
        for (ItemStack alternative : orderedAlternatives) {
            AEItemKey key = AEItemKey.of(alternative);
            if (key != null && availableStacks.amount(key) > 0 && (filter == null || filter.isListed(key))) {
                candidates.add(key);
            }
        }
        if (WcwtStackMatching.requiresExactItemKeyMatch(alternatives)) {
            return new ArrayList<>(candidates);
        }
        // The snapshot is indexed by item and already filtered by the view cells. Only keys of the alternatives'
        // items can match, so the whole network is never walked per slot.
        for (ItemStack alternative : orderedAlternatives) {
            if (alternative.isEmpty()) {
                continue;
            }
            for (AEItemKey key : availableStacks.keysFor(alternative.getItem())) {
                if (!candidates.contains(key) && WcwtStackMatching.matchesItemKey(key, alternatives, wideIngredient)) {
                    candidates.add(key);
                }
            }
        }
        return new ArrayList<>(candidates);
    }

    private boolean isManualCraftingReplacementValid(int slot, ItemStack candidate, ItemStack[] before,
            RecipeHolder<CraftingRecipe> recipe, ItemStack expectedOutput) {
        if (candidate.isEmpty()) {
            return false;
        }
        List<ItemStack> adjusted = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = i < before.length ? before[i] : ItemStack.EMPTY;
            adjusted.add(i == slot ? candidate.copyWithCount(1) : stack.copy());
        }
        CraftingInput input = CraftingInput.of(3, 3, adjusted);
        return recipe.value().matches(input, getPlayer().level())
                && ItemStack.isSameItemSameComponents(
                        expectedOutput,
                        recipe.value().assemble(input, getPlayer().level().registryAccess()));
    }

    private boolean tryFillManualCraftingContainerFromFluid(InternalInventory craftingMatrix, int slot,
            ItemStack previous, ItemStack current, ItemStack[] before, RecipeHolder<CraftingRecipe> recipe,
            ItemStack expectedOutput) {
        if (current.getCount() != 1) {
            return false;
        }
        GenericStack contained = ContainerItemStrategies.getContainedStack(previous, AEKeyType.fluids());
        if (contained == null || !(contained.what() instanceof AEFluidKey fluidKey) || contained.amount() <= 0) {
            return false;
        }
        int amount = (int) Math.min(Integer.MAX_VALUE, contained.amount());
        ItemStack filledContainer = fillManualCraftingFluidContainer(current, fluidKey, amount);
        if (filledContainer.isEmpty()) {
            return false;
        }
        if (!isManualCraftingReplacementValid(slot, filledContainer, before, recipe, expectedOutput)) {
            return false;
        }
        long available = StorageHelper.poweredExtraction(energySource, storage, fluidKey, amount, getActionSource(),
                Actionable.SIMULATE);
        if (available < amount) {
            return false;
        }
        long extracted = StorageHelper.poweredExtraction(energySource, storage, fluidKey, amount, getActionSource());
        if (extracted < amount) {
            if (extracted > 0) {
                returnExtracted(energySource, storage, fluidKey, extracted);
            }
            return false;
        }
        craftingMatrix.setItemDirect(slot, filledContainer.copyWithCount(1));
        return true;
    }

    private ItemStack fillManualCraftingFluidContainer(ItemStack emptyContainer, AEFluidKey fluidKey, int amount) {
        ItemStack filled = emptyContainer.copyWithCount(1);
        var fluidHandler = FluidUtil.getFluidHandler(filled).orElse(null);
        if (fluidHandler != null) {
            int fillable = fluidHandler.fill(fluidKey.toStack(amount), Actionable.SIMULATE.getFluidAction());
            if (fillable >= amount) {
                int filledAmount = fluidHandler.fill(fluidKey.toStack(amount), Actionable.MODULATE.getFluidAction());
                if (filledAmount >= amount) {
                    return fluidHandler.getContainer();
                }
            }
        }

        if (emptyContainer.is(Items.BUCKET)) {
            ItemStack bucket = FluidUtil.getFilledBucket(fluidKey.toStack(amount));
            if (!bucket.isEmpty()) {
                return bucket.copyWithCount(1);
            }
        }
        return ItemStack.EMPTY;
    }

    private static final class ManualCraftingRecipeAlternatives {
        private final RecipeHolder<CraftingRecipe> recipe;
        private final HashMap<AEItemKey, List<ItemStack>> cache = new HashMap<>();
        private @Nullable List<Ingredient> ingredients;

        private ManualCraftingRecipeAlternatives(RecipeHolder<CraftingRecipe> recipe) {
            this.recipe = recipe;
        }

        private List<ItemStack> getAlternatives(ItemStack previous) {
            AEItemKey previousKey = AEItemKey.of(previous);
            if (previousKey == null) {
                return List.of();
            }
            return cache.computeIfAbsent(previousKey, ignored -> collectAlternatives(previous));
        }

        private List<ItemStack> collectAlternatives(ItemStack previous) {
            List<ItemStack> result = new ArrayList<>();
            for (Ingredient ingredient : getIngredients()) {
                if (ingredient == null || ingredient.isEmpty() || !ingredient.test(previous)) {
                    continue;
                }
                for (ItemStack candidate : ingredient.getItems()) {
                    if (!candidate.isEmpty() && !containsSameItemAndComponents(result, candidate)) {
                        result.add(candidate.copyWithCount(1));
                    }
                }
            }
            return result;
        }

        private List<Ingredient> getIngredients() {
            if (ingredients == null) {
                ingredients = List.copyOf(CraftingRecipeUtil.getIngredients(recipe.value()));
            }
            return ingredients;
        }
    }

    @Override
    protected boolean isValidQuickMoveDestination(Slot candidateSlot, ItemStack stackToMove, boolean fromPlayerSide) {
        if (candidateSlot instanceof PatternProviderSlot) {
            return false;
        }
        // Equipment slots are intentionally manual-only. This blocks both
        // shift-click and inventory-sorting mods while preserving mouse input.
        if (isManualOnlyEquipmentSlot(candidateSlot)) {
            return false;
        }
        if (!fromPlayerSide && isOffhandSlot(candidateSlot)) {
            return false;
        }
        var candidateSemantic = getSlotSemantic(candidateSlot);
        if (isInactiveManualWorkspaceInputSemantic(candidateSemantic)) {
            return false;
        }
        if (fromPlayerSide
                && !getLinkStatus().connected()
                && isManualSmithingOrAnvilInputSemantic(candidateSemantic)) {
            return false;
        }
        if (candidateSemantic == WcwtSlotSemantics.WCWT_PATTERN_CACHE && isTerminalCollapsed()) {
            return false;
        }
        if (isExtendedUiSlotUnavailable(candidateSemantic)) {
            return false;
        }
        if (!super.isValidQuickMoveDestination(candidateSlot, stackToMove, fromPlayerSide)) {
            if (DEBUG_QUICKMOVE_UPGRADE && isUpgradeLikeSemantic(getSlotSemantic(candidateSlot))) {
                logQuickMoveUpgrade("reject(super) fromPlayerSide={}, moving={}, candidate={}",
                        fromPlayerSide, describeStack(stackToMove), describeSlot(candidateSlot));
            }
            return false;
        }

        if (menuHost == null) {
            if (DEBUG_QUICKMOVE_UPGRADE && isUpgradeLikeSemantic(getSlotSemantic(candidateSlot))) {
                logQuickMoveUpgrade("accept(noHost) fromPlayerSide={}, moving={}, candidate={}",
                        fromPlayerSide, describeStack(stackToMove), describeSlot(candidateSlot));
            }
            return true;
        }

        var semantic = candidateSemantic;
        if (DEBUG_QUICKMOVE_UPGRADE && isUpgradeLikeSemantic(semantic)) {
            logQuickMoveUpgrade("accept fromPlayerSide={}, moving={}, candidate={}",
                    fromPlayerSide, describeStack(stackToMove), describeSlot(candidateSlot));
        }
        return true;
    }

    private static boolean isDecorativeArmorSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
        return semantic == WcwtSlotSemantics.DECORATIVE_HELMET
                || semantic == WcwtSlotSemantics.DECORATIVE_ARMOR
                || semantic == WcwtSlotSemantics.DECORATIVE_SHIN_GUARDS
                || semantic == WcwtSlotSemantics.DECORATIVE_BOOTS;
    }

    private int getPlayerInventoryStartMenuIndex() {
        var inventory = getPlayerInventory();
        int compartment = inventory.items.size();
        int start = slots.size() - compartment;
        return start < 0 || start >= slots.size() ? -1 : start;
    }

    private ItemStack tryQuickMoveToolkitToPlayerBulk(Slot toolkitSlot, ItemStack toolkitStack) {
        if (toolkitStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int mainStorageStartMenu = getPlayerInventoryStartMenuIndex();
        if (mainStorageStartMenu < 0 || mainStorageStartMenu >= slots.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = toolkitStack.copy();
        if (moveItemStackTo(toolkitStack, mainStorageStartMenu, slots.size(), false)) {
            finishPriorityQuickMove(getPlayerInventory().player, toolkitSlot, toolkitStack);
            return original;
        }
        return ItemStack.EMPTY;
    }

    private ItemStack tryQuickMovePlayerIntoToolkitSlots(Slot sourceSlot, ItemStack sourceStack) {
        if (sourceStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        var toolkitSlotsOrdered = getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
        Slot[] lookup = buildToolkitLogicalSlotLookup(toolkitSlotsOrdered);
        ItemStack original = sourceStack.copy();
        if (tryMoveStackIntoToolkitLogicalSlots(sourceSlot, sourceStack, original, lookup,
                toolkitMemoryInsertionOrder(sourceStack), true) != ItemStack.EMPTY) {
            return original;
        }
        if (tryMoveStackIntoToolkitLogicalSlots(sourceSlot, sourceStack, original, lookup,
                ToolkitItemRules.insertionIndexOrder(sourceStack), false) != ItemStack.EMPTY) {
            return original;
        }
        return ItemStack.EMPTY;
    }

    private ItemStack tryMoveStackIntoToolkitLogicalSlots(Slot sourceSlot, ItemStack sourceStack, ItemStack original,
                                                          Slot[] lookup, int[] logicalIndexes,
                                                          boolean requireMemoryMatch) {
        for (int logicalIndex : logicalIndexes) {
            if (logicalIndex < 0 || logicalIndex >= lookup.length) {
                continue;
            }
            if (!toolkitMemoryMatches(logicalIndex, sourceStack)) {
                continue;
            }
            if (!requireMemoryMatch && hasToolkitMemory(logicalIndex)) {
                continue;
            }
            Slot targetSlot = lookup[logicalIndex];
            if (targetSlot == null || targetSlot.hasItem() || !targetSlot.mayPlace(sourceStack)) {
                continue;
            }
            int tgtMenu = slots.indexOf(targetSlot);
            if (tgtMenu < 0) {
                continue;
            }
            if (moveItemStackTo(sourceStack, tgtMenu, tgtMenu + 1, false)) {
                finishPriorityQuickMove(getPlayerInventory().player, sourceSlot, sourceStack);
                return original;
            }
        }
        return ItemStack.EMPTY;
    }

    private int[] toolkitMemoryInsertionOrder(ItemStack stack) {
        var memory = toolkitMemoryInventory();
        if (memory == null || stack.isEmpty()) {
            return new int[0];
        }
        int limit = Math.min(memory.size(), TOOLKIT_MEMORY_ITEM_MATCH_LIMIT);
        int[] tmp = new int[limit];
        int count = 0;
        for (int slot = 0; slot < limit; slot++) {
            if (!memory.getStackInSlot(slot).isEmpty() && toolkitMemoryMatches(slot, stack)) {
                tmp[count++] = slot;
            }
        }
        int[] out = new int[count];
        System.arraycopy(tmp, 0, out, 0, count);
        return out;
    }

    private Slot[] buildToolkitLogicalSlotLookup(List<Slot> toolkitSlotsOrdered) {
        Slot[] lookup = new Slot[toolkitSlotsOrdered.size()];
        for (Slot slot : toolkitSlotsOrdered) {
            if (slot instanceof ToolkitSlot toolkitSlot) {
                int logical = toolkitSlot.toolkitLogicalIndex();
                if (logical >= 0 && logical < lookup.length) {
                    lookup[logical] = slot;
                }
            }
        }
        return lookup;
    }

    /**
     * 客户端可见的元件 ItemStack（COPY 自 WCWT_STORAGE_CELL 槽，由 vanilla broadcastChanges 同步）。
     * 用于客户端读取元件 config 数据（DataComponent 序列化在 stack 上）。
     */
    private ItemStack getCurrentCellStack() {
        var slots = getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL);
        return slots.isEmpty() ? ItemStack.EMPTY : slots.get(0).getItem();
    }

    /**
     * 元件编辑区当前可用槽位数量（双端可调用）。
     *  - 已放入元件：取 cwi.getConfigInventory(stack).size()（典型为 18 / 36 / 63）
     *  - 未放入 + KEEP_ON_REMOVE：返回 63（沿用最大容量做占位）
     *  - 其他：0
     */
    public int getCellConfigInventorySize() {
        var inv = currentCellConfigInventory();
        if (cachedCellConfigIsCell) {
            return inv == null ? 0 : inv.size();
        }
        return cellCopyMode == CopyMode.KEEP_ON_REMOVE ? 63 : 0;
    }

    /**
     * The config inventory of the current cell item, parsed again only when that item changes. Reading it is
     * read-only on both sides; the server writes through the host's own copy.
     */
    @Nullable
    private ConfigInventory currentCellConfigInventory() {
        var stack = getCurrentCellStack();
        if (!cachedCellConfigResolved || !ItemStack.matches(stack, cachedCellConfigStack)) {
            cachedCellConfigStack = stack.copy();
            cachedCellConfigIsCell = !stack.isEmpty() && stack.getItem() instanceof ICellWorkbenchItem;
            cachedCellConfigInventory = cachedCellConfigIsCell
                    ? ((ICellWorkbenchItem) stack.getItem()).getConfigInventory(stack)
                    : null;
            cachedCellConfigResolved = true;
        }
        return cachedCellConfigInventory;
    }

    /**
     * 读取元件编辑区第 idx 格的 GenericStack（双端可调用：直接解析当前 cell ItemStack 上的 DataComponent）。
     * 越界/空槽返回 null。
     */
    @Nullable
    public GenericStack getCellConfigStack(int idx) {
        var inv = currentCellConfigInventory();
        if (inv == null || idx < 0 || idx >= inv.size()) return null;
        return inv.getStack(idx);
    }

    public boolean isCellConfigKeyAllowed(int idx, @Nullable AEKey key) {
        if (key == null) {
            return true;
        }
        var inv = currentCellConfigInventory();
        return inv != null && idx >= 0 && idx < inv.size() && inv.isAllowedIn(idx, key);
    }

    /**
     * 元件编辑区第 idx 格当前是否可用（受元件容量与复制模式控制）。
     * AdvancedCodingPanel 通过这个方法决定 ghost 标记/点击是否生效。
     */
    public boolean isCellSlotEnabled(int idx) {
        if (menuHost == null) {
            return false;
        }
        var cwi = menuHost.getStorageCellWorkbenchItem();
        if (cwi != null && cellCopyMode == CopyMode.CLEAR_ON_REMOVE) {
            // getConfigInventory may return null for third-party cells.
            var inv = currentCellConfigInventory();
            return inv != null && idx < inv.size();
        }
        return cellCopyMode == CopyMode.KEEP_ON_REMOVE;
    }

    /**
     * IOptionalSlotHost 实现：
     * 1. 前 8 格用于元件升级卡槽，仅当元件实际支持对应升级数时启用。
     * 2. 后续一段索引用于谐振样板缓存区，仅在谐振过载编码器面板打开时启用。
     */
    @Override
    public boolean isSlotEnabled(int idx) {
        if (menuHost == null) {
            return false;
        }
        if (idx < CELL_UPGRADE_SLOTS) {
            var upgrades = menuHost.getCellUpgrades();
            return upgrades != null && idx < upgrades.size();
        }

        int resonatingIndex = idx - OPTIONAL_SLOT_GROUP_RESONATING_STORAGE_BASE;
        var resonatingStorage = getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE);
        return resonatingIndex >= 0
                && resonatingIndex < resonatingStorage.size()
                && menuHost.getCurrentExtendedUI() == IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING;
    }

    @Override
    public void onSlotChange(Slot slot) {
        super.onSlotChange(slot);
        if (DEBUG_QUICKMOVE_UPGRADE && isUpgradeLikeSemantic(getSlotSemantic(slot))) {
            logQuickMoveUpgrade("upgrade slot changed slot={}", describeSlot(slot));
        }
        if (slot == manualSmithingTemplateSlot
                || slot == manualSmithingBaseSlot
                || slot == manualSmithingAdditionSlot
                || slot == manualAnvilLeftSlot
                || slot == manualAnvilRightSlot
                || slot == manualStonecutterInputSlot) {
            updateManualWorkspaceResults();
        }
        updatePatternPreview(getPatternEncodingMode());
        if (menuHost != null && getSlots(WcwtSlotSemantics.WCWT_CELL_UPGRADE).contains(slot)) {
            menuHost.persistStorageCellItem();
            broadcastChanges();
        }
    }

    /**
     * 应用样板倍增器操作
     * 基于ExtendedAE的ContainerPatternModifier.modify()实现
     */
    public void applyPatternMultiplier(PatternMultiplierButton.MultiplierType type, boolean applyToEditorProcessing) {
        // 根据类型确定操作参数
        int scale;
        boolean divide;
        
        switch (type) {
            case TIMES_2:
                scale = 2;
                divide = false;
                break;
            case TIMES_3:
                scale = 3;
                divide = false;
                break;
            case TIMES_5:
                scale = 5;
                divide = false;
                break;
            case DIVIDE_2:
                scale = 2;
                divide = true;
                break;
            case DIVIDE_3:
                scale = 3;
                divide = true;
                break;
            case DIVIDE_5:
                scale = 5;
                divide = true;
                break;
            case EQUALS_1:
                restoreProcessingPatternRatio(applyToEditorProcessing);
                return;
            case SWAP:
                rotateProcessingPatternOutputs(applyToEditorProcessing);
                return;
            default:
                return;
        }
        
        // 对所有样板槽位应用倍增/除法
        modifyPatterns(scale, divide, applyToEditorProcessing);
    }
    
    /**
     * 倍增或除法样板
     * 基于ExtendedAE的实现
     */
    private void modifyPatterns(int scale, boolean divide, boolean applyToEditorProcessing) {
        if (scale <= 0) {
            return;
        }

        if (applyToEditorProcessing) {
            applyMultiplierToCurrentProcessingConfig(scale, divide);
        }

        var targetSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        for (var slot : targetSlots) {
            var stack = slot.getItem();
            var detail = PatternDetailsHelper.decodePattern(stack, getPlayer().level());

            var advView = AdvancedAePatternCompat.view(stack, getPlayer().level(), false);
            if (advView != null) {
                var input = advView.inputs().toArray(new GenericStack[0]);
                var output = advView.outputs().toArray(new GenericStack[0]);
                if (checkCanModify(input, scale, divide) && checkCanModify(output, scale, divide)) {
                    var scaledInput = new GenericStack[input.length];
                    var scaledOutput = new GenericStack[output.length];
                    modifyStacks(input, scaledInput, scale, divide);
                    modifyStacks(output, scaledOutput, scale, divide);
                    slot.set(AdvancedAePatternCompat.encode(
                            java.util.Arrays.asList(scaledInput),
                            java.util.Arrays.asList(scaledOutput),
                            advView.dirMap()));
                }
                continue;
            }
            
            // 只处理加工样板
            if (detail instanceof appeng.crafting.pattern.AEProcessingPattern process) {
                var input = process.getSparseInputs().toArray(new GenericStack[0]);
                var output = process.getOutputs().toArray(new GenericStack[0]);
                
                // 检查是否可以进行修改
                if (checkCanModify(input, scale, divide) && checkCanModify(output, scale, divide)) {
                    var modifiedInput = new GenericStack[input.length];
                    var modifiedOutput = new GenericStack[output.length];
                    
                    modifyStacks(input, modifiedInput, scale, divide);
                    modifyStacks(output, modifiedOutput, scale, divide);
                    
                    // 编码新样板
                    var newPattern = PatternDetailsHelper.encodeProcessingPattern(
                        java.util.Arrays.stream(modifiedInput).toList(),
                        java.util.Arrays.stream(modifiedOutput).toList()
                    );
                    
                    slot.set(newPattern);
                }
            }
        }
        broadcastChanges();
    }
    
    /**
     * 检查是否可以进行倍增/除法操作
     */
    private static boolean checkCanModify(GenericStack[] stacks, int scale, boolean divide) {
        if (divide) {
            // 除法：所有数量必须能被scale整除
            for (var stack : stacks) {
                if (stack != null && stack.amount() % scale != 0) {
                    return false;
                }
            }
        } else {
            // 乘法：所有数量乘以scale后不能超过最大值
            for (var stack : stacks) {
                if (stack != null) {
                    long maxAmount = 999999L * stack.what().getAmountPerUnit();
                    // Divide instead of multiply: amount * scale could wrap around for absurd amounts.
                    if (stack.amount() > maxAmount / scale) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
    
    /**
     * 修改GenericStack数组的数量
     */
    private static void modifyStacks(GenericStack[] source, GenericStack[] destination, int scale, boolean divide) {
        for (int i = 0; i < source.length; i++) {
            if (source[i] != null) {
                long newAmount = divide ? source[i].amount() / scale : source[i].amount() * scale;
                destination[i] = new GenericStack(source[i].what(), newAmount);
            }
        }
    }

    private void applyMultiplierToCurrentProcessingConfig(int scale, boolean divide) {
        if (patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }

        var inputInv = patternEncodingLogic.getEncodedInputInv();
        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        var input = copyConfigStacks(inputInv);
        var output = copyConfigStacks(outputInv);
        if (!hasAnyStack(input) || !hasAnyStack(output)) {
            return;
        }
        if (!checkCanModify(input, scale, divide) || !checkCanModify(output, scale, divide)) {
            return;
        }

        var modifiedInput = new GenericStack[input.length];
        var modifiedOutput = new GenericStack[output.length];
        modifyStacks(input, modifiedInput, scale, divide);
        modifyStacks(output, modifiedOutput, scale, divide);
        writeConfigStacks(inputInv, modifiedInput);
        writeConfigStacks(outputInv, modifiedOutput);
        updatePatternPreview(EncodingMode.PROCESSING);
    }

    private static GenericStack[] copyConfigStacks(appeng.util.ConfigInventory inventory) {
        var result = new GenericStack[inventory.size()];
        for (int i = 0; i < inventory.size(); i++) {
            var stack = inventory.getStack(i);
            result[i] = stack == null ? null : new GenericStack(stack.what(), stack.amount());
        }
        return result;
    }

    private static boolean hasAnyStack(GenericStack[] stacks) {
        for (var stack : stacks) {
            if (stack != null) {
                return true;
            }
        }
        return false;
    }

    private static void writeConfigStacks(appeng.util.ConfigInventory inventory, GenericStack[] stacks) {
        inventory.beginBatch();
        try {
            for (int i = 0; i < inventory.size(); i++) {
                inventory.setStack(i, i < stacks.length ? stacks[i] : null);
            }
        } finally {
            inventory.endBatch();
        }
    }
    
    /**
     * 复制样板：将当前选中的缓存样板复制 1 份，生成到高级编码区左侧的复制结果槽。
     */
    public void copyPattern() {
        var host = getMenuHost();
        if (host == null) {
            return;
        }
        var selectedSlot = getSelectedPatternCacheSlot();
        var copySlots = getSlots(WcwtSlotSemantics.COPY_PATTERN);
        if (selectedSlot == null || copySlots.isEmpty()) {
            logAdvanced("copy invalid selection collapsed={} selectedIndex={} copySlots={}",
                    isTerminalCollapsed(), host.getSelectedPatternIndex(), copySlots.size());
            return;
        }

        var source = selectedSlot.getItem();
        if (source.isEmpty() || PatternDetailsHelper.decodePattern(source, getPlayer().level()) == null) {
            logAdvanced("copy source invalid collapsed={} source={}",
                    isTerminalCollapsed(), source);
            if (!isTerminalCollapsed()) {
                host.clearSelection();
            }
            broadcastChanges();
            return;
        }

        if (!hasBlankPatternForEncoding()) {
            tryFillBlankPatternFromNetwork();
        }
        if (!hasBlankPatternForEncoding()) {
            logAdvanced("copy no blank pattern available after autofill");
            return;
        }

        var outputSlot = copySlots.get(0);
        var existing = outputSlot.getItem();
        var copy = source.copyWithCount(1);

        if (existing.isEmpty()) {
            consumeBlankPatternForEncoding();
            outputSlot.set(copy);
            logAdvanced("copy copied pattern into empty output slot, collapsed={}",
                    isTerminalCollapsed());
            broadcastChanges();
            return;
        }

        if (ItemStack.isSameItemSameComponents(existing, copy) && existing.getCount() < existing.getMaxStackSize()) {
            consumeBlankPatternForEncoding();
            existing.grow(1);
            outputSlot.set(existing);
            logAdvanced("copy stacked copied pattern into output slot, collapsed={}, newCount={}",
                    isTerminalCollapsed(), existing.getCount());
            broadcastChanges();
        }
    }

    /**
     * 高级编码 UI 打开时，样板缓存槽左键只记录选中状态，不再搬走原缓存样板。
     */
    public void selectPatternForAdvancedCoding(int cacheIndex) {
        var host = getMenuHost();
        var cacheSlots = getPatternCacheSlots();
        if (host == null) {
            return;
        }
        if (cacheIndex < 0 || cacheIndex >= cacheSlots.size()) {
            host.clearSelection();
            return;
        }

        var selected = cacheSlots.get(cacheIndex).getItem();
        if (selected.isEmpty() || PatternDetailsHelper.decodePattern(selected, getPlayer().level()) == null) {
            host.clearSelection();
            broadcastChanges();
            return;
        }

        host.setSelectedPatternIndex(cacheIndex);
        broadcastChanges();
    }

    public boolean trySelectPatternForAdvancedCodingFromCacheSlot(int slotIndex) {
        var cacheSlots = getPatternCacheSlots();
        if (slotIndex < 0 || slotIndex >= cacheSlots.size()) {
            return false;
        }
        selectPatternForAdvancedCoding(slotIndex);
        return true;
    }

    public void convertSelectedPatternToResonating() {
        var host = getMenuHost();
        // Resonating storage slots are disabled while their panel is closed, and a disabled slot drops writes.
        if (host == null
                || host.getCurrentExtendedUI() != IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING) {
            return;
        }
        var sourceSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        int converted = 0;
        boolean storageFull = false;
        for (var cacheSlot : sourceSlots) {
            ItemStack source = cacheSlot.getItem();
            if (source.isEmpty()) {
                continue;
            }
            ItemStack resonating = CrystalScienceCompat.encodeResonating(source);
            if (resonating.isEmpty()) {
                continue;
            }
            Slot targetSlot = findFirstEmptyResonatingStorageSlot();
            if (targetSlot == null) {
                storageFull = true;
                break;
            }
            ItemStack written = resonating.copyWithCount(1);
            targetSlot.set(written);
            if (!ItemStack.matches(targetSlot.getItem(), written)) {
                storageFull = true;
                break;
            }
            cacheSlot.remove(1);
            converted++;
        }

        if (converted == 0) {
            notifyPlayer(storageFull
                    ? "message.wcwt.rlpc.resonating_storage_full"
                    : "message.wcwt.rlpc.resonating_only_processing");
            broadcastChanges();
            return;
        }

        if (!isTerminalCollapsed()) {
            var cacheSlots = getPatternCacheSlots();
            int selectedIndex = host.getSelectedPatternIndex();
            if (selectedIndex >= 0 && selectedIndex < cacheSlots.size() && cacheSlots.get(selectedIndex).getItem().isEmpty()) {
                host.clearSelection();
            }
        }

        notifyPlayer("message.wcwt.rlpc.resonating_converted", converted);
        if (storageFull) {
            notifyPlayer("message.wcwt.rlpc.resonating_storage_full");
        }
        broadcastChanges();
    }

    public void convertSelectedPatternToOverload(int[] inputIdOnlySlots, int[] outputIdOnlySlots) {
        var host = getMenuHost();
        var selectedSlot = getSelectedPatternCacheSlot();
        if (host == null || selectedSlot == null) {
            notifyPlayer("message.wcwt.rlpc.no_selected_pattern");
            return;
        }

        ItemStack source = selectedSlot.getItem();
        if (source.isEmpty()) {
            host.clearSelection();
            broadcastChanges();
            return;
        }

        boolean sourceWasOverload = LightningTechOverloadCompat.isOverloadPattern(source);
        ItemStack overload = LightningTechOverloadCompat.convertToOverload(
                source,
                getPlayer().level(),
                getPlayer().registryAccess(),
                inputIdOnlySlots,
                outputIdOnlySlots);
        if (overload.isEmpty()) {
            notifyPlayer("message.wcwt.rlpc.overload_unsupported");
            return;
        }

        selectedSlot.set(overload);
        if (!sourceWasOverload) {
            notifyPlayer("message.wcwt.rlpc.overload_converted");
        }
        broadcastChanges();
    }

    /**
     * 收到客户端方向变更包后调用：
     *   1. 解码当前选中的缓存样板（普通加工 / AAE 高级加工 都可）；
     *   2. 把 (key,dir) 合并进 directionMap；
     *   3. 通过 AdvPatternDetailsEncoder 重新编码出 AdvProcessingPattern，写回原缓存槽。
     * 仅在装载 advanced_ae 模组时才生效；否则忽略（避免 NoClassDefFoundError）。
     */
    public void updateCopyPatternDirection(AEKey key, @Nullable Direction dir) {
        if (!AdvancedAePatternCompat.available()) {
            logAdvanced("direction advanced_ae not loaded");
            return;
        }
        var host = getMenuHost();
        if (host == null) {
            logAdvanced("direction host is null");
            return;
        }
        var slot = getSelectedPatternCacheSlot();
        if (slot == null) {
            logAdvanced("direction invalid selection collapsed={} selectedIndex={}",
                    isTerminalCollapsed(), host.getSelectedPatternIndex());
            return;
        }

        var stack = slot.getItem();
        if (stack.isEmpty()) {
            logAdvanced("direction selected slot empty collapsed={}", isTerminalCollapsed());
            if (!isTerminalCollapsed()) {
                host.clearSelection();
            }
            broadcastChanges();
            return;
        }

        var advView = AdvancedAePatternCompat.view(stack, getPlayer().level(), true);
        ItemStack newStack = ItemStack.EMPTY;
        if (advView != null) {
            advView.dirMap().put(key, dir);
            newStack = AdvancedAePatternCompat.encode(advView.inputs(), advView.outputs(), advView.dirMap());
        }
        if (newStack != null && !newStack.isEmpty()) {
            slot.set(newStack);
            logAdvanced("direction updated collapsed={} key={} dir={} old={} new={}",
                    isTerminalCollapsed(), key, dir, stack, newStack);
            broadcastChanges();
        } else {
            logAdvanced("direction applyDirection returned null/empty collapsed={} key={} dir={} stack={}",
                    isTerminalCollapsed(), key, dir, stack);
        }
    }

    /**
     * 批量替换样板中的输入/输出。左侧 ghost 为空时不执行；右侧 ghost 为空表示删除匹配项。
     */
    public void replaceInPatterns(@Nullable AEKey replaceWhat, @Nullable AEKey replaceWith) {
        if (replaceWhat == null) {
            return;
        }
        
        var targetSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        for (var slot : targetSlots) {
            var stack = slot.getItem();
            var detail = PatternDetailsHelper.decodePattern(stack, getPlayer().level());
            if (detail == null) {
                continue;
            }

            var advView = AdvancedAePatternCompat.view(stack, getPlayer().level(), false);
            if (advView != null) {
                var replacedInputs = replaceInStacks(advView.inputs(), replaceWhat, replaceWith);
                var replacedOutputs = replaceInStacks(advView.outputs(), replaceWhat, replaceWith);
                if (advView.dirMap().containsKey(replaceWhat)) {
                    var dir = advView.dirMap().remove(replaceWhat);
                    if (replaceWith != null) {
                        advView.dirMap().put(replaceWith, dir);
                    }
                }
                slot.set(AdvancedAePatternCompat.encode(replacedInputs, replacedOutputs, advView.dirMap()));
                continue;
            }

            if (detail instanceof appeng.crafting.pattern.AEProcessingPattern process) {
                var newPattern = replaceProcessingPattern(process, replaceWhat, replaceWith);
                if (!newPattern.isEmpty()) {
                    slot.set(newPattern);
                }
            } else if (detail instanceof appeng.crafting.pattern.AECraftingPattern craft) {
                var newPattern = replaceCraftingPattern(craft, replaceWhat, replaceWith);
                if (!newPattern.isEmpty()) {
                    slot.set(newPattern);
                }
            }
        }
        broadcastChanges();
    }

    public void handlePatternMode(int mode, boolean value) {
        switch (mode) {
            case PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS,
                    PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS -> changePatternCacheSubstitutionMode(mode, value);
            case PatternModePacket.MODE_MANUAL_ITEM_SUBSTITUTION -> setManualCraftingItemSubstitution(value);
            case PatternModePacket.MODE_MANUAL_FLUID_SUBSTITUTION -> setManualCraftingFluidSubstitution(value);
            default -> {
            }
        }
    }

    private void changePatternCacheSubstitutionMode(int mode, boolean value) {
        var targetSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        for (var slot : targetSlots) {
            var stack = slot.getItem();
            var detail = PatternDetailsHelper.decodePattern(stack, getPlayer().level());
            if (detail instanceof appeng.crafting.pattern.AECraftingPattern craft) {
                var input = craft.getSparseInputs().toArray(new GenericStack[0]);
                var output = craft.getPrimaryOutput();
                try {
                    var newPattern = PatternDetailsHelper.encodeCraftingPattern(
                            getCraftingRecipe(craft),
                            itemize(java.util.Arrays.stream(input).toList()),
                            itemize(output),
                            mode == PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS ? value : craft.canSubstitute(),
                            mode == PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS
                                    ? value
                                    : craft.canSubstituteFluids());
                    slot.set(newPattern);
                } catch (Exception ignored) {
                }
            }
        }
        broadcastChanges();
    }

    private void restoreProcessingPatternRatio(boolean applyToEditorProcessing) {
        if (applyToEditorProcessing) {
            restoreCurrentProcessingPatternRatio();
        }

        var targetSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        for (var slot : targetSlots) {
            var stack = slot.getItem();
            var detail = PatternDetailsHelper.decodePattern(stack, getPlayer().level());

            var advView = AdvancedAePatternCompat.view(stack, getPlayer().level(), false);
            if (advView != null) {
                long gcd = computeSharedGcd(advView.inputs(), advView.outputs());
                if (gcd > 1L) {
                    slot.set(AdvancedAePatternCompat.encode(
                            divideStacks(advView.inputs(), gcd),
                            divideStacks(advView.outputs(), gcd),
                            advView.dirMap()));
                }
                continue;
            }

            if (detail instanceof appeng.crafting.pattern.AEProcessingPattern process) {
                long gcd = computeSharedGcd(process.getSparseInputs(), process.getSparseOutputs());
                if (gcd <= 1L) {
                    continue;
                }
                slot.set(PatternDetailsHelper.encodeProcessingPattern(
                        divideStacks(process.getSparseInputs(), gcd),
                        divideStacks(process.getSparseOutputs(), gcd)));
            }
        }
        broadcastChanges();
    }

    private void restoreCurrentProcessingPatternRatio() {
        if (patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }

        var inputInv = patternEncodingLogic.getEncodedInputInv();
        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        var input = java.util.Arrays.stream(copyConfigStacks(inputInv))
                .filter(Objects::nonNull)
                .toList();
        var output = java.util.Arrays.stream(copyConfigStacks(outputInv))
                .filter(Objects::nonNull)
                .toList();
        if (input.isEmpty() || output.isEmpty()) {
            return;
        }

        long gcd = computeSharedGcd(input, output);
        if (gcd <= 1L) {
            return;
        }

        writeConfigStacks(inputInv, densifyStacks(divideStacks(input, gcd), inputInv.size()));
        writeConfigStacks(outputInv, densifyStacks(divideStacks(output, gcd), outputInv.size()));
        updatePatternPreview(EncodingMode.PROCESSING);
    }

    private static long computeSharedGcd(List<GenericStack> inputs, List<GenericStack> outputs) {
        long gcd = 0L;
        gcd = updateGcd(gcd, inputs);
        gcd = updateGcd(gcd, outputs);
        return gcd;
    }

    private static long updateGcd(long currentGcd, List<GenericStack> stacks) {
        long gcd = currentGcd;
        for (var stack : stacks) {
            if (stack == null || stack.amount() <= 0L) {
                continue;
            }
            gcd = gcd == 0L ? stack.amount() : gcd(gcd, stack.amount());
            if (gcd == 1L) {
                return 1L;
            }
        }
        return gcd;
    }

    private static long gcd(long a, long b) {
        long left = Math.abs(a);
        long right = Math.abs(b);
        while (right != 0L) {
            long temp = left % right;
            left = right;
            right = temp;
        }
        return left;
    }

    private static List<GenericStack> divideStacks(List<GenericStack> stacks, long divisor) {
        return stacks.stream()
                .map(stack -> stack == null ? null : new GenericStack(stack.what(), stack.amount() / divisor))
                .toList();
    }

    private void rotateProcessingPatternOutputs(boolean applyToEditorProcessing) {
        if (applyToEditorProcessing) {
            rotateCurrentProcessingPatternOutputs();
        }

        var targetSlots = isTerminalCollapsed()
                ? (encodedPatternSlot != null ? List.<Slot>of(encodedPatternSlot) : List.<Slot>of())
                : getPatternCacheSlots();
        for (var slot : targetSlots) {
            var stack = slot.getItem();
            var detail = PatternDetailsHelper.decodePattern(stack, getPlayer().level());

            var advView = AdvancedAePatternCompat.view(stack, getPlayer().level(), false);
            if (advView != null) {
                slot.set(AdvancedAePatternCompat.encode(
                        advView.inputs(),
                        java.util.Arrays.stream(rotateOutputs(advView.outputs().toArray(new GenericStack[0]))).toList(),
                        advView.dirMap()));
                continue;
            }

            if (detail instanceof appeng.crafting.pattern.AEProcessingPattern process) {
                slot.set(PatternDetailsHelper.encodeProcessingPattern(
                        process.getSparseInputs(),
                        java.util.Arrays.stream(rotateOutputs(process.getSparseOutputs().toArray(new GenericStack[0]))).toList()));
            }
        }
        broadcastChanges();
    }

    private void rotateCurrentProcessingPatternOutputs() {
        if (patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }

        var outputInv = patternEncodingLogic.getEncodedOutputInv();
        var output = copyConfigStacks(outputInv);
        if (!hasAtLeastTwoStacks(output)) {
            return;
        }

        writeConfigStacks(outputInv, rotateOutputs(output));
        updatePatternPreview(EncodingMode.PROCESSING);
    }

    private static boolean hasAtLeastTwoStacks(GenericStack[] stacks) {
        int count = 0;
        for (var stack : stacks) {
            if (stack != null && ++count >= 2) {
                return true;
            }
        }
        return false;
    }

    private static GenericStack[] densifyStacks(List<GenericStack> sparse, int size) {
        var dense = new GenericStack[size];
        for (int i = 0; i < sparse.size() && i < size; i++) {
            var stack = sparse.get(i);
            dense[i] = stack == null ? null : new GenericStack(stack.what(), stack.amount());
        }
        return dense;
    }

    private static GenericStack[] rotateOutputs(GenericStack[] outputs) {
        int nonEmptyCount = 0;
        for (var output : outputs) {
            if (output != null) {
                nonEmptyCount++;
            }
        }
        if (nonEmptyCount < 2) {
            return outputs;
        }

        var rotated = java.util.Arrays.copyOf(outputs, outputs.length);
        for (int i = 0; i < outputs.length; i++) {
            if (outputs[i] == null) {
                continue;
            }
            for (int j = 1; j < outputs.length; j++) {
                var next = outputs[(i + j) % outputs.length];
                if (next != null) {
                    rotated[i] = new GenericStack(next.what(), next.amount());
                    break;
                }
            }
        }
        return rotated;
    }

    private java.util.List<Slot> getPatternCacheSlots() {
        return getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
    }

    @Nullable
    private Slot getSelectedPatternCacheSlot() {
        if (isTerminalCollapsed()) {
            return encodedPatternSlot;
        }
        var host = getMenuHost();
        var cacheSlots = getPatternCacheSlots();
        if (host == null) {
            return null;
        }
        int selectedIndex = host.getSelectedPatternIndex();
        if (selectedIndex < 0 || selectedIndex >= cacheSlots.size()) {
            return null;
        }
        return cacheSlots.get(selectedIndex);
    }

    @Nullable
    private Slot findFirstEmptyResonatingStorageSlot() {
        for (var slot : getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE)) {
            if (!slot.hasItem()) {
                return slot;
            }
        }
        return null;
    }

    private void notifyPlayer(String translationKey, Object... args) {
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable(translationKey, args));
        }
    }

    private ItemStack replaceProcessingPattern(appeng.crafting.pattern.AEProcessingPattern process,
                                               AEKey replaceWhat, @Nullable AEKey replaceWith) {
        var replacedInput = replaceInStacks(process.getSparseInputs(), replaceWhat, replaceWith);
        var replacedOutput = replaceInStacks(process.getSparseOutputs(), replaceWhat, replaceWith);
        try {
            return PatternDetailsHelper.encodeProcessingPattern(replacedInput, replacedOutput);
        } catch (Exception ignored) {
            return ItemStack.EMPTY;
        }
    }

    private ItemStack replaceCraftingPattern(appeng.crafting.pattern.AECraftingPattern craft,
                                             AEKey replaceWhat, @Nullable AEKey replaceWith) {
        if (!(replaceWhat instanceof AEItemKey) || (replaceWith != null && !(replaceWith instanceof AEItemKey))) {
            return ItemStack.EMPTY;
        }
        var recipe = getCraftingRecipe(craft);
        if (recipe == null) {
            return ItemStack.EMPTY;
        }

        var replacedInput = itemize(replaceInStacks(craft.getSparseInputs(), replaceWhat, replaceWith));
        var output = craft.getPrimaryOutput();
        if (output == null || !(output.what() instanceof AEItemKey outputKey)) {
            return ItemStack.EMPTY;
        }

        try {
            var newPattern = PatternDetailsHelper.encodeCraftingPattern(
                    recipe,
                    replacedInput,
                    outputKey.toStack((int) output.amount()),
                    craft.canSubstitute(),
                    craft.canSubstituteFluids());
            new appeng.crafting.pattern.AECraftingPattern(AEItemKey.of(newPattern), getPlayer().level());
            return newPattern;
        } catch (Exception ignored) {
            return ItemStack.EMPTY;
        }
    }
    
    // ─── 元件工作台操作 ─────────────────────────────────────────────

    /** 获取当前放入元件槽的 ItemStack（可能为 AIR）。 */
    private ItemStack getStorageCellItem() {
        if (menuHost != null) {
            return menuHost.getStorageCellItem();
        }
        var slots = getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL);
        return slots.isEmpty() ? ItemStack.EMPTY : slots.get(0).getItem();
    }

    /**
     * 分区存储：把当前 Cell 里已存储的物品种类填入 Cell 的 filter config（类比 AE2 Cell Workbench 的 partition 按钮）。
     */
    public void partitionCell() {
        var cellStack = getStorageCellItem();
        if (cellStack.isEmpty() || !(cellStack.getItem() instanceof ICellWorkbenchItem cwi)) return;

        var configInv = menuHost != null ? menuHost.getConfig() : cwi.getConfigInventory(cellStack);
        if (configInv == null) return;

        var cellInv = StorageCells.getCellInventory(cellStack, null);
        if (cellInv == null) {
            configInv.clear();
        } else {
            int slot = 0;
            for (var entry : cellInv.getAvailableStacks()) {
                if (slot >= configInv.size()) break;
                configInv.setStack(slot++, new GenericStack(entry.getKey(), 0));
            }
            // 清除剩余 config 槽
            while (slot < configInv.size()) {
                configInv.setStack(slot++, null);
            }
        }

        // 把更改写回元件 Item（ICellWorkbenchItem.getConfigInventory 通常直接操作 DataComponent）
        if (menuHost != null) {
            menuHost.persistStorageCellItem();
        }
        broadcastChanges();
    }

    /**
     * 清除元件 filter config。
     */
    public void clearCellConfig() {
        var configInv = menuHost != null ? menuHost.getConfig() : null;
        if (configInv != null) {
            configInv.clear();
        }
        if (menuHost != null) {
            menuHost.persistStorageCellItem();
        }
        broadcastChanges();
    }

    /**
     * 设置（或清除）当前 Cell 的 config 槽中第 {@code idx} 格的过滤模板。
     * <ul>
     *   <li>{@code key == null} → 清除该格</li>
     *   <li>否则 → 写入 {@code new GenericStack(key, 0)}（数量 0 表示纯过滤模板）</li>
     * </ul>
     */
    public void setCellConfigSlot(int idx, @Nullable AEKey key) {
        var actualConfig = menuHost != null ? menuHost.getActualCellConfig() : null;
        if (actualConfig == null || idx < 0 || idx >= actualConfig.size()) return;
        if (key == null) {
            actualConfig.setStack(idx, null);
        } else if (actualConfig.isAllowedIn(idx, key)) {
            actualConfig.setStack(idx, new GenericStack(key, 0));
        } else {
            return;
        }
        if (menuHost != null) {
            menuHost.syncCellConfigMirrorFromActual();
            menuHost.persistStorageCellItem();
        }
        broadcastChanges();
    }

    /**
     * 切换复制模式：CLEAR_ON_REMOVE ↔ KEEP_ON_REMOVE，并通过 GuiSync 同步给客户端。
     */
    public void toggleCellCopyMode() {
        cellCopyMode = (cellCopyMode == CopyMode.CLEAR_ON_REMOVE)
                ? CopyMode.KEEP_ON_REMOVE
                : CopyMode.CLEAR_ON_REMOVE;
        if (menuHost != null) {
            menuHost.setCellCopyMode(cellCopyMode);
        }
        broadcastChanges();
    }

    public void cycleCellCompressionCutoff(boolean towardMoreCompressed) {
        var cellStack = getStorageCellItem();
        if (cellStack.isEmpty()) {
            return;
        }
        if (WcwtMegaCellsCompat.switchCompressionCutoff(cellStack, towardMoreCompressed)) {
            if (menuHost != null) {
                menuHost.persistStorageCellItem();
            }
            broadcastChanges();
        }
    }

    private static List<GenericStack> replaceInStacks(List<GenericStack> source,
                                                      AEKey replaceWhat,
                                                      @Nullable AEKey replaceWith) {
        return source.stream()
                .map(stack -> replaceStack(stack, replaceWhat, replaceWith))
                .toList();
    }

    @Nullable
    private static GenericStack replaceStack(@Nullable GenericStack source,
                                             AEKey replaceWhat,
                                             @Nullable AEKey replaceWith) {
        if (source == null) {
            return null;
        }
        if (!source.what().equals(replaceWhat)) {
            return new GenericStack(source.what(), source.amount());
        }
        return replaceWith == null ? null : new GenericStack(replaceWith, source.amount());
    }

    private static ItemStack[] itemize(List<GenericStack> stacks) {
        var items = new ItemStack[stacks.size()];
        for (int i = 0; i < stacks.size(); i++) {
            items[i] = itemize(stacks.get(i));
        }
        return items;
    }

    private static ItemStack itemize(@Nullable GenericStack stack) {
        if (stack != null && stack.what() instanceof AEItemKey itemKey) {
            return itemKey.toStack((int) stack.amount());
        }
        return ItemStack.EMPTY;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static RecipeHolder<CraftingRecipe> getCraftingRecipe(appeng.crafting.pattern.AECraftingPattern craft) {
        var value = WcwtReflect
                .findDeclaredField(appeng.crafting.pattern.AECraftingPattern.class, "recipeHolder")
                .flatMap(field -> WcwtReflect.readField(craft, field))
                .orElse(null);
        return value instanceof RecipeHolder<?> holder
                ? (RecipeHolder<CraftingRecipe>) holder
                : null;
    }

    private static void setCraftingTermCurrentRecipe(CraftingTermMenu menu,
                                                     @Nullable RecipeHolder<CraftingRecipe> recipe) {
        WcwtReflect.findDeclaredField(CraftingTermMenu.class, "currentRecipe")
                .ifPresent(field -> WcwtReflect.writeField(menu, field, recipe));
    }

    private static void setSmithingMenuSelectedRecipe(SmithingMenu menu,
                                                      @Nullable RecipeHolder<SmithingRecipe> recipe) {
        WcwtReflect.findDeclaredField(SmithingMenu.class, "selectedRecipe")
                .ifPresent(field -> WcwtReflect.writeField(menu, field, recipe));
    }
}
