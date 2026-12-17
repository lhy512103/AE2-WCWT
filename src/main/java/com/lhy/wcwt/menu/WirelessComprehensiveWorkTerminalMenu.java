package com.lhy.wcwt.menu;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.api.config.CopyMode;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.StorageHelper;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.core.definitions.AEItems;
import appeng.helpers.InventoryAction;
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
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.CompatErrors;
import com.lhy.wcwt.compat.AdvancedAePatternCompat;
import com.lhy.wcwt.compat.CosmeticArmorReworkedBridge;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.compat.ExtendedAePlusPatternMetadata;
import com.lhy.wcwt.compat.CrystalScienceCompat;
import com.lhy.wcwt.compat.LightningTechOverloadCompat;
import com.lhy.wcwt.compat.WcwtMegaCellsCompat;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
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
import com.lhy.wcwt.pattern.EncodedPatternEdits;
import com.lhy.wcwt.pattern.PatternMultiplier;
import com.lhy.wcwt.pattern.ProcessingStacks;
import com.lhy.wcwt.util.PatternUploadMetadata;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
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
    private static final int PATTERN_PROVIDER_SYNC_INTERVAL_TICKS = 20;
    private static final long PATTERN_PROVIDER_SYNC_SUBSCRIPTION_TICKS = 100L;
    private static final long INVENTORY_SYNC_INTERVAL_TICKS =
            Math.max(1L, Long.getLong("wcwt.inventorySyncIntervalTicks", 1L));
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
    private final TerminalNetwork network;
    /** Null until AE2's part of the menu is set up, which already reports changed slots. */
    private final ManualWorkspaces workspaces;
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
    private boolean syncedTerminalCollapsed = true;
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
    private final com.lhy.wcwt.drive.DriveSession driveSession = new com.lhy.wcwt.drive.DriveSession();
    private int patternProviderSyncCooldown;
    private long patternProviderSyncSubscriptionUntilTick;
    private long lastPatternProviderRequestTick = Long.MIN_VALUE;
    private long lastInventorySyncTick = Long.MIN_VALUE;
    private final NetworkPatternProviders patternProviders = new NetworkPatternProviders(
            this::getMenuGrid, () -> getPlayer().level().getGameTime());
    private final WcwtPatternUploadTargets uploadTargets = new WcwtPatternUploadTargets(
            this::getMenuGrid, this::getPlayer, patternProviders, this::returnBlankPatternFromMatrixUpload);
    private final PatternProviderListSync patternProviderList = new PatternProviderListSync();
    /** Set by management actions; the next {@code broadcastChanges} pushes one list for all of them. */
    private boolean pendingProviderListRefresh;
    /** Client: the providers as the server last described them, whether or not a screen shows them. */
    private List<PatternProviderListPacket.Entry> clientPatternProviders = List.of();
    /** Client: the search text of an update that no screen has shown yet. */
    @Nullable
    private String unseenProviderSearchText;
    @Nullable
    private String pendingProviderListSearchText;
    private boolean initializingMenu = true;

    public WirelessComprehensiveWorkTerminalMenu(int id, Inventory ip, WirelessComprehensiveWorkTerminalMenuHost host) {
        super(com.lhy.wcwt.init.ModMenus.WCWT_MENU_TYPE, id, ip, host, false);
        this.menuHost = host;
        this.network = new TerminalNetwork(getPlayer(), storage, energySource, this::getActionSource,
                this::getViewCells);
        this.patternEncodingLogic = host.getLogic();
        this.syncedPatternSubstitution = patternEncodingLogic != null && patternEncodingLogic.isSubstitution();
        this.syncedPatternFluidSubstitution = patternEncodingLogic != null && patternEncodingLogic.isFluidSubstitution();
        this.processingMaterialsMerge = host.isProcessingMaterialsMerge();
        // 注意：不要在这里 new ToolboxMenu(this)！
        // 父类 MEStorageMenu 的构造器已经 new ToolboxMenu(this) 并添加了 9 个 TOOLBOX 槽，
        // 若在此重复创建则共有 18 个槽，界面会显示"两重"效果。

        addPlayerEquipmentSlots(ip);
        addCosmeticArmorSlots(ip);
        
        addCuriosSlots(ip);
        workspaces = new ManualWorkspaces(this, host, network);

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
                return workspaces.mode().ordinal();
            }

            @Override
            public void set(int value) {
                workspaces.setMode(ManualWorkspaceMode.fromOrdinal(value));
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return workspaces.crafting.substitutesItems() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                workspaces.crafting.setSubstituteItems(value != 0);
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return workspaces.crafting.substitutesFluids() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                workspaces.crafting.setSubstituteFluids(value != 0);
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return workspaces.anvil.cost();
            }

            @Override
            public void set(int value) {
                workspaces.anvil.setSyncedCost(value);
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
                return workspaces.stonecutter.selectedIndex();
            }

            @Override
            public void set(int value) {
                workspaces.stonecutter.setSyncedIndex(value);
            }
        });
        registerClientAction(TOP_ACTION, TopActionPacket.Action.class, this::handleTopAction);
        registerClientAction(ACTION_CLEAR_MANUAL_TO_PLAYER, workspaces::moveIngredientsToPlayer);

        // 创建玩家物品栏槽位
        this.createPlayerInventorySlots(ip);
        syncedTerminalCollapsed = menuHost.isTerminalCollapsed();
        workspaces.activateSlots();
        workspaces.updateResult();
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
            return inventoryOf(patternProviders::byId);
        }

        @Nullable
        private InternalInventory inventoryOf(java.util.function.LongFunction<PatternContainer> lookup) {
            if (providerId <= 0 || providerSlot < 0 || isClientSide()) {
                return null;
            }
            var provider = lookup.apply(providerId);
            if (provider == null) {
                return null;
            }
            var inv = provider.getTerminalPatternInventory();
            return inv != null && providerSlot < inv.size() ? inv : null;
        }

        @Override
        public ItemStack getItem() {
            var inv = inventoryOf(patternProviders::byIdForDisplay);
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
                    && (isClientSide() || resolveInventory() != null);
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

    public WirelessComprehensiveWorkTerminalMenuHost getMenuHost() {
        return menuHost;
    }

    public void rememberManualCraftingAlternatives(List<RequestedIngredient> requestedIngredients) {
        workspaces.crafting.rememberAlternatives(requestedIngredients);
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
        return workspaces.mode();
    }

    public void setManualWorkspaceMode(@Nullable ManualWorkspaceMode mode) {
        workspaces.setMode(mode == null ? ManualWorkspaceMode.CRAFTING : mode);
        if (!isClientSide()) {
            broadcastChanges();
        }
    }

    public String getManualAnvilName() {
        return workspaces.anvil.name();
    }

    public boolean setManualAnvilName(String name) {
        if (!workspaces.anvil.setName(name)) {
            return false;
        }
        menuHost.setManualAnvilName(workspaces.anvil.name());
        workspaces.anvil.updateResult();
        broadcastChanges();
        return true;
    }

    public int getManualAnvilCost() {
        return workspaces.anvil.cost();
    }

    @Override
    public void doAction(ServerPlayer player, InventoryAction action, int slot, long id) {
        if (!workspaces.craft(player, action, slot)) {
            super.doAction(player, action, slot, id);
        }
    }

    @Override
    public boolean hasIngredient(net.minecraft.world.item.crafting.Ingredient ingredient,
                                 it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<Object> reservedAmounts) {
        if (getManualWorkspaceMode() == ManualWorkspaceMode.CRAFTING) {
            return super.hasIngredient(ingredient, reservedAmounts);
        }
        for (var slot : workspaces.ingredientSlots()) {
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
        super.slotsChanged(inventory);
        if (workspaces != null) {
            workspaces.updateResult();
            updatePatternPreview(getPatternEncodingMode());
        }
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
        return workspaces.stonecutter.recipes();
    }

    @Nullable
    public ResourceLocation getManualStonecutterRecipeId() {
        return workspaces.stonecutter.recipeId();
    }

    public void setManualStonecutterRecipeId(@Nullable ResourceLocation recipeId) {
        workspaces.stonecutter.selectRecipe(recipeId);
        if (!isClientSide()) {
            broadcastChanges();
        }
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

    /** Makes the next product the primary one, like AE2's terminal. */
    public void cycleProcessingOutput() {
        if (!isClientSide()) {
            editProcessingConfig(ProcessingStacks::withRotatedOutputs);
            broadcastChanges();
        }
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
        return workspaces.crafting.substitutesItems();
    }

    public void setManualCraftingItemSubstitution(boolean substitute) {
        if (workspaces.crafting.substitutesItems() != substitute) {
            workspaces.crafting.setSubstituteItems(substitute);
            menuHost.setManualCraftingItemSubstitution(substitute);
            broadcastChanges();
        }
    }

    public boolean isManualCraftingFluidSubstitution() {
        return workspaces.crafting.substitutesFluids();
    }

    public void setManualCraftingFluidSubstitution(boolean substitute) {
        if (workspaces.crafting.substitutesFluids() != substitute) {
            workspaces.crafting.setSubstituteFluids(substitute);
            menuHost.setManualCraftingFluidSubstitution(substitute);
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
                mergeProcessingInputsIfEnabled();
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
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            if (menuHost != null) {
                menuHost.refreshMenuSyncState();
            }
            mergeProcessingInputsIfEnabled();
            syncPatternProviders(serverPlayer);
            if (menuHost != null) {
                driveSession.tick(serverPlayer, getMenuGrid(), isDrivePanelOpen());
            }
        }
        if (shouldRunInventorySync()) {
            super.broadcastChanges();
        }
    }

    private void mergeProcessingInputsIfEnabled() {
        if (wcwtMergeProcessingGuard || !processingMaterialsMerge || patternEncodingLogic == null
                || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }
        wcwtMergeProcessingGuard = true;
        try {
            mergeProcessingPatternInputs();
        } finally {
            wcwtMergeProcessingGuard = false;
        }
    }

    private void syncPatternProviders(ServerPlayer player) {
        if (pendingProviderListRefresh) {
            pendingProviderListRefresh = false;
            sendPatternProviderChanges(player, pendingProviderListSearchText, true);
            patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        }
        if (!shouldSyncPatternProviders(player)) {
            patternProviderSyncCooldown = 0;
        } else if (patternProviderSyncCooldown > 0) {
            patternProviderSyncCooldown--;
        } else {
            sendPatternProviderChanges(player, "", false);
            patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        }
    }

    private boolean isDrivePanelOpen() {
        return menuHost != null && menuHost.getCurrentExtendedUI() == IExtendedUIHost.ExtendedUIType.DRIVE;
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
            if (onlyWhenChanged) {
                sendPatternProviderChanges(player, searchText, false);
            } else {
                sendPatternProviders(player, searchText);
            }
            patternProviderSyncCooldown = PATTERN_PROVIDER_SYNC_INTERVAL_TICKS;
        }
    }

    /** Sends the whole provider list together with the answer to a search text. */
    public void sendPatternProviders(ServerPlayer player, @Nullable String searchText) {
        patternProviderList.reset();
        sendPatternProviderChanges(player, searchText, true);
    }

    /** @param always whether the search text has to reach the client even if no provider changed */
    private void sendPatternProviderChanges(ServerPlayer player, @Nullable String searchText, boolean always) {
        var changes = patternProviderList.update(patternProviders);
        if (changes == null) {
            if (!always) {
                return;
            }
            changes = PatternProviderListPacket.unchanged();
        }
        PacketDistributor.sendToPlayer(player, changes.withSearchText(searchText == null ? "" : searchText.trim()));
    }

    public void receivePatternProviders(PatternProviderListPacket packet) {
        clientPatternProviders = packet.applyTo(clientPatternProviders);
        unseenProviderSearchText = packet.resolvedSearchText();
    }

    public List<PatternProviderListPacket.Entry> getClientPatternProviders() {
        return clientPatternProviders;
    }

    /** Returns the search text of the last provider update once, then null until the next one. */
    @Nullable
    public String takeProviderUpdate() {
        var searchText = unseenProviderSearchText;
        unseenProviderSearchText = null;
        return searchText;
    }

    /** Visible pattern providers in terminal order, scanned at most once per server tick. */
    public List<PatternContainer> getPatternProviders() {
        return patternProviders.sorted();
    }

    @Nullable
    public PatternContainer findPatternProvider(long providerId) {
        return patternProviders.byId(providerId);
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

        ItemStack blanks = AEItems.BLANK_PATTERN.stack(count);
        boolean usesSlot = blankPatternSlot != null && blankPatternSlot.mayPlace(blanks);
        int fitsInSlot = usesSlot
                ? Math.max(0, blankPatternSlot.getMaxStackSize(blanks) - blankPatternSlot.getItem().getCount()) : 0;
        var blankKey = AEItemKey.of(AEItems.BLANK_PATTERN.asItem());
        int forNetwork = count - fitsInSlot;
        // All or nothing: if only a part were returned, the caller would keep the encoded pattern as well.
        if (forNetwork > 0 && (storage == null || energySource == null
                || StorageHelper.poweredInsert(energySource, storage, blankKey, forNetwork, getActionSource(),
                Actionable.SIMULATE) < forNetwork)) {
            return false;
        }
        if (usesSlot) {
            blanks = blankPatternSlot.safeInsert(blanks);
        }
        if (!blanks.isEmpty()) {
            StorageHelper.poweredInsert(energySource, storage, blankKey, blanks.getCount(), getActionSource());
        }
        return true;
    }

    /** Server: one drive panel action; the session validates drive and slot against this grid. */
    public void handleDriveAction(ServerPlayer player, com.lhy.wcwt.network.DriveActionPacket packet) {
        if (!isDrivePanelOpen()) {
            return;
        }
        driveSession.handle(player, this, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: batch-import JEI/EMI bookmarks into the currently selected drive cell's config inventory. */
    public void handleDriveImportBookmarks(ServerPlayer player,
                                           com.lhy.wcwt.network.DriveImportBookmarksPacket packet) {
        if (!isDrivePanelOpen()) {
            return;
        }
        driveSession.importBookmarks(player, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: records the client's currently visible/filtered drive order for Shift-click cell insertion. */
    public void handleDriveVisibleOrder(com.lhy.wcwt.network.DriveVisibleOrderPacket packet) {
        if (!isDrivePanelOpen()) {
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
        } catch (Exception | LinkageError e) {
            CompatErrors.report("encode a " + mode.name().toLowerCase(java.util.Locale.ROOT) + " pattern", e);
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
                // encode half done, so it ends as a plain "not uploaded" encode.
                CompatErrors.report("upload an encoded pattern", e);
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
        sendPatternProviderChanges(serverPlayer, resolvedProviderSearchText, true);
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
                return;
            }

            AEItemKey blankKey = AEItemKey.of(AEItems.BLANK_PATTERN.asItem());
            long extracted = StorageHelper.poweredExtraction(energySource, storage, blankKey, space, getActionSource());
            if (extracted <= 0) {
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
                network.giveBack(blankKey, extracted);
                return;
            }

            long leftover = extracted - toInsert;
            if (leftover > 0) {
                network.giveBack(blankKey, leftover);
            }
            if (initializingMenu) {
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
    void forceInventorySyncOnNextBroadcast() {
        lastInventorySyncTick = Long.MIN_VALUE;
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
            case CLEAR_MANUAL_WORKSPACE -> workspaces.moveIngredientsToNetwork(workspaces.mode());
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
        workspaces.moveIngredientsToNetwork(workspaces.mode());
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
        workspaces.moveIngredientsToPlayer();
    }

    public boolean moveManualWorkspaceToNetwork(ManualWorkspaceMode mode) {
        return workspaces.moveIngredientsToNetwork(mode);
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

    private boolean isUpgradeLikeSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
        return semantic == SlotSemantics.UPGRADE
                || semantic == SlotSemantics.VIEW_CELL
                || semantic == AE2wtlibSlotSemantics.SINGULARITY
                || semantic == WcwtSlotSemantics.WCWT_CELL_UPGRADE;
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
        boolean merge = mode == EncodingMode.PROCESSING && processingMaterialsMerge;
        writeConfigStacks(patternEncodingLogic.getEncodedInputInv(),
                (merge ? mergeDenseProcessingInputsFromSparseList(inputs) : inputs).toArray(new GenericStack[0]));
        writeConfigStacks(patternEncodingLogic.getEncodedOutputInv(), outputs.toArray(new GenericStack[0]));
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
        if (slotIndex >= 0 && slotIndex < slots.size()) {
            Slot sourceSlot = slots.get(slotIndex);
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
            if (workspaces.isResult(sourceSlot)) {
                return workspaces.quickMoveResult(player, sourceSlot);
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

                if (fromPlayerInventory && isDrivePanelOpen()) {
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

    /**
     * Moves a whole crafted result into the player inventory, or nothing at all. Workspace results consume
     * their inputs as one unit, so a partial insert would either lose the remainder or skip the consumption.
     */
    boolean moveWholeStackToPlayerInventory(ItemStack stack) {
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

    public boolean isManualWorkspaceResultSlot(@Nullable Slot slot) {
        return workspaces.isResult(slot);
    }

    Slot addWorkspaceSlot(Slot slot, appeng.menu.SlotSemantic semantic) {
        return addSlot(slot, semantic);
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
        boolean workspaceIngredient = workspaces.isIngredient(candidateSlot);
        if ((workspaceIngredient || candidateSemantic == SlotSemantics.CRAFTING_GRID) && !workspaces.isOpen(candidateSlot)
                || workspaceIngredient && fromPlayerSide && !getLinkStatus().connected()) {
            return false;
        }
        if (candidateSemantic == WcwtSlotSemantics.WCWT_PATTERN_CACHE && isTerminalCollapsed()) {
            return false;
        }
        if (isExtendedUiSlotUnavailable(candidateSemantic)) {
            return false;
        }
        return super.isValidQuickMoveDestination(candidateSlot, stackToMove, fromPlayerSide);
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
        if (workspaces == null) {
            return;
        }
        if (workspaces.isIngredient(slot)) {
            workspaces.updateResult();
        }
        updatePatternPreview(getPatternEncodingMode());
        if (menuHost != null && getSlots(WcwtSlotSemantics.WCWT_CELL_UPGRADE).contains(slot)) {
            menuHost.persistStorageCellItem();
            broadcastChanges();
        }
    }

    /** Applies a change of amounts to the patterns in the terminal and, if asked, to what is being encoded. */
    public void applyPatternMultiplier(PatternMultiplier multiplier, boolean applyToEditorProcessing) {
        if (applyToEditorProcessing) {
            editProcessingConfig(multiplier.edit());
        }
        editStoredPatterns(pattern -> EncodedPatternEdits.editProcessing(pattern, getPlayer().level(),
                multiplier.edit()));
    }

    /** The patterns that batch edits apply to: the cache, or the encoded pattern while the cache is hidden. */
    private List<Slot> getEditablePatternSlots() {
        if (isTerminalCollapsed()) {
            return encodedPatternSlot != null ? List.of(encodedPatternSlot) : List.of();
        }
        return getPatternCacheSlots();
    }

    private void editStoredPatterns(java.util.function.UnaryOperator<ItemStack> edit) {
        for (var slot : getEditablePatternSlots()) {
            var pattern = slot.getItem();
            var edited = edit.apply(pattern);
            if (edited != pattern) {
                slot.set(edited);
            }
        }
        broadcastChanges();
    }

    /** Edits the processing recipe in the encoding area. */
    private void editProcessingConfig(java.util.function.UnaryOperator<ProcessingStacks> edit) {
        if (patternEncodingLogic == null || getPatternEncodingMode() != EncodingMode.PROCESSING) {
            return;
        }
        var inputs = patternEncodingLogic.getEncodedInputInv();
        var outputs = patternEncodingLogic.getEncodedOutputInv();
        var stacks = new ProcessingStacks(Arrays.asList(copyConfigStacks(inputs)),
                Arrays.asList(copyConfigStacks(outputs)));
        var edited = edit.apply(stacks);
        if (edited == stacks) {
            return;
        }
        writeConfigStacks(inputs, edited.inputs().toArray(new GenericStack[0]));
        writeConfigStacks(outputs, edited.outputs().toArray(new GenericStack[0]));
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
        var sourceSlots = getEditablePatternSlots();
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

        selectedSlot.set(overload.copyWithCount(source.getCount()));
        if (!sourceWasOverload) {
            notifyPlayer("message.wcwt.rlpc.overload_converted");
        }
        broadcastChanges();
    }

    /** Sets from which side the selected pattern pushes an ingredient; this makes it an Advanced AE pattern. */
    public void updateCopyPatternDirection(AEKey key, @Nullable Direction dir) {
        var host = getMenuHost();
        var slot = getSelectedPatternCacheSlot();
        if (host == null || slot == null || !AdvancedAePatternCompat.available()) {
            logAdvanced("direction has no target: slot={}", slot);
            return;
        }
        var pattern = slot.getItem();
        if (pattern.isEmpty()) {
            if (!isTerminalCollapsed()) {
                host.clearSelection();
            }
            broadcastChanges();
            return;
        }
        var edited = EncodedPatternEdits.setDirection(pattern, getPlayer().level(), key, dir);
        logAdvanced("direction collapsed={} key={} dir={} old={} new={}", isTerminalCollapsed(), key, dir, pattern,
                edited);
        if (edited != pattern) {
            slot.set(edited);
            broadcastChanges();
        }
    }

    /** Replaces an ingredient or product in the patterns in the terminal, or removes it if there is no replacement. */
    public void replaceInPatterns(@Nullable AEKey replaceWhat, @Nullable AEKey replaceWith) {
        if (replaceWhat != null) {
            editStoredPatterns(pattern -> EncodedPatternEdits.replace(pattern, getPlayer().level(), replaceWhat,
                    replaceWith));
        }
    }

    public void handlePatternMode(int mode, boolean value) {
        switch (mode) {
            case PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS -> editStoredPatterns(
                    pattern -> EncodedPatternEdits.setSubstitutions(pattern, getPlayer().level(), value, null));
            case PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS -> editStoredPatterns(
                    pattern -> EncodedPatternEdits.setSubstitutions(pattern, getPlayer().level(), null, value));
            case PatternModePacket.MODE_MANUAL_ITEM_SUBSTITUTION -> setManualCraftingItemSubstitution(value);
            case PatternModePacket.MODE_MANUAL_FLUID_SUBSTITUTION -> setManualCraftingFluidSubstitution(value);
            default -> {
            }
        }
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

}
