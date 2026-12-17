package com.lhy.wcwt.menu;

import appeng.helpers.patternprovider.PatternContainer;
import appeng.api.config.CopyMode;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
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
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.compat.CosmeticArmorReworkedBridge;
import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.compat.UselessModCompat;
import com.lhy.wcwt.compat.WcwtPolymorphCompat;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.helpers.ToolkitItemRules;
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
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.DataSlot;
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
                "com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu$ToolkitSlot",
                "com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu$WcwtCurioSlot",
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
    private final com.lhy.wcwt.drive.DriveSession driveSession = new com.lhy.wcwt.drive.DriveSession();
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

        addPlayerEquipmentSlots(ip);
        addCosmeticArmorSlots(ip);
        
        addCuriosSlots(ip);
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
        
        cellWorkbench.syncOptions();
        encoding.syncOptions();
        sync(() -> host.getCurrentExtendedUI().ordinal(), value -> {
            var panels = IExtendedUIHost.ExtendedUIType.values();
            host.setCurrentExtendedUI(value >= 0 && value < panels.length ? panels[value]
                    : IExtendedUIHost.ExtendedUIType.NONE);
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

    public void updatePatternPreviewIfInputsChanged(EncodingMode mode) {
        encoding.refreshPreview(mode);
    }

    private boolean isUpgradeLikeSemantic(@Nullable appeng.menu.SlotSemantic semantic) {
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
