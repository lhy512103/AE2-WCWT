package com.lhy.wcwt.practice;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.me.common.RepoSlot;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WcwtPracticeClient;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeGuideScreen;
import com.lhy.wcwt.client.gui.WcwtPracticeOverlay;
import com.lhy.wcwt.client.gui.WcwtPracticeRecipeView;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import dev.emi.emi.api.EmiApi;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.gui.recipes.RecipesGui;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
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
import org.lwjgl.glfw.GLFW;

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
    private static CompletableFuture<ItemStack> providerPattern;
    private static CompletableFuture<Void> providerSlotCheck;
    private static WcwtPracticeOverlay overlay;
    private static Rect2i initialHint;
    private static boolean searched;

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
                        ? ", provider rows " + providerNames(terminal) + ", source " + search(terminal) : "")
                        + (WcwtPracticeRecipeView.isTransfer(WcwtPracticeClient.state().step())
                        ? ", viewer search " + WcwtPracticeRecipeView.search(
                                WcwtPracticeRecipeView.ingredient(WcwtPracticeClient.state().step())) : ""));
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
            if (phase == 29 && mc.screen instanceof BackupConfirmScreen) {
                pressButton(mc, "selectWorld.backupJoinSkipButton");
                return;
            }
            if (phase == 29 && mc.screen instanceof TitleScreen) {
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
                    room.provision(p, false);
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
            try (var pixels = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                pixels.writeToFile(mc.gameDirectory.toPath().resolve("practice-test-failure.png"));
            } catch (Exception screenshotFailure) {
                WcwtMod.LOGGER.warn("Could not save practice test failure screenshot", screenshotFailure);
            }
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
                    if (repo != null && WcwtPracticeClient.overlayBounds(terminal) != null) {
                        if (initialHint == null) {
                            var overlayField = WcwtPracticeClient.class.getDeclaredField("OVERLAY");
                            overlayField.setAccessible(true);
                            overlay = (WcwtPracticeOverlay) overlayField.get(null);
                            initialHint = overlay.bounds(terminal);
                            var focus = assertFocus(terminal);
                            check(focus.contains(terminal.getGuiLeft() + repo.x + 8, terminal.getGuiTop() + repo.y + 8),
                                    "Storage spotlight missed the oak log");
                            verifyRenderedHint(mc, initialHint);
                            dragHint(mc, initialHint);
                            lastAction = tick;
                            return;
                        }
                        var moved = overlay.bounds(terminal);
                        check(initialHint.getY() != moved.getY(), "Dragging the hint did not reposition it");
                        assertFocus(terminal);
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
                    clickTab(mc, terminal, "PROCESSING");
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
                    clickWidget(mc, field(encoding(terminal), "encodeButton"));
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
                    clickToolbar(mc, terminal, "AUTO_UPLOAD");
                    advance();
                }
            }
            case 11, 14, 17 -> {
                var needed = phase == 11 ? WcwtPracticeStep.TRANSFER_IRON
                        : phase == 14 ? WcwtPracticeStep.TRANSFER_GOLD : WcwtPracticeStep.TRANSFER_AGAIN;
                if (terminal != null && state.step() == needed) {
                    var item = WcwtPracticeRecipeView.ingredient(needed);
                    var search = WcwtPracticeRecipeView.search(item);
                    if (search == null) {
                        var hint = overlay.bounds(terminal);
                        if (hint == null) return;
                        click(mc, centerX(hint), hint.getY() + hint.getHeight() - 8);
                        advance();
                        return;
                    }
                    if (!searched) {
                        clickRect(mc, search.field());
                        key(mc, GLFW.GLFW_KEY_END);
                        for (int i = 0; i < search.text().length(); i++) {
                            key(mc, GLFW.GLFW_KEY_BACKSPACE);
                        }
                        type(mc, item.getDescription().getString());
                        searched = true;
                        lastAction = tick;
                    } else if (search.results() != null && search.text().equals(item.getDescription().getString())) {
                        var focus = assertFocus(terminal);
                        check(focus.contains(centerX(search.results()), centerY(search.results())),
                                "The result highlight did not move to the searched item");
                        clickRect(mc, search.results());
                        searched = false;
                        advance();
                    }
                }
            }
            case 12, 15, 18 -> {
                if (terminal == null && mc.screen != null) {
                    var page = WcwtPracticeRecipeView.page(mc.screen, state.step());
                    if (page == null) return;
                    if (!page.smelting()) {
                        check(page.smeltingTab() != null, "Smelting tab is missing from the recipe view");
                        var focus = assertFocus(mc.screen);
                        check(focus.contains(centerX(page.smeltingTab()), centerY(page.smeltingTab())), "Smelting tab was not highlighted");
                        clickRect(mc, page.smeltingTab());
                        lastAction = tick;
                    } else if (page.nextPage() != null) {
                        assertFocus(mc.screen);
                        clickRect(mc, page.nextPage());
                        lastAction = tick;
                    } else if (page.transfer() == null) {
                        openExactRecipe(state.step());
                        lastAction = tick;
                    } else {
                        var focus = assertFocus(mc.screen);
                        check(focus.contains(centerX(page.transfer()), centerY(page.transfer())), "Recipe transfer button was not highlighted");
                        verifyRenderedHint(mc, overlay.bounds(mc.screen));
                        clickRect(mc, page.transfer());
                        advance();
                    }
                }
            }
            case 13, 19 -> {
                var needed = phase == 13 ? WcwtPracticeStep.ENCODE_IRON : WcwtPracticeStep.ENCODE_GOLD;
                if (terminal != null && state.step() == needed && providerNames(terminal).contains(state.target())) {
                    check(search(terminal).equals(WcwtPractice.SMELTING_KEY), "Recipe transfer did not fill Provider Search");
                    clickWidget(mc, field(encoding(terminal), "encodeButton"));
                    advance();
                }
            }
            case 16 -> {
                if (terminal != null && state.step() == WcwtPracticeStep.SAVE_MAPPING
                        && providerNames(terminal).isEmpty()) {
                    check(search(terminal).equals(WcwtPractice.SMELTING_KEY), "Missing mapping did not retain the source key");
                    var field = toolbarField(terminal, "mappingField");
                    click(mc, field.getX() + 4, field.getY() + 4);
                    for (char character : WcwtPractice.SECOND_PROVIDER.toCharArray()) {
                        terminal.charTyped(character, 0);
                    }
                    check(field.getValue().equals(WcwtPractice.SECOND_PROVIDER), "Could not type in Mapping Edit");
                    clickToolbar(mc, terminal, "ADD_MAPPING");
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
                    clickWidget(mc, field(terminal, "onboardingGuideButton"));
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
                    var server = mc.getSingleplayerServer();
                    providerPattern = server.submit(() -> {
                        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                                List.of(new GenericStack(AEItemKey.of(Items.RAW_COPPER), 1)),
                                List.of(new GenericStack(AEItemKey.of(Items.COPPER_INGOT), 1)));
                        var room = new WcwtPracticeRoom(server.overworld(), new BlockPos(0, 80, 0));
                        room.provider().getLogic().getPatternInv().setItemDirect(0, pattern);
                        return pattern.copy();
                    });
                    phase = 30;
                    lastAction = tick;
                }
            }
            case 30 -> {
                if (terminal != null && providerPattern.isDone()) {
                    var slot = firstProviderSlot(terminal);
                    if (slot != null && ItemStack.matches(slot.getItem(), providerPattern.join())) {
                        clickSlot(mc, terminal, slot);
                        advance();
                    }
                }
            }
            case 31 -> {
                if (terminal != null) {
                    check(ItemStack.matches(terminal.getMenu().getCarried(), providerPattern.join()),
                            "Clicking the provider slot did not pick up its pattern");
                    providerSlotCheck = checkServerProviderSlot(mc, ItemStack.EMPTY);
                    advance();
                }
            }
            case 32 -> {
                if (terminal != null && providerSlotCheck.isDone()) {
                    providerSlotCheck.join();
                    var slot = firstProviderSlot(terminal);
                    check(slot != null && slot.getItem().isEmpty(), "Provider slot did not empty after pickup");
                    clickSlot(mc, terminal, slot);
                    advance();
                }
            }
            case 33 -> {
                if (terminal != null) {
                    check(terminal.getMenu().getCarried().isEmpty(), "Clicking the empty provider slot did not deposit its pattern");
                    providerSlotCheck = checkServerProviderSlot(mc, providerPattern.join());
                    advance();
                }
            }
            case 34 -> {
                if (terminal != null && providerSlotCheck.isDone()) {
                    providerSlotCheck.join();
                    clickWidget(mc, field(terminal, "onboardingGuideButton"));
                    phase = 24;
                    lastAction = tick;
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
                        check(providerNames(terminal).stream().noneMatch(WcwtPractice.SECOND_PROVIDER::equals),
                                "Renamed provider survived re-entry");
                        check(mc.player.getInventory().getItem(3).getCount() == 16, "Re-entry did not restock blank patterns");
                        clickWidget(mc, field(terminal, "onboardingGuideButton"));
                        advance();
                    } else if (mc.screen == null) {
                        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                        lastAction = tick;
                    }
                }
            }
            case 26 -> {
                if (mc.screen instanceof WcwtPracticeGuideScreen) {
                    pressGuide(mc, "choose");
                    var mapping = findButton(mc, WcwtPracticeChapter.MAPPING.textKey());
                    check(mapping.active != BASIC, "Mapping chapter did not check mod availability");
                    pressGuide(mc, BASIC ? "chapter.manual" : "chapter.mapping");
                    advance();
                }
            }
            case 27 -> {
                var expected = BASIC ? WcwtPracticeStep.FILL_INPUT : WcwtPracticeStep.LOAD_MAPPING_BLANK;
                if (mc.screen == null && state.step() == expected) {
                    check(mc.player.getInventory().getItem(3).getCount() == 16, "Chapter selection did not restock blank patterns");
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    lastAction = tick;
                } else if (terminal != null && state.step() == expected && overlay.focusBounds(terminal) != null) {
                    if (BASIC) {
                        if (terminal.getMenu().getPatternEncodingMode() != appeng.parts.encoding.EncodingMode.PROCESSING) {
                            clickTab(mc, terminal, "PROCESSING");
                        } else {
                            var ghost = terminal.getMenu().getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROCESSING_INPUTS).getFirst();
                            var slot = terminal.getMenu().getCarried().isEmpty() || ghost.getItem().is(Items.RAW_COPPER)
                                    ? playerSlot(mc, terminal, 1) : ghost;
                            var focus = assertFocus(terminal);
                            if (!focus.contains(terminal.getGuiLeft() + slot.x + 8, terminal.getGuiTop() + slot.y + 8)) {
                                return;
                            }
                            clickSlot(mc, terminal, slot);
                            if (slot != ghost && ghost.getItem().is(Items.RAW_COPPER)) {
                                advance();
                                return;
                            }
                        }
                        lastAction = tick;
                    } else {
                        check(terminal.getMenu().isPatternManagementUploadEnabled(), "Mapping chapter did not prepare automatic upload");
                        clickSlot(mc, terminal, playerSlot(mc, terminal, 3));
                        clickSlot(mc, terminal, terminal.getMenu().getSlots(SlotSemantics.BLANK_PATTERN).getFirst());
                        advance();
                    }
                }
            }
            case 28 -> {
                var expected = BASIC ? WcwtPracticeStep.FILL_OUTPUT : WcwtPracticeStep.TRANSFER_GOLD;
                if (terminal != null && state.step() == expected) {
                    terminal.onClose();
                    mc.setScreen(new PauseScreen(true));
                    lastAction = tick;
                } else if (mc.screen instanceof PauseScreen) {
                    advance();
                    pressButton(mc, "menu.returnToMenu");
                }
            }
            case 29 -> {
                if (restored(mc)) {
                    finish(mc, BASIC ? "PASS storage, manual upload, drag and spotlight, chapter selection, cleanup, and reconnect recovery"
                            : "PASS storage, manual upload, recipe viewer spotlight and transfers, mapping repair, automatic uploads, chapter selection, cleanup, and recovery");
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

    private static Slot firstProviderSlot(WirelessComprehensiveWorkTerminalScreen terminal) {
        return terminal.getMenu().getSlots(WcwtSlotSemantics.WCWT_PATTERN_PROVIDER).stream()
                .filter(Slot::isActive).findFirst().orElse(null);
    }

    private static CompletableFuture<Void> checkServerProviderSlot(Minecraft mc, ItemStack expected) {
        var server = mc.getSingleplayerServer();
        return server.submit(() -> {
            var room = new WcwtPracticeRoom(server.overworld(), new BlockPos(0, 80, 0));
            var actual = room.provider().getLogic().getPatternInv().getStackInSlot(0);
            check(ItemStack.matches(actual, expected), "Unexpected server-side provider slot contents: " + actual);
        });
    }

    static void openExactRecipe(WcwtPracticeStep step) throws Exception {
        openSmeltingRecipe(WcwtPracticeRecipeView.recipeId(WcwtPracticeRecipeView.ingredient(step)));
    }

    static void openSmeltingRecipe(net.minecraft.resources.ResourceLocation id) throws ReflectiveOperationException {
        if (ModList.get().isLoaded("emi")) {
            var recipe = EmiApi.getRecipeManager().getRecipe(id);
            check(recipe != null, "Test smelting recipe is unavailable in EMI");
            EmiApi.displayRecipe(recipe);
        } else {
            openJeiSmeltingRecipe(id);
        }
    }

    private static void openJeiSmeltingRecipe(net.minecraft.resources.ResourceLocation id) throws ReflectiveOperationException {
        var internal = Class.forName("mezz.jei.common.Internal");
        var runtime = (mezz.jei.api.runtime.IJeiRuntime) internal.getMethod("getJeiRuntime").invoke(null);
        var manager = runtime.getRecipeManager();
        var recipe = manager.createRecipeLookup(RecipeTypes.SMELTING).get()
                .filter(r -> r.id().equals(id)).findFirst().orElseThrow();
        var gui = (RecipesGui) runtime.getGuiRuntime().getRecipesGui();
        gui.showRecipes(manager.getRecipeCategory(RecipeTypes.SMELTING), List.of(recipe), List.of());
    }

    private static Rect2i assertFocus(net.minecraft.client.gui.screens.Screen screen) {
        var hint = overlay.bounds(screen);
        var focus = overlay.focusBounds(screen);
        check(hint != null && focus != null, "Missing hint or spotlight on " + screen);
        check(hint.getX() + hint.getWidth() <= focus.getX() || focus.getX() + focus.getWidth() <= hint.getX()
                || hint.getY() + hint.getHeight() <= focus.getY() || focus.getY() + focus.getHeight() <= hint.getY(),
                "The hint covered its current target");
        return focus;
    }

    private static void verifyRenderedHint(Minecraft mc, Rect2i hint) {
        var window = mc.getWindow();
        try (var pixels = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int x = centerX(hint) * pixels.getWidth() / window.getGuiScaledWidth();
            int y = hint.getY() * pixels.getHeight() / window.getGuiScaledHeight();
            boolean gold = false;
            for (int py = Math.max(0, y - 2); py < Math.min(pixels.getHeight(), y + 7); py++) {
                int abgr = pixels.getPixelRGBA(x, py);
                gold |= (abgr & 0xFFFFFF) == 0x5BC4FF;
            }
            check(gold, "Hint border is not visible on " + mc.screen);
        }
    }

    private static void dragHint(Minecraft mc, Rect2i hint) throws Exception {
        move(mc, hint.getX() + 9, hint.getY() + 6);
        pressMouse(mc, GLFW.GLFW_PRESS);
        move(mc, 16, mc.screen.height * 3 / 4);
        mc.mouseHandler.handleAccumulatedMovement();
        pressMouse(mc, GLFW.GLFW_RELEASE);
    }

    private static List<String> providerNames(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        var rows = (List<?>) call(field(field(terminal, "providers"), "rows"), "rows");
        var result = new java.util.ArrayList<String>();
        for (Object row : rows) {
            if (row.getClass().getSimpleName().equals("GroupRow")) {
                var entry = (com.lhy.wcwt.network.PatternProviderListPacket.Entry) call(row, "provider");
                result.add(entry.group().name().getString());
            }
        }
        return result;
    }

    private static String search(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        return toolbarField(terminal, "searchField").getValue();
    }

    static EditBox toolbarField(WirelessComprehensiveWorkTerminalScreen terminal, String key) throws Exception {
        return (EditBox) field(toolbar(terminal), key);
    }

    private static Object toolbar(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        return field(field(terminal, "providers"), "toolbar");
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

    static void clickSlot(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, Slot slot) throws Exception {
        click(mc, terminal.getGuiLeft() + slot.x + 8, terminal.getGuiTop() + slot.y + 8);
    }

    private static void pressGuide(Minecraft mc, String key) throws Exception {
        pressButton(mc, "gui.wcwt.practice." + key);
    }

    private static Button findButton(Minecraft mc, String key) {
        String label = net.minecraft.network.chat.Component.translatable(key).getString();
        return mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }

    private static void pressButton(Minecraft mc, String key) throws Exception {
        var button = findButton(mc, key);
        click(mc, button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2);
    }

    static Object encoding(WirelessComprehensiveWorkTerminalScreen terminal) throws Exception {
        return field(terminal, "encoding");
    }

    private static void clickTab(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, String mode) throws Exception {
        clickWidget(mc, ((java.util.Map<?, ?>) field(encoding(terminal), "tabs"))
                .get(appeng.parts.encoding.EncodingMode.valueOf(mode)));
    }

    static void clickWidget(Minecraft mc, Object target) throws Exception {
        var widget = (AbstractWidget) target;
        click(mc, widget.getX() + widget.getWidth() / 2, widget.getY() + widget.getHeight() / 2);
    }

    private static void clickToolbar(Minecraft mc, WirelessComprehensiveWorkTerminalScreen terminal, String key) throws Exception {
        var button = ((java.util.Map<?, ?>) field(toolbar(terminal), "buttons")).entrySet().stream()
                .filter(entry -> entry.getKey().toString().equals(key))
                .map(entry -> (com.lhy.wcwt.client.gui.panels.ExtendedPanelLayout.Rect) entry.getValue())
                .findFirst().orElseThrow();
        click(mc, terminal.getGuiLeft() + button.left() + button.width() / 2,
                terminal.getGuiTop() + button.top() + button.height() / 2);
    }

    private static int centerX(Rect2i rect) {
        return rect.getX() + rect.getWidth() / 2;
    }

    private static int centerY(Rect2i rect) {
        return rect.getY() + rect.getHeight() / 2;
    }

    static void clickRect(Minecraft mc, Rect2i rect) throws Exception {
        click(mc, centerX(rect), centerY(rect));
    }

    static void click(Minecraft mc, int x, int y) throws Exception {
        move(mc, x, y);
        pressMouse(mc, GLFW.GLFW_PRESS);
        pressMouse(mc, GLFW.GLFW_RELEASE);
    }

    private static void move(Minecraft mc, int x, int y) throws Exception {
        var window = mc.getWindow();
        var move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
        move.setAccessible(true);
        move.invoke(mc.mouseHandler, window.getWindow(), (double) x * window.getScreenWidth() / window.getGuiScaledWidth(),
                (double) y * window.getScreenHeight() / window.getGuiScaledHeight());
    }

    private static void pressMouse(Minecraft mc, int action) throws Exception {
        var press = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        press.setAccessible(true);
        press.invoke(mc.mouseHandler, mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT, action, 0);
    }

    private static void key(Minecraft mc, int key) {
        long window = mc.getWindow().getWindow();
        mc.keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_PRESS, 0);
        mc.keyboardHandler.keyPress(window, key, 0, GLFW.GLFW_RELEASE, 0);
    }

    private static void type(Minecraft mc, String text) throws Exception {
        var type = KeyboardHandler.class.getDeclaredMethod("charTyped", long.class, int.class, int.class);
        type.setAccessible(true);
        for (int codePoint : text.codePoints().toArray()) {
            type.invoke(mc.keyboardHandler, mc.getWindow().getWindow(), codePoint, 0);
        }
    }

    static Object field(Object owner, String key) throws Exception {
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
