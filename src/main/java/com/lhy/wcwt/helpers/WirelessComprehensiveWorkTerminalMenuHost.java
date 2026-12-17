package com.lhy.wcwt.helpers;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.ids.AEComponents;
import appeng.api.implementations.blockentities.IViewCellStorage;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.ILinkStatus;
import appeng.api.storage.MEStorage;
import appeng.api.storage.SupplierStorage;
import appeng.helpers.IConfigInvHost;
import appeng.helpers.IPatternTerminalLogicHost;
import appeng.helpers.IPatternTerminalMenuHost;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.items.tools.powered.powersink.AEBasePoweredItem;
import appeng.me.storage.NullInventory;
import appeng.menu.ISubMenu;
import appeng.menu.locator.ItemMenuHostLocator;
import appeng.parts.encoding.PatternEncodingLogic;
import appeng.parts.reporting.CraftingTerminalPart;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.SupplierInternalInventory;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.api.IPatternCachingHost;
import com.lhy.wcwt.compat.NeoEcoApiCompat;
import com.lhy.wcwt.init.ModComponents;
import com.lhy.wcwt.init.ModItems;
import com.google.common.base.Suppliers;
import de.mari_023.ae2wtlib.api.AE2wtlibComponents;
import de.mari_023.ae2wtlib.api.results.Status;
import de.mari_023.ae2wtlib.api.terminal.ItemWT;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.BiConsumer;

