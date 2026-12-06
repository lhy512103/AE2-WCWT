package com.lhy.wcwt;

import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.ids.AECreativeTabIds;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import appeng.hotkeys.HotkeyActions;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.locator.MenuLocators;
import com.lhy.wcwt.command.WcwtConfigCommands;
import com.lhy.wcwt.client.ModClientSetup;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.helpers.ExtendedUiUpgradeCards;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.hotkeys.WcwtMagnetHotkeyAction;
import com.lhy.wcwt.hotkeys.WcwtRestockHotkeyAction;
import com.lhy.wcwt.init.ModCreativeTabs;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.init.ModMenus;
import com.lhy.wcwt.item.WirelessComprehensiveWorkTerminalItem;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.locator.WcwtCurioLocator;
import com.lhy.wcwt.menu.locator.WcwtInventoryLocator;
import com.lhy.wcwt.menu.locator.WcwtToolkitItemLocator;
import com.lhy.wcwt.menu.locator.WcwtToolkitNetworkToolLocator;
import de.mari_023.ae2wtlib.AE2wtlib;
import de.mari_023.ae2wtlib.terminal.IUniversalWirelessTerminalItem;
import de.mari_023.ae2wtlib.wut.WUTHandler;
import com.lhy.wcwt.util.ResourceLocationCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(WcwtMod.MOD_ID)
public class WcwtMod {
    public static final String MOD_ID = "wcwt";
    public static final String WUT_TERMINAL_ID = "wireless_comprehensive_work_terminal";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final String BUILT_IN_1_21_STYLE_PACK = "wcwt_1_21_style";

