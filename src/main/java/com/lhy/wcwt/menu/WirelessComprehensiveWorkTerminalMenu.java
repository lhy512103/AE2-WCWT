package com.lhy.wcwt.menu;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.api.config.CopyMode;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.helpers.InventoryAction;
import appeng.menu.MenuOpener;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.FakeSlot;
import appeng.menu.slot.IOptionalSlotHost;
import appeng.menu.slot.OptionalRestrictedInputSlot;
import appeng.menu.slot.PatternTermSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.parts.encoding.EncodingMode;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.IGrid;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import com.lhy.wcwt.network.DriveVisibleOrderPacket;
import com.lhy.wcwt.network.DriveImportBookmarksPacket;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.drive.DriveSession;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.compat.UselessModCompat;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.init.ModMenus;
import com.lhy.wcwt.network.EncodePatternPacket;
import com.lhy.wcwt.network.PatternEncodingOptionPacket;
import com.lhy.wcwt.network.PatternModePacket;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.lhy.wcwt.network.TopActionPacket;
import com.lhy.wcwt.network.WcwtPullRecipeInputsPacket.RequestedIngredient;
import com.lhy.wcwt.pattern.EncodedPatternEdits;
import com.lhy.wcwt.pattern.PatternMultiplier;
import com.lhy.wcwt.pattern.ProcessingStacks;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.anti_ad.mc.ipn.api.IPNIgnore;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;



import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

@IPNIgnore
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
public class WirelessComprehensiveWorkTerminalMenu extends CraftingTermMenu implements IOptionalSlotHost {
    private static final long INVENTORY_SYNC_INTERVAL_TICKS =
            Math.max(1L, Long.getLong("wcwt.inventorySyncIntervalTicks", 1L));
    public static final int PATTERN_PROVIDER_VISIBLE_SLOTS = 36;

    public static final String TYPE_ID = "wireless_comprehensive_work_terminal";
    public static final String TOP_ACTION = "topAction";
    private static final String ACTION_CLEAR_MANUAL_TO_PLAYER = "clearManualToPlayer";

    /** 元件可装升级卡的最大格数（与 AE2 CellWorkbenchMenu 保持一致：8）。*/
    public static final int CELL_UPGRADE_SLOTS = 8;
    private static final int OPTIONAL_SLOT_GROUP_RESONATING_STORAGE_BASE = CELL_UPGRADE_SLOTS;

    private @Nullable String transferredProviderSearchKey;

    private final WirelessComprehensiveWorkTerminalMenuHost menuHost;
    private final TerminalNetwork network;
    /** Null until AE2's part of the menu is set up, which already reports changed slots. */
    private final ManualWorkspaces workspaces;
    private final PatternProviderSlot[] patternProviderSlots =
            new PatternProviderSlot[PATTERN_PROVIDER_VISIBLE_SLOTS];
    private final PatternEncodingArea encoding;
    /** Null on the client. */
    private final @Nullable PatternEncoder encoder;
    private final StoredPatterns storedPatterns;
    private final CellWorkbench cellWorkbench;
    private final Toolkit toolkit;
    private final DriveSession driveSession = new DriveSession();
    private long lastInventorySyncTick = Long.MIN_VALUE;
    private final NetworkPatternProviders patternProviders = new NetworkPatternProviders(
            this::getMenuGrid, () -> getPlayer().level().getGameTime());
    private final PatternProviderSync providerSync = new PatternProviderSync(patternProviders);

