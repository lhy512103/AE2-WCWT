package com.lhy.wcwt;

import appeng.api.features.GridLinkables;
import appeng.api.ids.AECreativeTabIds;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import appeng.hotkeys.HotkeyActions;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.items.tools.powered.powersink.PoweredItemCapabilities;
import appeng.menu.locator.MenuLocators;
import com.lhy.wcwt.init.ModAttachments;
import com.lhy.wcwt.init.ModComponents;
import com.lhy.wcwt.init.ModCreativeTabs;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.init.ModMenus;
import com.lhy.wcwt.init.ModRecipes;
import com.lhy.wcwt.hotkeys.WcwtMagnetHotkeyAction;
import com.lhy.wcwt.hotkeys.WcwtStowHotkeyAction;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.item.WirelessComprehensiveWorkTerminalItem;
import com.lhy.wcwt.menu.locator.WcwtToolkitItemLocator;
import com.lhy.wcwt.menu.locator.WcwtToolkitNetworkToolLocator;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.compat.WcwtCuriosCompat;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.command.WcwtCommands;
import de.mari_023.ae2wtlib.api.AE2wtlibAPI;
import de.mari_023.ae2wtlib.api.gui.Icon;
import de.mari_023.ae2wtlib.api.registration.AddTerminalEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import com.lhy.wcwt.config.WcwtServerConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(WcwtMod.MOD_ID)
public class WcwtMod {
    public static final String MOD_ID = "wcwt";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final ResourceKey<CreativeModeTab> AE2WTLIB_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("ae2wtlib", "main"));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public WcwtMod(IEventBus modEventBus, ModContainer modContainer) {
        WcwtSlotSemantics.init();
        ModComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        AddTerminalEvent.register(event -> {
            var terminalItem = ModItems.registerWirelessComprehensiveWorkTerminal();
            event.builder(
                            "wcwt",
                            (item, player, locator, returnToMainMenu) -> new WirelessComprehensiveWorkTerminalMenuHost(
                                    item,
                                    player,
                                    locator,
                                    returnToMainMenu),
                            ModMenus.WCWT_MENU_TYPE,
                            terminalItem,
                            Icon.CRAFTING)
                    .hotkeyName("wireless_wcwt_terminal")
                    .upgradeCount(WirelessComprehensiveWorkTerminalItem.UPGRADE_INVENTORY_SIZE)
                    .addTerminal();
        });
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreativeTabItems);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::addBuiltInPacks);
        NeoForge.EVENT_BUS.addListener(WcwtCommands::register);
        modContainer.registerConfig(ModConfig.Type.CLIENT, WcwtClientConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, WcwtServerConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MenuLocators.register(
                    WcwtToolkitNetworkToolLocator.class,
                    WcwtToolkitNetworkToolLocator::writeToPacket,
                    WcwtToolkitNetworkToolLocator::readFromPacket);
            MenuLocators.register(
                    WcwtToolkitItemLocator.class,
                    WcwtToolkitItemLocator::writeToPacket,
                    WcwtToolkitItemLocator::readFromPacket);
            GridLinkables.register(
                    ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get(),
                    WirelessTerminalItem.LINKABLE_HANDLER);
            HotkeyActions.register(new WcwtMagnetHotkeyAction(), "ae2wtlib_magnet");
            HotkeyActions.register(new WcwtStowHotkeyAction(), "ae2wtlib_stow");
            registerInventorySorterCompat();
            WcwtCuriosCompat.registerPredicates();

            // 给 WCWT 物品注册兼容的升级卡。
            // 不注册的话 ScrollingUpgradesPanel 的"可用升级"为空，槽位 isItemValid 也会拒绝任何卡。
            //
            // ───── 自定义升级卡列表 ─────
            // 想增减升级卡或调整数量，直接改下面这几行：
            //   Upgrades.add(<升级卡 Item>, wcwt, <最大数量>, groupKey);
            // 升级卡 Item 的取法：
            //   - AE2 原生：appeng.core.definitions.AEItems.<名称>（如 ENERGY_CARD / CRAFTING_CARD / INVERTER_CARD / FUZZY_CARD ...）
            //   - WTLib 的卡（QUANTUM_BRIDGE_CARD / MAGNET_CARD）：用 registerExternalUpgradeCard(...) 按 ResourceLocation 查找。
            //   - ae2importexportcard（输入卡 / 输出卡）：直接引用其 ModItems.IMPORT_CARD/EXPORT_CARD（需 compileOnly 依赖），模组未安装时跳过。
            // 注意：所有升级卡的最大数量之和不能超过 WirelessComprehensiveWorkTerminalItem.UPGRADE_INVENTORY_SIZE（当前 20），
            //       超出会导致后注册的升级显示不全。改这个上限去 WirelessComprehensiveWorkTerminalItem 里改 UPGRADE_INVENTORY_SIZE 常量。
            var wcwt = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
            var wut = AE2wtlibAPI.getWUT();
            String groupKey = GuiText.WirelessTerminals.getTranslationKey();
            Upgrades.add(AEItems.ENERGY_CARD, wcwt, 10, groupKey);                              // 能源卡 ×10
            registerExternalUpgradeCard(wcwt, ResourceLocation.fromNamespaceAndPath("ae2wtlib", "quantum_bridge_card"), 1, null, false); // 量子桥卡 ×1
            registerExternalUpgradeCard(wcwt, "ae2wtlib", "magnet_card", 1, groupKey, false); // 磁力卡 ×1
            if (ModList.get().isLoaded("ae2importexportcard")) {
                // 输入/输出卡是第三方模组（com.ultramega.ae2importexportcard）的物品，直接引用其注册表项，
                // 不再用 ResourceLocation 反查 + namespace/path 字符串匹配。
                Upgrades.add(com.ultramega.ae2importexportcard.registry.ModItems.IMPORT_CARD.get(), wcwt, 1, groupKey); // 输入卡 ×1
                Upgrades.add(com.ultramega.ae2importexportcard.registry.ModItems.EXPORT_CARD.get(), wcwt, 1, groupKey); // 输出卡 ×1
            }
            Upgrades.add(ModItems.ADVANCED_CODING_CARD, wcwt, 1, groupKey);
            if (WcwtOptionalFeatureGates.isCosmeticArmorAvailable()) {
                Upgrades.add(ModItems.COSMETIC_ARMOR_CARD, wcwt, 1, groupKey);
            }
            if (WcwtOptionalFeatureGates.isCuriosAvailable()) {
                Upgrades.add(ModItems.CURIOS_CARD, wcwt, 1, groupKey);
            }
            Upgrades.add(ModItems.TOOL_SLOTS_BOX_CARD, wcwt, 1, groupKey);
            Upgrades.add(ModItems.TOOLKIT_CARD, wcwt, 1, groupKey);
            Upgrades.add(ModItems.DRIVE_CARD, wcwt, 1, groupKey);
            if (WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable()) {
                Upgrades.add(ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD, wcwt, 1, groupKey);
            }

            // WUT 的当前终端模式仍由 WUT 物品承载，因此 WCWT 专属卡也必须注册到 WUT。
            Upgrades.add(ModItems.ADVANCED_CODING_CARD, wut, 1, groupKey);
            if (WcwtOptionalFeatureGates.isCosmeticArmorAvailable()) {
                Upgrades.add(ModItems.COSMETIC_ARMOR_CARD, wut, 1, groupKey);
            }
            if (WcwtOptionalFeatureGates.isCuriosAvailable()) {
                Upgrades.add(ModItems.CURIOS_CARD, wut, 1, groupKey);
            }
            Upgrades.add(ModItems.TOOL_SLOTS_BOX_CARD, wut, 1, groupKey);
            Upgrades.add(ModItems.TOOLKIT_CARD, wut, 1, groupKey);
            Upgrades.add(ModItems.DRIVE_CARD, wut, 1, groupKey);
            if (WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable()) {
                Upgrades.add(ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD, wut, 1, groupKey);
            }
        });
    }

    private void addBuiltInPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            event.addPackFinders(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "resourcepacks/dark_ae_ui"),
                    PackType.CLIENT_RESOURCES,
                    Component.translatable("pack.wcwt.dark_ae_ui"),
                    PackSource.BUILT_IN,
                    false,
                    Pack.Position.TOP);
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new PoweredItemCapabilities(stack,
                        (WirelessComprehensiveWorkTerminalItem) ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get()),
                ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get());
    }

    /**
     * @param quietIfMissing 为 true 时物品缺失只打 debug（可选兼容模组）；为 false 时打 warn（预期存在的资源）。
     */
    private static void registerExternalUpgradeCard(Item host, String namespace, String path, int max, String groupKey,
            boolean quietIfMissing) {
        registerExternalUpgradeCard(host, ResourceLocation.fromNamespaceAndPath(namespace, path), max, groupKey,
                quietIfMissing);
    }

    private static void registerExternalUpgradeCard(Item host, ResourceLocation cardId, int max, String groupKey,
            boolean quietIfMissing) {
        var card = BuiltInRegistries.ITEM.get(cardId);
        if (card != null && card != Items.AIR) {
            Upgrades.add(card, host, max, groupKey);
            LOGGER.info("Registered compatible upgrade '{}' (×{}) for WCWT", cardId, max);
        } else if (quietIfMissing) {
            LOGGER.debug("Optional upgrade '{}' not present; skipping", cardId);
        } else {
            LOGGER.warn("Upgrade '{}' not found at runtime; skipping registration", cardId);
        }
    }

    private static void registerInventorySorterCompat() {
        if (ModList.get().isLoaded("invtweaks")) {
            InterModComms.sendTo("invtweaks", "blacklist-screen",
                    () -> "com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen");
            LOGGER.info("Registered InvTweaksRefoxed screen blacklist for WCWT");
        }
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (AECreativeTabIds.MAIN.equals(event.getTabKey())) {
            ModCreativeTabs.addWcwtItems(event, true);
        } else if (AE2WTLIB_TAB.equals(event.getTabKey())) {
            // AE2WTLib already inserts registered terminals into this tab.
            // Adding the base WCWT stack here would violate NeoForge's duplicate-entry check.
            ModCreativeTabs.addWcwtItems(event, false);
        }
    }
}
