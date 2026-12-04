package com.lhy.wcwt.practice;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.common.RepoSlot;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WcwtPracticeClient;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.widget.RecipeFillButtonWidget;
import dev.emi.emi.screen.RecipeScreen;
import dev.emi.emi.screen.WidgetGroup;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.gui.recipes.RecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Runs only in the opt-in Gradle development client, with a fresh integrated-server world. */
@EventBusSubscriber(modid = WcwtMod.MOD_ID, value = Dist.CLIENT)
public final class WcwtPracticeClientTest {
    private static final boolean BASIC = Boolean.getBoolean("wcwt.practiceBasic");
    private static int phase;
    private static int tick;
    private static int lastAction;
    private static boolean worldRequested;
    private static boolean seededPlayer;
    private static boolean done;
    private static Vec3 returnPosition;
    private static CompletableFuture<Set<AEItemKey>> patternOutputs;
    private static CompletableFuture<Boolean> roomCleared;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("wcwt.practiceTest") || done) {
            return;
        }
        var mc = Minecraft.getInstance();
        try {
            if (++tick > 4800) {
                throw new AssertionError("Timed out at test phase " + phase + ", lesson " + WcwtPracticeClient.state());
            }
            if (phase > 0 && tick - lastAction > 500) {
                throw new AssertionError("Stalled at phase " + phase + ", lesson " + WcwtPracticeClient.state()
                        + ", screen " + mc.screen + (mc.screen instanceof WirelessComprehensiveWorkTerminalScreen terminal
                        ? ", provider rows " + providerNames(terminal) + ", source " + search(terminal) : ""));
            }
            if (!worldRequested && mc.screen instanceof TitleScreen) {
                worldRequested = true;
                if (BASIC) {
                    var mods = ModList.get();
                    check(!mods.isLoaded("extendedae_plus") && !mods.isLoaded("jei") && !mods.isLoaded("emi"),
                            "Basic practice must run without optional recipe integrations");
                }
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(5);
                var settings = new LevelSettings("WCWT practice test", GameType.CREATIVE, false,
                        Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("practice-test", settings,
                        new WorldOptions(42, false, false), registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
                return;
            }
            if (phase == 28 && mc.screen instanceof BackupConfirmScreen) {
                pressButton(mc, net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString());
                return;
            }
            if (phase == 28 && mc.screen instanceof TitleScreen) {
                mc.createWorldOpenFlows().openWorld("practice-test", () -> {
                    throw new AssertionError("Test world did not reopen after disconnect");
                });
                return;
            }
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null
                    || tick - lastAction < 6) {
                return;
            }
            if (!seededPlayer) {
                seededPlayer = true;
                mc.getSingleplayerServer().execute(() -> {
                    var p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    var room = new WcwtPracticeRoom(p.serverLevel(), new BlockPos(0, 80, 0));
                    p.serverLevel().getChunkAt(room.origin());
                    room.build();
                    room.provision(p);
                    room.teleportHere(p);
                    var inv = p.getInventory();
                    inv.getItem(0).remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
                    for (int slot = 1; slot <= 3; slot++) {
                        inv.setItem(slot, ItemStack.EMPTY);
                    }
                    inv.setItem(4, new ItemStack(Items.DIAMOND, 7));
                    inv.setItem(40, new ItemStack(Items.SHIELD));
                    inv.selected = 0;
                    p.containerMenu.broadcastChanges();
                });
                return;
            }
            drive(mc);
        } catch (Throwable failure) {
            WcwtMod.LOGGER.error("WCWT practice client test failed at phase {}", phase, failure);
            finish(mc, "FAIL phase " + phase + ": " + failure);
        }
    }

    private static void drive(Minecraft mc) throws Exception {
        var state = WcwtPracticeClient.state();
        var terminal = mc.screen instanceof WirelessComprehensiveWorkTerminalScreen screen ? screen : null;
        switch (phase) {
            case 0 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen) {
                    advance();
                } else if (mc.player.getInventory().getItem(4).getCount() == 7 && mc.player.getY() > 79) {
                    returnPosition = mc.player.position();
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    lastAction = tick;
                }
            }
            case 1 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen) {
                    pressGuide(mc, "start");
                    advance();
                }
            }
            case 2 -> {
                if (WcwtPracticeClient.inRoom() && state.step() == WcwtPracticeStep.TAKE_LOG) {
                    check(mc.player.getInventory().getItem(4).isEmpty(), "Practice contains original inventory");
                    if (terminal == null && mc.screen == null) {
                        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                        lastAction = tick;
                    } else if (terminal != null) {
                        advance();
                    }
                }
            }
            case 3 -> {
                if (terminal != null) {
                    var log = AEItemKey.of(Items.OAK_LOG);
                    var repo = terminal.getMenu().slots.stream().filter(RepoSlot.class::isInstance)
                            .map(RepoSlot.class::cast).filter(s -> s.getEntry() != null
                                    && log.equals(s.getEntry().getWhat())).findFirst().orElse(null);
                    if (repo != null) {
                        clickSlot(mc, terminal, repo);
                        clickSlot(mc, terminal, playerSlot(mc, terminal, 10));
                        advance();
                    }
                }
            }
            case 4 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.RETURN_LOG) {
                    var log = terminal.getMenu().slots.stream().filter(s -> s.container == mc.player.getInventory()
                            && s.getItem().is(Items.OAK_LOG)).findFirst().orElseThrow();
                    mc.gameMode.handleInventoryMouseClick(terminal.getMenu().containerId, log.index, 0,
                            ClickType.QUICK_MOVE, mc.player);
                    advance();
                }
            }
            case 5 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.FILL_INPUT) {
                    clickWidget(mc, terminal, "tabProcessing");
                    advance();
                }
            }
            case 6 -> {
                if (terminal != null && terminal.getMenu().getPatternEncodingMode() == appeng.parts.encoding.EncodingMode.PROCESSING) {
                    fillGhost(mc, terminal, 1, terminal.getMenu().getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS).getFirst());
                    advance();
                }
            }
            case 7 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.FILL_OUTPUT) {
                    fillGhost(mc, terminal, 2, terminal.getMenu().getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_OUTPUTS).getFirst());
                    advance();
                }
            }
            case 8 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.ENCODE_MANUAL) {
                    var blank = terminal.getMenu().getSlots(SlotSemantics.BLANK_PATTERN).getFirst();
                    clickSlot(mc, terminal, playerSlot(mc, terminal, 3));
                    clickSlot(mc, terminal, blank);
                    clickWidget(mc, terminal, "encodePatternButton");
                    advance();
                }
            }
            case 9 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.UPLOAD_MANUAL) {
                    clickRect(mc, (net.minecraft.client.renderer.Rect2i) call(terminal, "practiceUploadTarget"));
                    advance();
                }
            }
            case 10 -> {
                if (BASIC && state.step() == WcwtPracticeStep.FINISHED_BASIC) {
                    phase = 20;
                } else if (!BASIC && terminal != null && state.step() == WcwtPracticeStep.ENABLE_UPLOAD) {
                    clickManagement(mc, terminal, "patternManagementAutoUploadButton");
                    advance();
                }
            }
            case 11, 14, 17 -> {
                var needed = phase == 11 ? WcwtPracticeStep.TRANSFER_IRON
                        : phase == 14 ? WcwtPracticeStep.TRANSFER_GOLD : WcwtPracticeStep.TRANSFER_AGAIN;
                if (terminal != null && state.step() == needed && openRecipe(phase == 11 ? "iron" : "gold")) {
                    advance();
                }
            }
            case 12, 15, 18 -> {
                if (clickRecipeTransfer(mc)) {
                    advance();
                }
            }
            case 13, 19 -> {
                var needed = phase == 13 ? WcwtPracticeStep.ENCODE_IRON : WcwtPracticeStep.ENCODE_GOLD;
                if (terminal != null && state.step() == needed && providerNames(terminal).contains(state.target())) {
                    check(search(terminal).equals(WcwtPractice.SMELTING_KEY), "Recipe transfer did not fill Provider Search");
                    clickWidget(mc, terminal, "encodePatternButton");
                    advance();
                }
            }
            case 16 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.SAVE_MAPPING
                        && providerNames(terminal).isEmpty()) {
                    check(search(terminal).equals(WcwtPractice.SMELTING_KEY), "Missing mapping did not retain the source key");
                    var field = (EditBox) field(terminal, "patternManageMappingField");
                    click(mc, field.getX() + 4, field.getY() + 4);
                    for (char character : WcwtPracticeRoom.SECOND_PROVIDER.toCharArray()) {
                        terminal.charTyped(character, 0);
                    }
                    check(field.getValue().equals(WcwtPracticeRoom.SECOND_PROVIDER), "Could not type in Mapping Edit");
                    clickManagement(mc, terminal, "patternManagementAddButton");
                    advance();
                }
            }
            case 20 -> {
                var finished = BASIC ? WcwtPracticeStep.FINISHED_BASIC : WcwtPracticeStep.FINISHED;
                if (terminal != null && state.step() == finished) {
                    var server = mc.getSingleplayerServer();
                    patternOutputs = server.submit(() -> {
                        var practice = server.getLevel(WcwtPractice.DIMENSION);
                        var room = new WcwtPracticeRoom(practice, new BlockPos(0, 80, 0));
                        var outputs = new HashSet<AEItemKey>();
                        for (ItemStack pattern : room.provider().getLogic().getPatternInv()) {
                            var encoded = PatternDetailsHelper.decodePattern(pattern, practice);
                            if (encoded != null && encoded.getPrimaryOutput().what() instanceof AEItemKey item) {
                                outputs.add(item);
                            }
                        }
                        var furnace = (net.minecraft.world.Container) practice.getBlockEntity(room.providerPos().south());
                        furnace.setItem(0, new ItemStack(Items.RAW_COPPER, 4));
                        return outputs;
                    });
                    clickWidget(mc, terminal, "onboardingGuideButton");
                    advance();
                }
            }
            case 21 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen && patternOutputs.isDone()) {
                    var copper = AEItemKey.of(Items.COPPER_INGOT);
                    var expected = BASIC ? Set.of(copper) : Set.of(copper,
                            AEItemKey.of(Items.IRON_INGOT), AEItemKey.of(Items.GOLD_INGOT));
                    check(patternOutputs.join().equals(expected), "Unexpected server-side provider contents: " + patternOutputs.join());
                    pressGuide(mc, "exit");
                    advance();
                }
            }
            case 22 -> {
                if (restored(mc)) {
                    var server = mc.getSingleplayerServer();
                    roomCleared = server.submit(() -> {
                        var level = server.getLevel(WcwtPractice.DIMENSION);
                        var room = new WcwtPracticeRoom(level, new BlockPos(0, 80, 0));
                        return level.isEmptyBlock(room.drive()) && level.isEmptyBlock(room.providerPos())
                                && level.isEmptyBlock(room.providerPos().south())
                                && level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                                        room.bounds().inflate(1)).isEmpty();
                    });
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    advance();
                }
            }
            case 23 -> {
                if (terminal != null && roomCleared.isDone()) {
                    check(roomCleared.join(), "Used devices or loose supplies survived leaving practice");
                    clickWidget(mc, terminal, "onboardingGuideButton");
                    advance();
                }
            }
            case 24 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen) {
                    pressGuide(mc, "start");
                    advance();
                }
            }
            case 25 -> {
                if (WcwtPracticeClient.inRoom() && state.step() == WcwtPracticeStep.TAKE_LOG) {
                    if (terminal != null) {
                        check(providerNames(terminal).stream().noneMatch(WcwtPracticeRoom.SECOND_PROVIDER::equals),
                                "Renamed provider survived re-entry");
                        check(mc.player.getInventory().getItem(3).getCount() == 16, "Re-entry did not restock blank patterns");
                        clickWidget(mc, terminal, "onboardingGuideButton");
                        advance();
                    } else if (mc.screen == null) {
                        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                        lastAction = tick;
                    }
                }
            }
            case 26 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen) {
                    pressGuide(mc, "reset");
                    advance();
                }
            }
            case 27 -> {
                if (mc.screen == null && state.step() == WcwtPracticeStep.TAKE_LOG) {
                    check(mc.player.getInventory().getItem(3).getCount() == 16, "Reset did not restock blank patterns");
                    mc.setScreen(new PauseScreen(true));
                } else if (mc.screen instanceof PauseScreen) {
                    advance();
                    pressButton(mc, net.minecraft.network.chat.Component.translatable("menu.returnToMenu").getString());
                }
            }
            case 28 -> {
                if (restored(mc)) {
                    finish(mc, BASIC ? "PASS storage, manual upload, basic lesson completion, exit, reset, and reconnect recovery"
                            : "PASS storage, manual upload, recipe transfers, zero-match mapping, automatic uploads, exit, reset, and reconnect recovery");
                }
            }
            default -> throw new AssertionError("Unknown test phase " + phase);
        }
    }

    private static boolean restored(Minecraft mc) {
        if (!mc.level.dimension().equals(Level.OVERWORLD) || !mc.player.getInventory().getItem(4).is(Items.DIAMOND)) {
            return false;
        }
        check(mc.player.getInventory().getItem(4).getCount() == 7, "Original stack count changed");
        check(mc.player.getInventory().getItem(40).is(Items.SHIELD), "Offhand not restored");
        check(mc.player.getInventory().getItem(0).getItem() == ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get(),
                "Original terminal not restored");
        check(mc.player.getInventory().getItem(1).isEmpty(), "Practice material escaped");
        check(mc.player.position().distanceTo(returnPosition) < 2, "Original location not restored");
        check(mc.gameMode.getPlayerMode() == GameType.CREATIVE, "Original game mode not restored");
        return true;
    }

    private static boolean openRecipe(String metal) throws Exception {
        var id = ResourceLocation.withDefaultNamespace(metal + "_ingot_from_smelting_raw_" + metal);
        if (ModList.get().isLoaded("emi")) {
            var recipe = EmiApi.getRecipeManager().getRecipe(id);
            if (recipe == null) return false;
            EmiApi.displayRecipe(recipe);
        } else {
            var internal = Class.forName("mezz.jei.common.Internal");
            var runtime = (mezz.jei.api.runtime.IJeiRuntime) internal.getMethod("getJeiRuntime").invoke(null);
            if (runtime == null) return false;
            var manager = runtime.getRecipeManager();
            var recipe = manager.createRecipeLookup(RecipeTypes.SMELTING).get()
                    .filter(r -> r.id().equals(id)).findFirst().orElse(null);
            if (recipe == null) return false;
            var gui = (RecipesGui) runtime.getGuiRuntime().getRecipesGui();
            gui.showRecipes(manager.getRecipeCategory(RecipeTypes.SMELTING), List.of(recipe), List.of());
        }
        return true;
    }

    private static boolean clickRecipeTransfer(Minecraft mc) throws Exception {
        if (ModList.get().isLoaded("emi")) {
            if (!(mc.screen instanceof RecipeScreen recipes)) return false;
            for (var group : (List<?>) field(recipes, "currentPage")) {
                var widgets = (WidgetGroup) group;
                for (var widget : widgets.widgets) {
                    if (widget instanceof RecipeFillButtonWidget) {
                        var bounds = widget.getBounds();
                        click(mc, widgets.x + bounds.x() + bounds.width() / 2, widgets.y + bounds.y() + bounds.height() / 2);
                        return true;
                    }
                }
            }
        } else if (mc.screen instanceof RecipesGui recipes && !recipes.getVisibleRecipeLayouts().isEmpty()) {
            var recipe = recipes.getVisibleRecipeLayouts().getFirst();
            var layout = recipe.getRect();
            var button = recipe.getRecipeTransferButtonArea();
            click(mc, layout.getX() + button.getX() + button.getWidth() / 2,
                    layout.getY() + button.getY() + button.getHeight() / 2);
            return true;
        }
        return false;
    }

    private static List<String> providerNames(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        var rows = (List<?>) field(terminal, "patternManagementRows");
        var result = new java.util.ArrayList<String>();
        for (Object row : rows) {
            if (row.getClass().getSimpleName().equals("PatternManagementHeaderRow")) {
                var entry = (com.lhy.wcwt.network.PatternProviderListPacket.Entry) call(row, "firstEntry");
                result.add(entry.group().name().getString());
            }
        }
        return result;
    }

    private static String search(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        return ((EditBox) field(terminal, "patternManageSearchField")).getValue();
    }

    private static void fillGhost(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, int i, Slot ghost) throws Exception {
        var slot = playerSlot(mc, terminal, i);
        clickSlot(mc, terminal, slot);
        clickSlot(mc, terminal, ghost);
        clickSlot(mc, terminal, slot);
    }

    private static Slot playerSlot(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, int i) {
        return terminal.getMenu().slots.stream().filter(s -> s.container == mc.player.getInventory()
                && s.getContainerSlot() == i && s.isActive()).findFirst().orElseThrow();
    }

    private static void clickSlot(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, Slot slot) throws Exception {
        click(mc, terminal.getGuiLeft() + slot.x + 8, terminal.getGuiTop() + slot.y + 8);
    }

    private static void pressGuide(Minecraft mc, String key) throws Exception {
        pressButton(mc, net.minecraft.network.chat.Component.translatable("gui.wcwt.practice." + key).getString());
    }

    private static void pressButton(Minecraft mc, String label) throws Exception {
        var button = mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
        click(mc, button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2);
    }

    private static void clickWidget(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, String key) throws Exception {
        var widget = (AbstractWidget) field(terminal, key);
        click(mc, widget.getX() + widget.getWidth() / 2, widget.getY() + widget.getHeight() / 2);
    }

    private static void clickManagement(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, String key) throws Exception {
        var button = (com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect) field(terminal, key);
        click(mc, terminal.getGuiLeft() + button.left() + button.width() / 2,
                terminal.getGuiTop() + button.top() + button.height() / 2);
    }

    private static void clickRect(Minecraft mc, net.minecraft.client.renderer.Rect2i rect) throws Exception {
        click(mc, rect.getX() + rect.getWidth() / 2, rect.getY() + rect.getHeight() / 2);
    }

    private static void click(Minecraft mc, int x, int y) throws Exception {
        var window = mc.getWindow();
        var move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
        var press = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        move.setAccessible(true);
        press.setAccessible(true);
        move.invoke(mc.mouseHandler, window.getWindow(), (double) x * window.getScreenWidth() / window.getGuiScaledWidth(),
                (double) y * window.getScreenHeight() / window.getGuiScaledHeight());
        press.invoke(mc.mouseHandler, window.getWindow(), 0, 1, 0);
        press.invoke(mc.mouseHandler, window.getWindow(), 0, 0, 0);
    }

    private static Object field(Object owner, String key) throws Exception {
        var field = owner.getClass().getDeclaredField(key);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static Object call(Object owner, String key) throws Exception {
        var method = owner.getClass().getDeclaredMethod(key);
        method.setAccessible(true);
        return method.invoke(owner);
    }

    private static void advance() {
        WcwtMod.LOGGER.info("WCWT practice client test completed phase {}", phase++);
        lastAction = tick;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void finish(Minecraft mc, String result) {
        done = true;
        WcwtMod.LOGGER.info("WCWT PRACTICE TEST {}", result);
        try {
            Files.writeString(mc.gameDirectory.toPath().resolve("practice-test-result.txt"), result + System.lineSeparator());
        } catch (java.io.IOException failure) {
            WcwtMod.LOGGER.error("Could not write practice test result", failure);
        }
        mc.stop();
    }
}