    private static final ResourceKey<CreativeModeTab> AE2WTLIB_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocationCompat.id("ae2wtlib", "main"));

    @SuppressWarnings("removal")
    public WcwtMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        WcwtSlotSemantics.init();
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        modEventBus.addListener(this::registerUniversalTerminal);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(WcwtPacketsBootstrap::register);
        modEventBus.addListener(this::addCreativeTabItems);
        modEventBus.addListener(this::addBuiltinResourcePacks);
        MinecraftForge.EVENT_BUS.addListener(WcwtConfigCommands::register);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, WcwtServerConfig.SPEC, "wcwt-server.toml");
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, WcwtClientConfig.SPEC);
            ModClientSetup.init(modEventBus);
        });
    }

    private void registerUniversalTerminal(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ForgeRegistries.MENU_TYPES.getRegistryKey())) {
            return;
        }

        var wcwt = (WirelessComprehensiveWorkTerminalItem) ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        IUniversalWirelessTerminalItem universalWcwt = wcwt;
        WUTHandler.addTerminal(
                WUT_TERMINAL_ID,
                wcwt::openFromUniversalLocator,
                WirelessComprehensiveWorkTerminalMenuHost::new,
                ModMenus.WCWT_MENU.get(),
                universalWcwt,
                "wireless_wcwt_terminal",
                "item.wcwt.wireless_comprehensive_work_terminal");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        var wcwt = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        event.enqueueWork(() -> {
            MenuLocators.register(
                    WcwtInventoryLocator.class,
                    WcwtInventoryLocator::writeToPacket,
                    WcwtInventoryLocator::readFromPacket);
            MenuLocators.register(
                    WcwtCurioLocator.class,
                    WcwtCurioLocator::writeToPacket,
                    WcwtCurioLocator::readFromPacket);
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
            HotkeyActions.register(new WcwtRestockHotkeyAction(), "ae2wtlib_restock");
            HotkeyActions.register(new WcwtMagnetHotkeyAction(), "ae2wtlib_magnet");
            registerInventorySorterCompat();

            String groupKey = GuiText.WirelessTerminals.getTranslationKey();
            Upgrades.add(AEItems.ENERGY_CARD, wcwt, 10, groupKey);
            registerExternalUpgradeCard(wcwt, "ae2wtlib", "quantum_bridge_card", 1, groupKey, false);
            registerExternalUpgradeCard(wcwt, "ae2wtlib", "magnet_card", 1, groupKey, false);
            registerExternalUpgradeCard(wcwt, "ae2importexportcard", "import_card", 1, groupKey, true);
            registerExternalUpgradeCard(wcwt, "ae2importexportcard", "export_card", 1, groupKey, true);
            Upgrades.add(ModItems.ADVANCED_CODING_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.COSMETIC_ARMOR_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.CURIOS_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.TOOL_SLOTS_BOX_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.TOOLKIT_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD.get(), wcwt, 1, groupKey);
            Upgrades.add(ModItems.DRIVE_CARD.get(), wcwt, 1, groupKey);

            var wut = AE2wtlib.UNIVERSAL_TERMINAL;
            Upgrades.add(AEItems.ENERGY_CARD, wut, 10, groupKey);
            registerExternalUpgradeCard(wut, "ae2importexportcard", "import_card", 1, groupKey, true);
            registerExternalUpgradeCard(wut, "ae2importexportcard", "export_card", 1, groupKey, true);
            Upgrades.add(ModItems.ADVANCED_CODING_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.COSMETIC_ARMOR_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.CURIOS_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.TOOL_SLOTS_BOX_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.TOOLKIT_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD.get(), wut, 1, groupKey);
            Upgrades.add(ModItems.DRIVE_CARD.get(), wut, 1, groupKey);
        });
    }

    private void addBuiltinResourcePacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        event.addRepositorySource(packConsumer -> {
            var modFile = ModList.get().getModFileById(MOD_ID).getFile();
            var packPath = modFile.findResource("resourcepacks", BUILT_IN_1_21_STYLE_PACK);
            var pack = Pack.readMetaAndCreate(
                    "builtin/" + MOD_ID + "/" + BUILT_IN_1_21_STYLE_PACK,
                    Component.literal("AE2 WCWT 1.21 Style"),
                    false,
                    packId -> new PathPackResources(packId, true, packPath),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.BUILT_IN);
            if (pack != null) {
                packConsumer.accept(pack);
            }
        });
    }

    @SuppressWarnings("deprecation")
    private static void registerExternalUpgradeCard(Item host, String namespace, String path, int max, String groupKey,
            boolean quietIfMissing) {
        var card = BuiltInRegistries.ITEM.get(ResourceLocationCompat.id(namespace, path));
        if (card != null && card != Items.AIR) {
            Upgrades.add(card, host, max, groupKey);
            LOGGER.info("Registered compatible upgrade '{}:{}' (x{}) for WCWT", namespace, path, max);
        } else if (quietIfMissing) {
            LOGGER.debug("Optional upgrade '{}:{}' not present; skipping", namespace, path);
        } else {
            LOGGER.warn("Upgrade '{}:{}' not found at runtime; skipping registration", namespace, path);
        }
    }

    private static void registerInventorySorterCompat() {
        if (ModList.get().isLoaded("invtweaks")) {
            InterModComms.sendTo("invtweaks", "blacklist-screen",
                    () -> "com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen");
        }
    }

    private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (AECreativeTabIds.MAIN.equals(event.getTabKey()) || AE2WTLIB_TAB.equals(event.getTabKey())) {
            acceptTerminalVariants(event);
        }
    }

    public static ItemStack chargedTerminalStack() {
        var terminal = (WirelessComprehensiveWorkTerminalItem) ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        var charged = new ItemStack(terminal);
        terminal.injectAEPower(charged, terminal.getAEMaxPower(charged), Actionable.MODULATE);
        return charged;
    }

    public static void acceptTerminalVariants(CreativeModeTab.Output output) {
        output.accept(new ItemStack(ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get()));
        output.accept(chargedTerminalStack());
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.ADVANCED_CODING);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.COSMETIC_ARMOR);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.CURIOS);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.TOOL_SLOTS_BOX);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.TOOLKIT);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING);
        acceptExtendedUiUpgradeCard(output, IExtendedUIHost.ExtendedUIType.DRIVE);
    }

    private static void acceptExtendedUiUpgradeCard(CreativeModeTab.Output output,
            IExtendedUIHost.ExtendedUIType type) {
        var card = ExtendedUiUpgradeCards.cardFor(type);
        if (card != null && ExtendedUiUpgradeCards.isEnvironmentAvailable(type)) {
            output.accept(card);
        }
    }

    public static final class WcwtPacketsBootstrap {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void register(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) {
            event.enqueueWork(com.lhy.wcwt.network.WcwtPackets::register);
        }
    }
}
