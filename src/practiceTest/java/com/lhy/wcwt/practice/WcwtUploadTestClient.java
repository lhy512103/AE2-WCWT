package com.lhy.wcwt.practice;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.client.gui.widgets.AECheckbox;
import appeng.menu.SlotSemantics;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeRecipeView;
import com.lhy.wcwt.compat.emi.WcwtEmiPractice;
import com.lhy.wcwt.compat.jei.WcwtJeiPractice;
import com.lhy.wcwt.compat.plus.PlusMapping;
import com.lhy.wcwt.compat.plus.PlusPatternUploadApi;
import com.lhy.wcwt.compat.plus.PlusPresence;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.network.PatternProviderListPacket;
import dev.emi.emi.runtime.EmiReloadManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.lhy.wcwt.practice.WcwtPracticeClientTest.*;

/** Exercises the regular terminal and recipe transfer outside the tutorial dimension. */
@EventBusSubscriber(modid = WcwtMod.MOD_ID, value = Dist.CLIENT)
public final class WcwtUploadTestClient {
    private static final int PORT = Integer.getInteger("wcwt.uploadTestPort", 0);
    private static final String OPTION = "autoFillPatternProviderSearchOnRecipeTransfer";
    private static final ResourceLocation COPPER_RECIPE = ResourceLocation.withDefaultNamespace("copper_ingot_from_smelting_raw_copper");
    private static final List<String> failures = new ArrayList<>();
    private static int phase;
    private static int ticks;
    private static int phaseStart;
    private static boolean done;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) throws Exception {
        if (!WcwtUploadTestServer.ENABLED || done) {
            return;
        }
        var mc = Minecraft.getInstance();
        try {
            if (++ticks - phaseStart > 1200) {
                throw new AssertionError("Timed out in phase " + phase + " with screen " + mc.screen);
            }
            if (ticks - phaseStart > 8) {
                drive(mc);
            }
        } catch (Exception | AssertionError failure) {
            finish(mc, "FAIL phase " + phase + ": " + failure);
        }
    }

    private static void drive(Minecraft mc) throws Exception {
        var terminal = mc.screen instanceof WirelessComprehensiveWorkTerminalScreen screen ? screen : null;
        String furnace = Blocks.FURNACE.getName().getString();
        switch (phase) {
            case 0 -> {
                if (!(mc.screen instanceof TitleScreen)) return;
                require(PlusPresence.available(), "Client is missing ExtendedAE Plus");
                require(PlusPatternUploadApi.effectiveUniqueUploadEnabled(), "EAEP unique upload is off");
                require(!WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer(), "Early fill defaults to on");
                require(!furnace.equals("Furnace"), "Test needs a client language other than English");
                if (PORT != 0) {
                    var address = new ServerAddress("127.0.0.1", PORT);
                    var data = new ServerData("WCWT upload test", "127.0.0.1:" + PORT, ServerData.Type.OTHER);
                    ConnectScreen.startConnecting(mc.screen, mc, address, data, false, null);
                } else {
                    var settings = new LevelSettings("WCWT upload test", GameType.SURVIVAL, false,
                            Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel("upload-test", settings,
                            new WorldOptions(42, false, false), registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                    .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
                }
                next();
            }
            case 1 -> {
                if (mc.screen == null && mc.player != null
                        && mc.player.getMainHandItem().is(ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get())) {
                    require((mc.getSingleplayerServer() == null) == (PORT != 0), "Connected to the wrong server type");
                    WcwtClientConfig.markGuideTopicSeen("practice_intro");
                    PlusMapping.addOrUpdateRecipeTypeMapping("minecraft:smelting", furnace);
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    next();
                }
            }
            case 2 -> {
                if (terminal == null || providers(terminal).isEmpty()) return;
                require(providers(terminal).size() == 1 && providers(terminal).getFirst().group().name().getString().equals(furnace),
                        "Expected one provider named " + furnace + ", got " + providers(terminal));
                require(terminal.getMenu().isPatternManagementUploadEnabled(), "WCWT upload is off");
                var blanks = terminal.getMenu().slots.stream()
                        .filter(slot -> slot.container == mc.player.getInventory() && slot.getContainerSlot() == 3
                                && slot.isActive()).findFirst().orElseThrow();
                clickSlot(mc, terminal, blanks);
                clickSlot(mc, terminal, terminal.getMenu().getSlots(SlotSemantics.BLANK_PATTERN).getFirst());
                next();
            }
            case 3, 10 -> {
                if (terminal == null || !terminal.getMenu().getSlots(SlotSemantics.BLANK_PATTERN).getFirst().hasItem()
                        || (ModList.get().isLoaded("emi") && !EmiReloadManager.isLoaded())) return;
                search(terminal).setValue("");
                openExactRecipe(recipe(phase == 3));
                next();
            }
            case 4, 11, 15 -> {
                var page = phase == 15 ? (ModList.get().isLoaded("emi") ? WcwtEmiPractice.page(mc.screen, COPPER_RECIPE)
                        : WcwtJeiPractice.page(mc.screen, COPPER_RECIPE))
                        : WcwtPracticeRecipeView.page(mc.screen, recipe(phase == 4));
                if (page == null || page.transfer() == null) return;
                clickRect(mc, page.transfer());
                next();
            }
            case 5, 12, 16 -> {
                if (terminal == null || terminal.getMenu().getPatternEncodingMode() != EncodingMode.PROCESSING
                        || terminal.getMenu().practiceEncodingOutputs().isEmpty()) return;
                boolean early = phase != 5;
                String captured = PlusPatternUploadApi.peekLastProviderSearchKey();
                require(captured != null && !captured.isBlank(), "Recipe transfer did not capture a search term");
                require(search(terminal).getValue().equals(early ? captured : ""),
                        "Provider Search after transfer is " + search(terminal).getValue() + " with early fill " + early);
                clickWidget(mc, terminal, "encodePatternButton");
                require(!search(terminal).getValue().isBlank(), "Encoding did not fill Provider Search");
                next();
            }
            case 6, 13 -> {
                if (terminal == null) return;
                var expected = phase == 6 ? Items.IRON_INGOT : Items.GOLD_INGOT;
                var hasPattern = providers(terminal).stream().flatMap(entry -> entry.slots().values().stream())
                        .map(stack -> PatternDetailsHelper.decodePattern(stack, mc.level))
                        .anyMatch(details -> details != null && details.getPrimaryOutput().what()
                                .equals(appeng.api.stacks.AEItemKey.of(expected)));
                if (!hasPattern && ticks - phaseStart <= 40) return;
                if (!hasPattern) failures.add("Provider did not receive " + expected);
                if (phase == 6) {
                    clickWidget(mc, terminal, "wirelessTerminalSettingsButton");
                    next();
                } else if (failures.isEmpty()) {
                    next();
                } else {
                    finish(mc, "FAIL " + String.join("; ", failures));
                }
            }
            case 7, 9 -> {
                if (terminal != null || mc.screen == null) return;
                var checkbox = (AECheckbox) field(mc.screen, OPTION);
                require(checkbox.isSelected() == (phase == 9), "Wireless settings checkbox selection was not saved");
                if (phase == 7) {
                    click(mc, checkbox.getX() + 6, checkbox.getY() + 6);
                    require(WcwtClientConfig.autoFillPatternProviderSearchOnRecipeTransfer(), "Checkbox did not update config");
                    closeSettings(mc);
                    next();
                } else {
                    closeSettings(mc);
                    next();
                }
            }
            case 8 -> {
                if (terminal == null) return;
                clickWidget(mc, terminal, "wirelessTerminalSettingsButton");
                next();
            }
            case 14 -> {
                if (terminal == null || providers(terminal).size() != 2) return;
                require(providers(terminal).stream().allMatch(entry -> entry.group().name().getString().contains(furnace)),
                        "Both providers should match the localized query");
                search(terminal).setValue("");
                openSmeltingRecipe(COPPER_RECIPE);
                next();
            }
            case 17 -> {
                if (terminal == null) return;
                var output = terminal.getMenu().getSlots(SlotSemantics.ENCODED_PATTERN).getFirst().getItem();
                var pattern = PatternDetailsHelper.decodePattern(output, mc.level);
                if (pattern != null && pattern.getPrimaryOutput().what().equals(appeng.api.stacks.AEItemKey.of(Items.COPPER_INGOT))) {
                    finish(mc, "PASS default delayed fill, wireless setting, early fill, two unique uploads, and ambiguous upload blocked");
                }
            }
            default -> throw new AssertionError("Unknown phase " + phase);
        }
    }

    private static WcwtPracticeStep recipe(boolean iron) {
        return iron ? WcwtPracticeStep.TRANSFER_IRON : WcwtPracticeStep.TRANSFER_GOLD;
    }

    private static void closeSettings(Minecraft mc) throws Exception {
        var back = mc.screen.children().stream().filter(appeng.client.gui.widgets.TabButton.class::isInstance)
                .map(AbstractWidget.class::cast).findFirst().orElseThrow();
        click(mc, back.getX() + 7, back.getY() + 7);
    }

    @SuppressWarnings("unchecked")
    private static List<PatternProviderListPacket.Entry> providers(WirelessComprehensiveWorkTerminalScreen screen)
            throws ReflectiveOperationException {
        var field = screen.getClass().getDeclaredField("patternProviders");
        field.setAccessible(true);
        return (List<PatternProviderListPacket.Entry>) field.get(screen);
    }

    private static EditBox search(WirelessComprehensiveWorkTerminalScreen screen) throws Exception {
        return (EditBox) field(screen, "patternManageSearchField");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void next() {
        WcwtMod.LOGGER.info("WCWT upload test finished phase {}", phase++);
        phaseStart = ticks;
    }

    private static void finish(Minecraft mc, String result) throws Exception {
        done = true;
        Files.writeString(Path.of("upload-test-result.txt"), result);
        WcwtMod.LOGGER.info("WCWT upload test: {}", result);
        mc.stop();
    }
}