    public WirelessComprehensiveWorkTerminalMenu(int id, Inventory ip, WirelessComprehensiveWorkTerminalMenuHost host) {
        super(com.lhy.wcwt.init.ModMenus.WCWT_MENU_TYPE, id, ip, host, false);
        this.menuHost = host;
        this.network = new TerminalNetwork(getPlayer(), storage, energySource, this::getActionSource,
                this::getViewCells);
        // 注意：不要在这里 new ToolboxMenu(this)！
        // 父类 MEStorageMenu 的构造器已经 new ToolboxMenu(this) 并添加了 9 个 TOOLBOX 槽，
        // 若在此重复创建则共有 18 个槽，界面会显示"两重"效果。

        EquipmentSlots.addTo(this, host);
        workspaces = new ManualWorkspaces(this, host, network);

        encoding = new PatternEncodingArea(this, host, network);
        encoding.refillBlankPatterns();
        encoder = getPlayer() instanceof ServerPlayer serverPlayer
                ? new PatternEncoder(this, serverPlayer, encoding, providerSync, new WcwtPatternUploadTargets(
                        this::getMenuGrid, this::getPlayer, patternProviders, encoding::returnBlankPatterns))
                : null;
        
        addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.ENCODED_PATTERN,
                host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_ADVANCED_PATTERN), 0),
                WcwtSlotSemantics.COPY_PATTERN);
        storedPatterns = new StoredPatterns(this, host, encoding);
        cellWorkbench = new CellWorkbench(this, host);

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
            var slot = new PatternProviderSlot(patternProviders, isClientSide(), i);
            patternProviderSlots[i] = slot;
            addSlot(slot, WcwtSlotSemantics.WCWT_PATTERN_PROVIDER);
        }

        toolkit = new Toolkit(this, host);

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
        
        cellWorkbench.syncOptions();
        encoding.syncOptions();
        sync(() -> host.getCurrentExtendedUI().ordinal(), value -> {
            var panels = ExtendedUIType.values();
            host.setCurrentExtendedUI(value >= 0 && value < panels.length ? panels[value]
                    : ExtendedUIType.NONE);
        });
        sync(() -> host.isPatternManagementUploadEnabled() ? 1 : 0,
                value -> host.setPatternManagementUploadEnabled(value != 0));
        sync(host::getPatternManagementDisplayMode, host::setPatternManagementDisplayMode);
        sync(() -> host.isPatternManagementShowSlots() ? 1 : 0,
                value -> host.setPatternManagementShowSlots(value != 0));
        sync(host::getPatternManagementSearchMode, host::setPatternManagementSearchMode);
        sync(() -> host.isTerminalCollapsed() ? 1 : 0, value -> host.setTerminalCollapsed(value != 0));
        workspaces.syncOptions();
        registerClientAction(TOP_ACTION, TopActionPacket.Action.class, this::handleTopAction);
        registerClientAction(ACTION_CLEAR_MANUAL_TO_PLAYER, workspaces::moveIngredientsToPlayer);

        // 创建玩家物品栏槽位
        this.createPlayerInventorySlots(ip);
        workspaces.activateSlots();
        workspaces.updateResult();
    }

    /** Sends a value to the client whenever it changes. */
    void sync(IntSupplier server, IntConsumer client) {
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return server.getAsInt();
            }

            @Override
            public void set(int value) {
                client.accept(value);
            }
        });
    }

    public ExtendedUIType getSyncedExtendedUIType() {
        return menuHost.getCurrentExtendedUI();
    }

    public boolean isPatternManagementUploadEnabled() {
        return menuHost.isPatternManagementUploadEnabled();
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
        menuHost.setPatternManagementUploadEnabled(enabled);
        broadcastChanges();
    }

    public int getPatternManagementDisplayMode() {
        return menuHost.getPatternManagementDisplayMode();
    }

    public void setPatternManagementDisplayMode(int mode) {
        menuHost.setPatternManagementDisplayMode(mode);
        broadcastChanges();
    }

    public boolean isPatternManagementShowSlots() {
        return menuHost.isPatternManagementShowSlots();
    }

    public void setPatternManagementShowSlots(boolean showSlots) {
        menuHost.setPatternManagementShowSlots(showSlots);
        broadcastChanges();
    }

    public int getPatternManagementSearchMode() {
        return menuHost.getPatternManagementSearchMode();
    }

    public void setPatternManagementSearchMode(int mode) {
        menuHost.setPatternManagementSearchMode(mode);
        broadcastChanges();
    }

    public WirelessComprehensiveWorkTerminalMenuHost getMenuHost() {
        return menuHost;
    }

    public void rememberManualCraftingAlternatives(List<RequestedIngredient> requestedIngredients) {
        workspaces.crafting.rememberAlternatives(requestedIngredients);
    }

    public ItemStack getToolkitMemoryStack(int toolkitIndex) {
        return toolkit.remembered(toolkitIndex);
    }

    public boolean hasToolkitMemory(int toolkitIndex) {
        return !toolkit.remembered(toolkitIndex).isEmpty();
    }

    /** Reserves a toolkit slot for the item that is in it, or gives it up. */
    public void setToolkitMemorySlot(int toolkitIndex, boolean rememberFromSlot) {
        toolkit.remember(toolkitIndex, rememberFromSlot);
        broadcastChanges();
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
    public boolean hasIngredient(Ingredient ingredient,
                                 Object2IntOpenHashMap<Object> reservedAmounts) {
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
        return encoding.mode();
    }

    @Contract("null -> false")
    public boolean canModifyAmountForSlot(@Nullable Slot slot) {
        return isProcessingPatternSlot(slot) && slot.hasItem();
    }

    @Contract("null -> false")
    public boolean isProcessingPatternSlot(@Nullable Slot slot) {
        if (slot == null || encoding.mode() != EncodingMode.PROCESSING) {
            return false;
        }
        var semantic = getSlotSemantic(slot);
        return semantic == WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS
                || semantic == WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS;
    }

    public void setPatternEncodingMode(EncodingMode mode) {
        encoding.setMode(mode);
    }

    @Override
    public void slotsChanged(Container inventory) {
        super.slotsChanged(inventory);
        if (encoding == null) {
            return;
        }
        workspaces.updateResult();
        if (WcwtPolymorphCompat.available()) {
            encoding.updatePreview(encoding.mode());
        } else {
            encoding.refreshPreview(encoding.mode());
        }
    }

    public boolean isTerminalCollapsed() {
        return menuHost.isTerminalCollapsed();
    }

    public void setTerminalCollapsed(boolean collapsed) {
        menuHost.setTerminalCollapsed(collapsed);
        if (!isClientSide()) {
            broadcastChanges();
        }
    }

    public Slot getEncodedPatternSlot() {
        return encoding.encodedSlot();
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
        return encoding.stonecuttingRecipes();
    }

    @Nullable
    public ResourceLocation getStonecuttingRecipeId() {
        return encoding.stonecuttingRecipeId();
    }

    public void setStonecuttingRecipeId(ResourceLocation id) {
        encoding.setStonecuttingRecipeId(id);
    }

    /** Makes the next product the primary one, like AE2's terminal. */
    public void cycleProcessingOutput() {
        if (!isClientSide()) {
            encoding.edit(ProcessingStacks::withRotatedOutputs);
            broadcastChanges();
        }
    }

    public boolean canCycleProcessingOutputs() {
        return encoding.canRotateOutputs();
    }

    public void clearPatternEncoding() {
        encoding.clear();
    }

    public boolean isPatternSubstitute() {
        return encoding.substitutes();
    }

    public void setPatternSubstitute(boolean substitute) {
        encoding.setSubstitute(substitute);
    }

    public boolean isPatternFluidSubstitute() {
        return encoding.substitutesFluids();
    }

    public void setPatternFluidSubstitute(boolean substitute) {
        encoding.setSubstituteFluids(substitute);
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
            case PatternEncodingOptionPacket.ACTION_CLEAR -> encoding.clear();
            case PatternEncodingOptionPacket.ACTION_SUBSTITUTE -> encoding.setSubstitute(value);
            case PatternEncodingOptionPacket.ACTION_FLUID_SUBSTITUTE -> encoding.setSubstituteFluids(value);
            case PatternEncodingOptionPacket.ACTION_PROCESSING_MERGE_MATERIALS -> encoding.setMergeIngredients(value);
            default -> {
            }
        }
    }

    public boolean isProcessingMaterialsMerge() {
        return encoding.mergesIngredients();
    }

    @Override
    public void broadcastChanges() {
        // AE2 already reports changes while its part of the menu is set up.
        if (encoding != null && getPlayer() instanceof ServerPlayer serverPlayer) {
            menuHost.refreshMenuSyncState();
            encoding.mergeIngredients();
            providerSync.tick(serverPlayer);
            driveSession.tick(serverPlayer, getMenuGrid(), isDrivePanelOpen());
        }
        if (shouldRunInventorySync()) {
            super.broadcastChanges();
        }
    }

    private boolean isDrivePanelOpen() {
        return menuHost.getCurrentExtendedUI() == ExtendedUIType.DRIVE;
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
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            providerSync.subscribe(serverPlayer);
        }
    }

    public void requestPatternProviderList(ServerPlayer player, boolean subscribe, String searchText,
                                           boolean onlyWhenChanged) {
        providerSync.request(player, subscribe, searchText, onlyWhenChanged);
    }

    /** Sends the whole provider list together with the answer to a search text. */
    public void sendPatternProviders(ServerPlayer player, @Nullable String searchText) {
        providerSync.sendAll(player, searchText);
    }

    public void receivePatternProviders(PatternProviderListPacket packet) {
        providerSync.receive(packet);
    }

    public List<PatternProviderListPacket.Entry> getClientPatternProviders() {
        return providerSync.clientProviders();
    }

    /** Returns the search text of the last provider update once, then null until the next one. */
    @Nullable
    public String takeProviderUpdate() {
        return providerSync.takeUpdate();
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
        providerSync.markChanged(searchText);
    }

    /** Server: one drive panel action; the session validates drive and slot against this grid. */
    public void handleDriveAction(ServerPlayer player, DriveActionPacket packet) {
        if (!isDrivePanelOpen()) {
            return;
        }
        driveSession.handle(player, this, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: batch-import JEI/EMI bookmarks into the currently selected drive cell's config inventory. */
    public void handleDriveImportBookmarks(ServerPlayer player,
                                           DriveImportBookmarksPacket packet) {
        if (!isDrivePanelOpen()) {
            return;
        }
        driveSession.importBookmarks(player, getMenuGrid(), packet);
        forceInventorySyncOnNextBroadcast();
        broadcastChanges();
    }

    /** Server: records the client's currently visible/filtered drive order for Shift-click cell insertion. */
    public void handleDriveVisibleOrder(DriveVisibleOrderPacket packet) {
        if (!isDrivePanelOpen()) {
            return;
        }
        driveSession.setVisibleDriveOrder(packet.positions());
    }

    @Nullable
    private IGrid getMenuGrid() {
        if (menuHost instanceof IActionHost host) {
            var node = host.getActionableNode();
            if (node != null) {
                return node.getGrid();
            }
        }
        Object target = getTarget();
        if (target instanceof IActionHost host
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
        return encoding.processingInputs();
    }

    public List<GenericStack> practiceEncodingOutputs() {
        return encoding.processingOutputs();
    }

    public boolean practiceHasEncodedPattern() {
        return PatternDetailsHelper.isEncodedPattern(getEncodedPatternSlot().getItem())
                || getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).stream().anyMatch(slot -> PatternDetailsHelper.isEncodedPattern(slot.getItem()));
    }

    @Override
    public void setItem(int slotID, int stateId, ItemStack stack) {
        super.setItem(slotID, stateId, stack);
        encoding.refreshPreview(encoding.mode());
    }

    @Override
    public void initializeContents(int stateId, List<ItemStack> items, ItemStack carried) {
        super.initializeContents(stateId, items, carried);
        encoding.refreshPreview(encoding.mode());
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
        if (encoder == null) {
            PacketDistributor.sendToServer(new EncodePatternPacket(mode, uploadEnabled, providerSearchText,
                    fallbackToEditSlot));
            return;
        }
        encoder.encode(new PatternEncoder.Request(mode, uploadEnabled, providerSearchText, fallbackToEditSlot,
                localizedProviderMatches));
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
        switch (action) {
            case OPEN_MAGNET_MENU -> openWcwtSubMenu(ModMenus.WCWT_MAGNET_MENU.get());
            case OPEN_TRASH_MENU -> openWcwtSubMenu(ModMenus.WCWT_TRASH_MENU.get());
            case CLEAR_MANUAL_WORKSPACE -> workspaces.moveIngredientsToNetwork(workspaces.mode());
            default -> WcwtMagnetMenu.changeFilters(menuHost, action);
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

    public void updatePatternPreviewIfInputsChanged(EncodingMode mode) {
        encoding.refreshPreview(mode);
    }

    private boolean isUpgradeLikeSemantic(@Nullable SlotSemantic semantic) {
        return semantic == SlotSemantics.UPGRADE
                || semantic == SlotSemantics.VIEW_CELL
                || semantic == AE2wtlibSlotSemantics.SINGULARITY
                || semantic == WcwtSlotSemantics.WCWT_CELL_UPGRADE;
    }

    public void transferJeiRecipe(List<@Nullable GenericStack> inputs, List<@Nullable GenericStack> outputs,
                                  boolean toCraftingGrid, EncodingMode mode) {
        if (toCraftingGrid) {
            if (mode == EncodingMode.CRAFTING && getPlayer() instanceof ServerPlayer serverPlayer
                    && inputs.stream().anyMatch(Objects::nonNull)) {
                var templates = NonNullList.withSize(9, ItemStack.EMPTY);
                for (int i = 0; i < Math.min(templates.size(), inputs.size()); i++) {
                    templates.set(i, toItemStack(inputs.get(i)));
                }
                new FillCraftingGridFromRecipePacket(null, templates, false).handleOnServer(serverPlayer);
            }
            return;
        }
        transferRecipe(inputs, outputs, mode, null);
    }

    private void transferRecipe(List<@Nullable GenericStack> inputs, List<@Nullable GenericStack> outputs,
                                EncodingMode mode, @Nullable UselessModCompat.Selection omniversal) {
        encoding.forgetOmniversalRecipe();
        if (inputs.stream().allMatch(Objects::isNull) && outputs.stream().allMatch(Objects::isNull)) {
            return;
        }
        encoding.setRecipe(mode, inputs, outputs, omniversal);
        if (getPlayer() instanceof ServerPlayer serverPlayer) {
            WcwtPractice.onRecipeTransfer(serverPlayer, inputs, outputs, false, mode);
        }
        broadcastChanges();
    }

    public void transferOmniversalRecipe(List<@Nullable GenericStack> inputs, List<@Nullable GenericStack> outputs,
                                         UselessModCompat.Selection selection) {
        if (!inputs.isEmpty() && !outputs.isEmpty() && encoding.fits(inputs, outputs)) {
            transferRecipe(inputs, outputs, EncodingMode.PROCESSING, selection);
        }
    }

    private static ItemStack toItemStack(@Nullable GenericStack stack) {
        if (stack != null && stack.what() instanceof AEItemKey itemKey) {
            return itemKey.toStack((int) Math.min(Math.max(1, stack.amount()), itemKey.getMaxStackSize()));
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) {
            return super.quickMoveStack(player, slotIndex);
        }
        var source = slots.get(slotIndex);
        var semantic = getSlotSemantic(source);
        // Mods that sort or move items in bulk call this for every slot they find. Upgrades and equipment can still
        // be taken out by hand.
        if (isUpgradeLikeSemantic(semantic) || EquipmentSlots.contains(semantic)) {
            return ItemStack.EMPTY;
        }
        if (workspaces.isResult(source)) {
            return workspaces.quickMoveResult(player, source);
        }
        if (source instanceof PatternProviderSlot providerSlot) {
            return takeFromPatternProvider(player, providerSlot);
        }
        if (!isClientSide() && source.hasItem()) {
            boolean fromPlayer = semantic == SlotSemantics.PLAYER_HOTBAR || semantic == SlotSemantics.PLAYER_INVENTORY;
            if (fromPlayer && isDrivePanelOpen()) {
                var stack = source.getItem();
                var before = stack.copy();
                if (driveSession.tryQuickInsertCell(getMenuGrid(), stack)) {
                    finishQuickMove(source);
                    forceInventorySyncOnNextBroadcast();
                    broadcastChanges();
                    return before;
                }
            }
            var moved = menuHost.getCurrentExtendedUI() == ExtendedUIType.TOOLKIT
                    ? toolkit.quickMove(source, fromPlayer) : ItemStack.EMPTY;
            if (!moved.isEmpty()) {
                return moved;
            }
        }
        return super.quickMoveStack(player, slotIndex);
    }

    /**
     * Moves as much as fits from one slot into a range of slots. Returns what was in the slot, or nothing if it was
     * not moved.
     */
    ItemStack moveToSlots(Slot source, int start, int end) {
        var stack = source.getItem();
        var before = stack.copy();
        if (stack.isEmpty() || start < 0 || !moveItemStackTo(stack, start, end, false)) {
            return ItemStack.EMPTY;
        }
        finishQuickMove(source);
        return before;
    }

    ItemStack moveToPlayerInventory(Slot source) {
        return moveToSlots(source, getPlayerInventoryStartMenuIndex(), slots.size());
    }

    private void finishQuickMove(Slot source) {
        var rest = source.getItem();
        if (rest.isEmpty()) {
            source.set(ItemStack.EMPTY);
        } else {
            source.setChanged();
        }
        source.onTake(getPlayer(), rest);
    }

    private ItemStack takeFromPatternProvider(Player player, PatternProviderSlot sourceSlot) {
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

    public boolean isManualWorkspaceResultSlot(@Nullable Slot slot) {
        return workspaces.isResult(slot);
    }

    Slot addWorkspaceSlot(Slot slot, SlotSemantic semantic) {
        return addSlot(slot, semantic);
    }

    @Override
    protected boolean isValidQuickMoveDestination(Slot candidateSlot, ItemStack stackToMove, boolean fromPlayerSide) {
        var semantic = getSlotSemantic(candidateSlot);
        // Equipment is put on by hand, so that mods that sort inventories leave it alone.
        if (semantic == WcwtSlotSemantics.WCWT_PATTERN_PROVIDER || EquipmentSlots.contains(semantic)
                || semantic == WcwtSlotSemantics.WCWT_PATTERN_CACHE && isTerminalCollapsed()
                || isInClosedPanel(semantic)) {
            return false;
        }
        boolean workspaceIngredient = workspaces.isIngredient(candidateSlot);
        if ((workspaceIngredient || semantic == SlotSemantics.CRAFTING_GRID) && !workspaces.isOpen(candidateSlot)
                || workspaceIngredient && fromPlayerSide && !getLinkStatus().connected()) {
            return false;
        }
        return super.isValidQuickMoveDestination(candidateSlot, stackToMove, fromPlayerSide);
    }

    private boolean isInClosedPanel(@Nullable SlotSemantic semantic) {
        ExtendedUIType panel;
        if (semantic == WcwtSlotSemantics.WCWT_TOOLKIT) {
            panel = ExtendedUIType.TOOLKIT;
        } else if (semantic == WcwtSlotSemantics.COPY_PATTERN || semantic == WcwtSlotSemantics.WCWT_STORAGE_CELL
                || semantic == WcwtSlotSemantics.WCWT_CELL_UPGRADE) {
            panel = ExtendedUIType.ADVANCED_CODING;
        } else if (semantic == WcwtSlotSemantics.WCWT_RESONATING_STORAGE) {
            panel = ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING;
        } else {
            return false;
        }
        return menuHost.getCurrentExtendedUI() != panel;
    }

    private int getPlayerInventoryStartMenuIndex() {
        var inventory = getPlayerInventory();
        int compartment = inventory.items.size();
        int start = slots.size() - compartment;
        return start < 0 || start >= slots.size() ? -1 : start;
    }

    public CopyMode getCellCopyMode() {
        return cellWorkbench.copyMode();
    }

    public int getCellConfigInventorySize() {
        return cellWorkbench.filterSize();
    }

    @Nullable
    public GenericStack getCellConfigStack(int idx) {
        return cellWorkbench.filterStack(idx);
    }

    public boolean isCellConfigKeyAllowed(int idx, @Nullable AEKey key) {
        return cellWorkbench.accepts(idx, key);
    }

    /** The upgrades that a cell can hold come first, then the slots for resonating patterns. */
    @Override
    public boolean isSlotEnabled(int idx) {
        return idx < CELL_UPGRADE_SLOTS ? idx < cellWorkbench.upgradeSlots()
                : menuHost.getCurrentExtendedUI() == ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING;
    }

    @Override
    public void onSlotChange(Slot slot) {
        super.onSlotChange(slot);
        if (encoding == null) {
            return;
        }
        if (workspaces.isIngredient(slot)) {
            workspaces.updateResult();
        }
        encoding.refreshPreview(encoding.mode());
        if (getSlotSemantic(slot) == WcwtSlotSemantics.WCWT_CELL_UPGRADE) {
            cellWorkbench.save();
        }
    }

    /** Applies a change of amounts to the patterns in the terminal and, if asked, to what is being encoded. */
    public void applyPatternMultiplier(PatternMultiplier multiplier, boolean applyToEditorProcessing) {
        if (applyToEditorProcessing) {
            encoding.edit(multiplier.edit());
        }
        storedPatterns.edit(pattern -> EncodedPatternEdits.editProcessing(pattern, getPlayer().level(),
                multiplier.edit()));
    }

    public void copyPattern() {
        storedPatterns.copySelected();
    }

    /** Chooses the cached pattern that the advanced coding panels work on. */
    public void selectPatternForAdvancedCoding(int cacheIndex) {
        storedPatterns.select(cacheIndex);
    }

    /** The slot with the pattern that the advanced coding panels work on. */
    @Nullable
    public Slot getSelectedPatternSlot() {
        return storedPatterns.selected();
    }

    public void convertPatternsToResonating() {
        storedPatterns.convertToResonating();
    }

    public void convertSelectedPatternToOverload(int[] inputIdOnlySlots, int[] outputIdOnlySlots) {
        storedPatterns.convertToOverload(inputIdOnlySlots, outputIdOnlySlots);
    }

    public void updateCopyPatternDirection(AEKey key, @Nullable Direction dir) {
        storedPatterns.setDirection(key, dir);
    }

    /** Replaces an ingredient or product in the patterns in the terminal, or removes it if there is no replacement. */
    public void replaceInPatterns(@Nullable AEKey replaceWhat, @Nullable AEKey replaceWith) {
        if (replaceWhat != null) {
            storedPatterns.edit(pattern -> EncodedPatternEdits.replace(pattern, getPlayer().level(), replaceWhat,
                    replaceWith));
        }
    }

    public void handlePatternMode(int mode, boolean value) {
        switch (mode) {
            case PatternModePacket.MODE_PATTERN_ITEM_SUBSTITUTIONS -> storedPatterns.edit(
                    pattern -> EncodedPatternEdits.setSubstitutions(pattern, getPlayer().level(), value, null));
            case PatternModePacket.MODE_PATTERN_FLUID_SUBSTITUTIONS -> storedPatterns.edit(
                    pattern -> EncodedPatternEdits.setSubstitutions(pattern, getPlayer().level(), null, value));
            case PatternModePacket.MODE_MANUAL_ITEM_SUBSTITUTION -> setManualCraftingItemSubstitution(value);
            case PatternModePacket.MODE_MANUAL_FLUID_SUBSTITUTION -> setManualCraftingFluidSubstitution(value);
            default -> {
            }
        }
    }

    public void partitionCell() {
        cellWorkbench.partition();
    }

    public void clearCellConfig() {
        cellWorkbench.clearFilter();
    }

    /** Sets what a slot of the cell's filter lets in; {@code null} empties it. */
    public void setCellConfigSlot(int idx, @Nullable AEKey key) {
        cellWorkbench.setFilter(idx, key);
    }

    public void toggleCellCopyMode() {
        cellWorkbench.toggleCopyMode();
    }

    public void cycleCellCompressionCutoff(boolean towardMoreCompressed) {
        cellWorkbench.switchCompression(towardMoreCompressed);
    }

}