/** An opened terminal: everything that is stored on the item, and its connection to the network. */
public class WirelessComprehensiveWorkTerminalMenuHost extends WTMenuHost
        implements IExtendedUIHost, IPatternCachingHost, IConfigInvHost,
        IPatternTerminalMenuHost, IPatternTerminalLogicHost, IViewCellStorage {
    public static final ResourceLocation INV_DECORATIVE_ARMOR = WcwtMod.id("decorative_armor");
    public static final ResourceLocation INV_ADVANCED_PATTERN = WcwtMod.id("advanced_pattern");
    public static final ResourceLocation INV_PATTERN_CACHE = WcwtMod.id("pattern_cache");
    public static final ResourceLocation INV_TOOLKIT = WcwtMod.id("toolkit");
    public static final ResourceLocation INV_TOOLKIT_MEMORY = WcwtMod.id("toolkit_memory");
    public static final ResourceLocation INV_STORAGE_CELL = WcwtMod.id("storage_cell");
    public static final ResourceLocation INV_RESONATING_PATTERN_CACHE = WcwtMod.id("resonating_pattern_cache");
    public static final ResourceLocation INV_MANUAL_SMITHING = WcwtMod.id("manual_smithing");
    public static final ResourceLocation INV_MANUAL_ANVIL = WcwtMod.id("manual_anvil");
    public static final ResourceLocation INV_MANUAL_STONECUTTER = WcwtMod.id("manual_stonecutter");
    public static final ResourceLocation INV_TRASH = WcwtMod.id("trash");

    private static final String PENDING_PANEL_TAG = "pending_extended_ui";
    /** Connections can break for a tick or two without a reason, and the item list would turn grey in between. */
    private static final long INTERRUPTION_TICKS = 3L;

    private final TerminalData data;
    private final Map<ResourceLocation, InternalInventory> inventories;
    private final InternalInventory viewCells;
    private final PatternEncodingLogic patternEncodingLogic = new PatternEncodingLogic(this);
    private final WorkbenchCell workbenchCell;
    private final MagnetFilter pickupFilter;
    private final MagnetFilter insertFilter;

    private final TerminalData.Setting<Boolean> patternUpload;
    private final TerminalData.Setting<Integer> providerDisplayMode;
    private final TerminalData.Setting<Boolean> providerSlots;
    private final TerminalData.Setting<Integer> providerSearchMode;
    private final TerminalData.Setting<Integer> workspaceMode;
    private final TerminalData.Setting<Boolean> substituteItems;
    private final TerminalData.Setting<Boolean> substituteFluids;
    private final TerminalData.Setting<Boolean> mergeIngredients;
    private final TerminalData.Setting<String> anvilName;
    private final TerminalData.Setting<Boolean> collapsed;

    /** Null until something asks: hosts are also made just to find the item, and must not use up the pending panel. */
    private @Nullable ExtendedUIType panel;
    private int selectedPattern = -1;

    /** Null while AE2 and AE2WTLib already look for a connection in their constructors. */
    private final @Nullable QuantumLink quantumLink;
    private final MEStorage storage;
    private ILinkStatus linkStatus = ILinkStatus.ofDisconnected();
    private long connectionTick = Long.MIN_VALUE;
    /** The last working connection. Crafting plans read this from another thread. */
    private volatile @Nullable Connection lastConnection;

    private record Connection(IGridNode node, long tick) {
    }

    public WirelessComprehensiveWorkTerminalMenuHost(ItemWT item, Player player, ItemMenuHostLocator locator,
                                                     BiConsumer<Player, ISubMenu> returnToMainMenu) {
        super(item, player, locator, returnToMainMenu);
        data = new TerminalData(player, this::getItemStack);
        viewCells = data.inventory(ModComponents.VIEW_CELL_INV.get(), 5);
        workbenchCell = new WorkbenchCell(data, isClientSide());
        inventories = Map.ofEntries(
                Map.entry(CraftingTerminalPart.INV_CRAFTING, data.inventory(AEComponents.CRAFTING_INV, 9)),
                Map.entry(INV_SINGULARITY, data.singleItem(AE2wtlibComponents.SINGULARITY)),
                Map.entry(INV_DECORATIVE_ARMOR, data.inventory(ModComponents.DECORATIVE_ARMOR_INV.get(), 4)),
                Map.entry(INV_ADVANCED_PATTERN, data.inventory(ModComponents.ADVANCED_PATTERN_INV.get(), 3)),
                Map.entry(INV_PATTERN_CACHE, data.inventory(ModComponents.PATTERN_CACHE_INV.get(), 36)),
                Map.entry(INV_TOOLKIT, toolkitInventory(false)),
                Map.entry(INV_TOOLKIT_MEMORY, toolkitInventory(true)),
                Map.entry(INV_STORAGE_CELL, workbenchCell.inventory()),
                Map.entry(INV_RESONATING_PATTERN_CACHE,
                        data.inventory(ModComponents.RESONATING_PATTERN_CACHE_INV.get(), 21)),
                Map.entry(INV_MANUAL_SMITHING, data.inventory(ModComponents.MANUAL_SMITHING_INV.get(), 3)),
                Map.entry(INV_MANUAL_ANVIL, data.inventory(ModComponents.MANUAL_ANVIL_INV.get(), 2)),
                Map.entry(INV_MANUAL_STONECUTTER, data.inventory(ModComponents.MANUAL_STONECUTTER_INV.get(), 1)),
                Map.entry(INV_TRASH, new AppEngInternalInventory(27)));

        patternUpload = data.setting(ModComponents.PATTERN_MANAGEMENT_UPLOAD_ENABLED.get(), true);
        providerDisplayMode = data.setting(ModComponents.PATTERN_MANAGEMENT_DISPLAY_MODE.get(), 1);
        providerSlots = data.setting(ModComponents.PATTERN_MANAGEMENT_SHOW_SLOTS.get(), true);
        providerSearchMode = data.setting(ModComponents.PATTERN_MANAGEMENT_SEARCH_MODE.get(), 2);
        workspaceMode = data.setting(ModComponents.MANUAL_WORKSPACE_MODE.get(), 0);
        substituteItems = data.setting(ModComponents.MANUAL_CRAFTING_ITEM_SUBSTITUTION.get(), false);
        substituteFluids = data.setting(ModComponents.MANUAL_CRAFTING_FLUID_SUBSTITUTION.get(), false);
        mergeIngredients = data.setting(ModComponents.PROCESSING_MATERIALS_MERGE.get(), false);
        anvilName = data.setting(ModComponents.MANUAL_ANVIL_NAME.get(), "");
        collapsed = data.setting(ModComponents.TERMINAL_COLLAPSED.get(), true);

        var registries = player.registryAccess();
        patternEncodingLogic.readFromNBT(data.get(AE2wtlibComponents.PATTERN_ENCODING_LOGIC, new CompoundTag()),
                registries);
        pickupFilter = new MagnetFilter(data, registries, AE2wtlibComponents.PICKUP_CONFIG,
                AE2wtlibComponents.PICKUP_MODE);
        insertFilter = new MagnetFilter(data, registries, AE2wtlibComponents.INSERT_CONFIG,
                AE2wtlibComponents.INSERT_MODE);

        var network = new SupplierStorage(this::networkStorage);
        // ECO unwraps AE2's SupplierStorage to read exact amounts and share the grid's inventory snapshots.
        storage = NeoEcoApiCompat.isAvailable() ? network
                : new TerminalStorage(network, this::sharedNetworkScan, () -> player.level().getGameTime());
        quantumLink = isClientSide() ? null : new QuantumLink(this);
        // Submenus such as the crafting plan ask for the connection before the first tick.
        refreshMenuSyncState();
    }

    /** The player has one toolkit on the server, which all menus, the extra hotbars and locators share. */
    private InternalInventory toolkitInventory(boolean memory) {
        if (isClientSide()) {
            return new SupplierInternalInventory<>(
                    Suppliers.memoize(() -> WcwtToolkitStore.clientInventory(getPlayer(), memory)));
        }
        return new SupplierInternalInventory<>(() -> memory
                ? WcwtToolkitStore.memory(getPlayer(), getItemStack())
                : WcwtToolkitStore.items(getPlayer(), getItemStack()));
    }

    @Nullable
    @Override
    public InternalInventory getSubInventory(ResourceLocation id) {
        var inventory = inventories.get(id);
        return inventory != null ? inventory : super.getSubInventory(id);
    }

    @Override
    public InternalInventory getViewCellStorage() {
        return viewCells;
    }

    @Override
    public InternalInventory getPatternCacheInventory() {
        return inventories.get(INV_PATTERN_CACHE);
    }

    public WorkbenchCell getWorkbenchCell() {
        return workbenchCell;
    }

    @Override
    public GenericStackInv getConfig() {
        return workbenchCell.filter();
    }

    public MagnetFilter getPickupFilter() {
        return pickupFilter;
    }

    public MagnetFilter getInsertFilter() {
        return insertFilter;
    }

    @Override
    public PatternEncodingLogic getLogic() {
        return patternEncodingLogic;
    }

    @Override
    public Level getLevel() {
        return getPlayer().level();
    }

    @Override
    public void markForSave() {
        // The server syncs the terminal with all it contains. The client would save once per slot while opening.
        if (!isClientSide()) {
            // Copies of a stack share their components, so a component must be replaced and never be changed.
            var tag = new CompoundTag();
            patternEncodingLogic.writeToNBT(tag, getPlayer().registryAccess());
            data.set(AE2wtlibComponents.PATTERN_ENCODING_LOGIC, tag);
        }
    }

    // Network

    @Override
    public MEStorage getInventory() {
        return storage;
    }

    private MEStorage networkStorage() {
        var node = getActionableNode();
        return node == null || node.getGrid() == null ? NullInventory.of()
                : node.getGrid().getStorageService().getInventory();
    }

    @Nullable
    private KeyCounter sharedNetworkScan() {
        var node = getActionableNode();
        return node != null && node.getGrid() != null
                && node.getGrid().getStorageService() instanceof SharedNetworkScan scan
                ? scan.wcwt$currentStacks() : null;
    }

    @Nullable
    @Override
    public IGridNode getActionableNode() {
        if (quantumLink == null) {
            return super.getActionableNode();
        }
        // Crafting plans ask for the node from their own thread, which must not search the world for a connection.
        var server = getPlayer().getServer();
        if (server == null || server.isSameThread()) {
            updateConnectedAccessPoint();
        }
        var node = connectedNode();
        if (node != null) {
            return node;
        }
        var last = lastConnection;
        return last != null && isBriefInterruption(linkStatus) ? last.node() : null;
    }

    @Nullable
    private IGridNode connectedNode() {
        var node = quantumLink == null ? null : quantumLink.node();
        if (node == null) {
            node = super.getActionableNode();
        }
        return node != null && node.getGrid() != null ? node : null;
    }

    /** Searches for a connection, at most once per tick. */
    @Override
    public void updateConnectedAccessPoint() {
        if (quantumLink == null) {
            super.updateConnectedAccessPoint();
            return;
        }
        long tick = getLevel().getGameTime();
        if (connectionTick == tick) {
            return;
        }
        connectionTick = tick;
        super.updateConnectedAccessPoint();
        quantumLink.update(super.getActionableNode() != null);
        var node = connectedNode();
        if (node != null) {
            lastConnection = new Connection(node, tick);
        }
    }

    @Override
    public void updateLinkStatus() {
        super.updateLinkStatus();
        if (quantumLink == null) {
            return;
        }
        var status = super.getLinkStatus();
        if (!status.connected() && !quantumLink.status().equals(ILinkStatus.ofDisconnected())) {
            status = quantumLink.status();
        }
        linkStatus = isBriefInterruption(status) ? ILinkStatus.ofConnected() : status;
    }

    @Override
    public ILinkStatus getLinkStatus() {
        // The client shows what the server sent.
        return quantumLink == null ? super.getLinkStatus() : linkStatus;
    }

    /** Whether there was a connection just now and nothing says why it is gone. */
    private boolean isBriefInterruption(ILinkStatus status) {
        var last = lastConnection;
        // A node that was removed has no power. Asking it for its grid would throw.
        return last != null && getLevel().getGameTime() - last.tick() <= INTERRUPTION_TICKS && last.node().isPowered()
                && (status.connected() || status.statusDescription() == null && !Status.NotPowered.is(status));
    }

    /** AE2's menu reads the connection before it updates it, which would send the state of the last tick. */
    public void refreshMenuSyncState() {
        connectionTick = Long.MIN_VALUE;
        updateConnectedAccessPoint();
        updateLinkStatus();
    }

    @Override
    protected double getPowerDrainPerTick() {
        // As much as a quantum ring and a terminal need.
        return quantumLink != null && quantumLink.hasBridge() ? 22.5 : super.getPowerDrainPerTick();
    }

    @Override
    public boolean consumeIdlePower(Actionable action) {
        if (action == Actionable.SIMULATE) {
            rechargeThroughQuantumLink();
        }
        boolean success = super.consumeIdlePower(action);
        if (action == Actionable.SIMULATE) {
            rechargeThroughQuantumLink();
        }
        return success;
    }

    private void rechargeThroughQuantumLink() {
        if (quantumLink == null || !quantumLink.hasBridge()
                || !(getItemStack().getItem() instanceof AEBasePoweredItem item)) {
            return;
        }
        double missing = item.getAEMaxPower(getItemStack()) - item.getAECurrentPower(getItemStack());
        var node = missing > 0 ? getActionableNode() : null;
        if (node == null || node.getGrid() == null) {
            return;
        }
        var energy = node.getGrid().getEnergyService();
        // Like AE2WTLib, leave the network at least half of its energy.
        double available = energy.getStoredPower() - energy.getMaxStoredPower() / 2;
        if (available > 0) {
            item.injectAEPower(getItemStack(), energy.extractAEPower(Math.min(missing, available),
                    Actionable.MODULATE, PowerMultiplier.ONE), Actionable.MODULATE);
        }
    }

    // Panels

    @Override
    public ExtendedUIType getCurrentExtendedUI() {
        if (panel == null) {
            panel = takePendingExtendedUi(getPlayer());
        }
        // The client follows the server here: its copy of the upgrades may arrive later than the open panel.
        if (!isClientSide() && !isExtendedUiInstalled(panel)) {
            setCurrentExtendedUI(ExtendedUIType.NONE);
        }
        return panel;
    }

    @Override
    public void setCurrentExtendedUI(ExtendedUIType type) {
        panel = type;
        if (type == ExtendedUIType.NONE) {
            clearSelection();
        }
    }

    /** Whether the terminal has the upgrade card for a panel. */
    public boolean isExtendedUiInstalled(ExtendedUIType type) {
        var card = switch (type) {
            case ADVANCED_CODING -> ModItems.ADVANCED_CODING_CARD;
            case COSMETIC_ARMOR -> ModItems.COSMETIC_ARMOR_CARD;
            case CURIOS -> ModItems.CURIOS_CARD;
            case TOOL_SLOTS_BOX -> ModItems.TOOL_SLOTS_BOX_CARD;
            case TOOLKIT -> ModItems.TOOLKIT_CARD;
            case RESONATING_LIGHTNING_PATTERN_CODING -> ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD;
            case DRIVE -> ModItems.DRIVE_CARD;
            case NONE -> null;
        };
        return card == null || getUpgrades().isInstalled(card.get());
    }

    /** Chooses the panel that the next terminal of the player opens with. */
    public static void setPendingExtendedUi(Player player, ExtendedUIType type) {
        WcwtToolkitStore.playerData(player).putInt(PENDING_PANEL_TAG, type.ordinal());
    }

    /** Drops a panel that no terminal has used, or it would open at some later time. */
    public static void clearPendingExtendedUi(Player player) {
        WcwtToolkitStore.playerData(player).remove(PENDING_PANEL_TAG);
    }

    private static ExtendedUIType takePendingExtendedUi(Player player) {
        int ordinal = WcwtToolkitStore.playerData(player).getInt(PENDING_PANEL_TAG);
        clearPendingExtendedUi(player);
        var types = ExtendedUIType.values();
        return ordinal >= 0 && ordinal < types.length ? types[ordinal] : ExtendedUIType.NONE;
    }

    @Override
    public int getSelectedPatternIndex() {
        return selectedPattern;
    }

    @Override
    public void setSelectedPatternIndex(int index) {
        selectedPattern = index;
    }

    // Settings

    public boolean isPatternManagementUploadEnabled() {
        return patternUpload.get();
    }

    public void setPatternManagementUploadEnabled(boolean enabled) {
        patternUpload.set(enabled);
    }

    public int getPatternManagementDisplayMode() {
        return providerDisplayMode.get();
    }

    public void setPatternManagementDisplayMode(int mode) {
        providerDisplayMode.set(mode);
    }

    public boolean isPatternManagementShowSlots() {
        return providerSlots.get();
    }

    public void setPatternManagementShowSlots(boolean showSlots) {
        providerSlots.set(showSlots);
    }

    public int getPatternManagementSearchMode() {
        return providerSearchMode.get();
    }

    public void setPatternManagementSearchMode(int mode) {
        providerSearchMode.set(mode);
    }

    public int getManualWorkspaceMode() {
        return workspaceMode.get();
    }

    public void setManualWorkspaceMode(int mode) {
        workspaceMode.set(mode);
    }

    public boolean isManualCraftingItemSubstitution() {
        return substituteItems.get();
    }

    public void setManualCraftingItemSubstitution(boolean substitute) {
        substituteItems.set(substitute);
    }

    public boolean isManualCraftingFluidSubstitution() {
        return substituteFluids.get();
    }

    public void setManualCraftingFluidSubstitution(boolean substitute) {
        substituteFluids.set(substitute);
    }

    public boolean isProcessingMaterialsMerge() {
        return mergeIngredients.get();
    }

    public void setProcessingMaterialsMerge(boolean merge) {
        mergeIngredients.set(merge);
    }

    public String getManualAnvilName() {
        return anvilName.get();
    }

    public void setManualAnvilName(@Nullable String name) {
        anvilName.set(name == null ? "" : name);
    }

    public boolean isTerminalCollapsed() {
        return collapsed.get();
    }

    public void setTerminalCollapsed(boolean collapse) {
        collapsed.set(collapse);
    }
}
