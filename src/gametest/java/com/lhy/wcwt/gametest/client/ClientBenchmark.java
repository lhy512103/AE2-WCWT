package com.lhy.wcwt.gametest.client;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.SlotSemantics;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.gametest.TestNetwork;
import com.lhy.wcwt.gametest.TestPlayer;
import com.lhy.wcwt.gametest.WcwtGameTestMod;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.init.ModComponents;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.DriveActionPacket;
import com.mojang.logging.LogUtils;
import com.sun.management.ThreadMXBean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.slf4j.Logger;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Opens the real terminal screen on a large network in a fresh world, reports the render cost of every panel and
 * saves a screenshot of each, so a change can be compared both in time and in looks.
 */
@EventBusSubscriber(modid = WcwtGameTestMod.MOD_ID, value = Dist.CLIENT)
public final class ClientBenchmark {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("wcwt.clientBenchmark");
    private static final int ITEM_TYPES = Integer.getInteger("wcwt.benchmark.types", 10_000);
    /** Skips everything that is measured. */
    private static final boolean ONLY_CLICKS = Boolean.getBoolean("wcwt.clientBenchmark.onlyClicks");
    private static final int SETTLE_TICKS = 60;
    private static final int MEASURE_TICKS = 100;
    private static final BlockPos ORIGIN = new BlockPos(0, 80, 0);

    /** @param arrange changes the open terminal on the server before it is measured */
    private record Scene(String name, Consumer<ServerPlayer> prepare,
                         Consumer<WirelessComprehensiveWorkTerminalMenu> arrange) {
        private boolean isPossible() {
            if (ONLY_CLICKS) {
                return name.equals("clicks");
            }
            return switch (name) {
                case "expanded-curios" -> WcwtOptionalFeatureGates.isCuriosAvailable();
                case "expanded-cosmetic" -> WcwtOptionalFeatureGates.isCosmeticArmorAvailable();
                case "resonating" -> WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable();
                default -> true;
            };
        }

        private Scene(String name, Consumer<ServerPlayer> prepare) {
            this(name, prepare, menu -> {
            });
        }
    }

    private static final List<Scene> SCENES = List.of(
            new Scene("ae2-crafting-terminal", player -> give(player,
                    TestPlayer.linked(AEItems.WIRELESS_CRAFTING_TERMINAL.asItem(), network().accessPoint()))),
            new Scene("collapsed", player -> terminal(player, true, ExtendedUIType.NONE)),
            new Scene("expanded", player -> terminal(player, false, ExtendedUIType.NONE)),
            new Scene("expanded-drive", player -> terminal(player, false, ExtendedUIType.DRIVE)),
            new Scene("expanded-toolkit", player -> terminal(player, false, ExtendedUIType.TOOLKIT), menu -> {
                var toolkit = menu.getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
                for (int i = 0; i < toolkit.size(); i += 3) {
                    toolkit.get(i).set(new ItemStack(Items.IRON_PICKAXE));
                    menu.setToolkitMemorySlot(i, i % 2 == 0);
                }
                for (int i = 0; i < toolkit.size(); i += 12) {
                    toolkit.get(i).set(ItemStack.EMPTY);
                }
            }),
            new Scene("expanded-toolkit-area", player -> terminal(player, false, ExtendedUIType.TOOLKIT),
                    menu -> WcwtClientConfig.EXPAND_TOOLKIT_IN_MANAGEMENT_AREA.set(true)),
            new Scene("expanded-toolbox", player -> {
                terminal(player, false, ExtendedUIType.TOOL_SLOTS_BOX);
                player.getInventory().setItem(10, AEItems.NETWORK_TOOL.stack());
            }, menu -> WcwtClientConfig.EXPAND_TOOLKIT_IN_MANAGEMENT_AREA.set(false)),
            new Scene("expanded-curios", player -> terminal(player, false, ExtendedUIType.CURIOS)),
            new Scene("expanded-cosmetic", player -> terminal(player, false, ExtendedUIType.COSMETIC_ARMOR)),
            new Scene("resonating",
                    player -> terminal(player, true, ExtendedUIType.RESONATING_LIGHTNING_PATTERN_CODING),
                    menu -> menu.getSlots(SlotSemantics.ENCODED_PATTERN).getFirst().set(processingPattern())),
            new Scene("expanded-advanced", player -> terminal(player, false, ExtendedUIType.ADVANCED_CODING)),
            new Scene("advanced-editing", player -> terminal(player, true, ExtendedUIType.ADVANCED_CODING), menu -> {
                menu.getSlots(SlotSemantics.ENCODED_PATTERN).getFirst().set(processingPattern());
                menu.getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL).getFirst().set(filteredCell(30));
            }),
            new Scene("drive-editing", player -> terminal(player, false, ExtendedUIType.DRIVE), menu -> {
                var drive = network().drives().get(3);
                network().replaceCell(3, 2, filteredCell(30));
                menu.handleDriveAction((ServerPlayer) menu.getPlayer(), new DriveActionPacket(
                        DriveActionPacket.Action.SELECT, drive.getBlockPos().asLong(), 2, 0, null));
            }),
            new Scene("processing", player -> terminal(player, true, ExtendedUIType.NONE), menu -> {
                menu.setPatternEncodingMode(EncodingMode.PROCESSING);
                menu.setManualWorkspaceMode(ManualWorkspaceMode.ANVIL);
            }),
            new Scene("smithing", player -> terminal(player, true, ExtendedUIType.NONE), menu -> {
                menu.setPatternEncodingMode(EncodingMode.SMITHING_TABLE);
                menu.setManualWorkspaceMode(ManualWorkspaceMode.SMITHING);
            }),
            new Scene("stonecutting", player -> terminal(player, false, ExtendedUIType.NONE), menu -> {
                menu.setPatternEncodingMode(EncodingMode.STONECUTTING);
                menu.setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
                menu.getSlots(WcwtSlotSemantics.WCWT_PATTERN_STONECUTTING_INPUT).getFirst().set(new ItemStack(Items.STONE));
                menu.getSlots(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT).getFirst().set(new ItemStack(Items.STONE));
            }),
            // Every way an item can be drawn, to compare the item grids of both terminals pixel by pixel.
            new Scene("variety-ae2", player -> {
                addSpecialItems(player);
                give(player, TestPlayer.linked(AEItems.WIRELESS_CRAFTING_TERMINAL.asItem(), network().accessPoint()));
            }),
            new Scene("variety", player -> terminal(player, true, ExtendedUIType.NONE)),
            // Has to be the last one.
            new Scene("clicks", player -> {
                terminal(player, false, ExtendedUIType.TOOLKIT);
                TestPlayer.install(player.getMainHandItem(), new ItemStack(ModItems.ADVANCED_CODING_CARD.get()));
                if (WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable()) {
                    TestPlayer.install(player.getMainHandItem(),
                            new ItemStack(ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD.get()));
                }
                WirelessComprehensiveWorkTerminalMenuHost.setPendingExtendedUi(player, ExtendedUIType.NONE);
            }));

    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    private static volatile TestNetwork network;
    private static volatile boolean ready;
    private static boolean worldRequested;
    private static boolean seeded;
    private static int scene = -1;
    private static int sceneTicks;
    private static boolean opened;
    private static int openAttempts;
    private static long[] samples = new long[200_000];
    private static int frames;
    private static long allocated;
    private static long frameStart;
    private static long frameAllocation;
    private static long lastFrame;
    private static long frameDrawCalls;
    private static long drawCalls;
    private static boolean tracing;
    private static boolean traced;
    private static long worstGap;
    private static ClickChecks clicks;
    private static boolean finished;
    private static int totalTicks;

    private ClientBenchmark() {
    }

    private static TestNetwork network() {
        return network;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!ENABLED || finished) {
            return;
        }
        var mc = Minecraft.getInstance();
        try {
            if (++totalTicks > 12_000) {
                throw new IllegalStateException("Timed out in scene " + scene);
            }
            if (!worldRequested) {
                if (mc.screen instanceof TitleScreen) {
                    worldRequested = true;
                    createWorld(mc);
                } else if (mc.screen instanceof AccessibilityOnboardingScreen) {
                    // First start in a fresh game directory.
                    mc.options.onboardAccessibility = false;
                    mc.setScreen(new TitleScreen());
                }
                return;
            }
            if (mc.player == null || mc.getSingleplayerServer() == null) {
                return;
            }
            if (!seeded) {
                seeded = true;
                mc.getSingleplayerServer().execute(() -> seed(mc));
                return;
            }
            if (ready) {
                advance(mc);
            }
        } catch (Throwable failure) {
            LOGGER.error("CLIENTBENCH FAILED", failure);
            finish(mc);
        }
    }

    private static void createWorld(Minecraft mc) {
        mc.options.renderDistance().set(2);
        mc.options.simulationDistance().set(5);
        mc.options.enableVsync().set(false);
        mc.options.framerateLimit().set(260);
        mc.options.pauseOnLostFocus = false;
        // Large enough for the whole expanded terminal and its side panel.
        mc.options.guiScale().set(1);
        mc.resizeDisplay();
        mc.getTutorial().setStep(TutorialSteps.NONE);
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        var settings = new LevelSettings("WCWT client benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("client-benchmark-" + System.currentTimeMillis(), settings,
                new WorldOptions(42, false, false), registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }

    private static void seed(Minecraft mc) {
        var player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
        var level = player.serverLevel();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, 4, 84, 4, 180, 0);
        var built = TestNetwork.build(level, ORIGIN, (ITEM_TYPES + 629) / 630, 300);
        built.fillPatterns(built.fillWithDistinctItems(ITEM_TYPES));
        network = built;
        level.getServer().tell(new TickTask(level.getServer().getTickCount() + 60,
                () -> ready = true));
    }

    private static void advance(Minecraft mc) {
        if (scene < 0 || sceneTicks >= SETTLE_TICKS + MEASURE_TICKS) {
            if (scene >= 0) {
                report(mc);
                mc.player.closeContainer();
            }
            do {
                if (++scene >= SCENES.size()) {
                    finish(mc);
                    return;
                }
            } while (!SCENES.get(scene).isPossible());
            sceneTicks = 0;
            opened = false;
            traced = false;
            openAttempts = 0;
            var next = SCENES.get(scene);
            mc.getSingleplayerServer().execute(() -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                next.prepare().accept(player);
                player.inventoryMenu.broadcastChanges();
            });
            return;
        }
        if (!opened) {
            boolean open = mc.screen instanceof AbstractContainerScreen<?> && !(mc.screen instanceof InventoryScreen);
            if (open) {
                opened = true;
                sceneTicks = 0;
                if (mc.player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu) {
                    var arrange = SCENES.get(scene).arrange();
                    mc.getSingleplayerServer().execute(() -> arrange.accept(
                            (WirelessComprehensiveWorkTerminalMenu) mc.getSingleplayerServer().getPlayerList()
                                    .getPlayer(mc.player.getUUID()).containerMenu));
                }
            } else if (++openAttempts % 20 == 10) {
                if (openAttempts > 400) {
                    throw new IllegalStateException("Scene did not open: " + SCENES.get(scene).name());
                }
                mc.player.getInventory().selected = 0;
                lastFrame = 0;
                worstGap = 0;
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }
            return;
        }
        if (clicks == null && sceneTicks == SETTLE_TICKS && SCENES.get(scene).name().equals("clicks")) {
            clicks = new ClickChecks(mc, network);
        }
        if (clicks != null) {
            if (!clicks.tick()) {
                finish(mc);
            }
            return;
        }
        if (++sceneTicks == SETTLE_TICKS) {
            frames = 0;
            allocated = 0;
            drawCalls = 0;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        if (ENABLED) {
            frameStart = System.nanoTime();
            if (lastFrame != 0 && sceneTicks < SETTLE_TICKS / 2) {
                worstGap = Math.max(worstGap, frameStart - lastFrame);
            }
            lastFrame = frameStart;
            frameAllocation = THREADS.getCurrentThreadAllocatedBytes();
            frameDrawCalls = DrawCalls.total();
            tracing = opened && sceneTicks == SETTLE_TICKS - 5 && !traced;
            if (tracing) {
                DrawCalls.startTrace();
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterRender(ScreenEvent.Render.Post event) {
        if (ENABLED && opened && sceneTicks >= SETTLE_TICKS && frames < samples.length) {
            samples[frames++] = System.nanoTime() - frameStart;
            allocated += THREADS.getCurrentThreadAllocatedBytes() - frameAllocation;
            drawCalls += DrawCalls.total() - frameDrawCalls;
        }
        if (tracing) {
            tracing = false;
            traced = true;
            DrawCalls.stopTrace().entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(25)
                    .forEach(entry -> LOGGER.info("DRAWCALLS {} {} {}", SCENES.get(scene).name(), entry.getValue(),
                            entry.getKey()));
        }
    }

    private static void report(Minecraft mc) {
        if (frames == 0) {
            throw new IllegalStateException("No frames were measured in " + SCENES.get(scene).name());
        }
        var sorted = Arrays.copyOf(samples, frames);
        Arrays.sort(sorted);
        var name = SCENES.get(scene).name();
        LOGGER.info(String.format(Locale.ROOT,
                "CLIENTBENCH %-24s mean=%7.1fus median=%7.1fus p99=%7.1fus max=%8.1fus alloc=%7.1fKB/frame draws=%5d/frame openHitch=%6.1fms frames=%d screen=%s",
                name, Arrays.stream(sorted).average().orElse(0) / 1000.0, sorted[frames / 2] / 1000.0,
                sorted[frames * 99 / 100] / 1000.0, sorted[frames - 1] / 1000.0, allocated / 1024.0 / frames, drawCalls / frames,
                worstGap / 1_000_000.0, frames, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        try (var pixels = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            var directory = mc.gameDirectory.toPath().resolve("screens");
            Files.createDirectories(directory);
            pixels.writeToFile(directory.resolve(name + ".png"));
        } catch (Exception failure) {
            LOGGER.warn("Could not save the screenshot of {}", name, failure);
        }
        if (name.equals("ae2-crafting-terminal") || name.equals("collapsed")) {
            RepoUpdates.run(name, (MEStorageScreen<?>) mc.screen);
        }
    }

    private static void finish(Minecraft mc) {
        finished = true;
        FavoriteChecks.run();
        LOGGER.info("CLIENTBENCH done");
        mc.stop();
    }

    private static void addSpecialItems(ServerPlayer player) {
        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.setDamageValue(700);
        var foil = new ItemStack(Items.GOLDEN_SWORD);
        foil.setDamageValue(5);
        foil.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var foilBlock = new ItemStack(Items.STONE);
        foilBlock.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var potion = PotionContents.createItemStack(Items.POTION, Potions.FIRE_RESISTANCE);
        var chestplate = new ItemStack(Items.LEATHER_CHESTPLATE);
        chestplate.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3050C0, true));
        var stacks = new ArrayList<>(List.of(pickaxe, foil, foilBlock, potion, chestplate));
        for (var item : List.of(Items.CHEST, Items.ENDER_CHEST, Items.RED_SHULKER_BOX, Items.WHITE_BANNER,
                Items.SHIELD, Items.COMPASS, Items.CLOCK, Items.TRIDENT, Items.PLAYER_HEAD, Items.DECORATED_POT,
                Items.CONDUIT, Items.GLASS, Items.SLIME_BLOCK, Items.GRASS_BLOCK, Items.OAK_SAPLING, Items.SPYGLASS,
                Items.ANVIL, Items.BLUE_BED, Items.LILY_PAD, Items.NETHER_STAR, Items.BUNDLE)) {
            stacks.add(new ItemStack(item));
        }
        for (int i = 0; i < stacks.size(); i++) {
            // Sorted by name, these come first.
            stacks.get(i).set(DataComponents.CUSTOM_NAME, Component.literal(String.format("!%02d", i)));
        }
        network.replaceCell(0, 0, AEItems.ITEM_CELL_64K.stack());
        network.replaceCell(0, 1, AEItems.FLUID_CELL_64K.stack());
        long amount = 1;
        for (var stack : stacks) {
            network.insert(AEItemKey.of(stack), amount);
            amount = amount * 5 % 12_347;
        }
        network.insert(AEFluidKey.of(Fluids.WATER), 5_500);
        network.insert(AEFluidKey.of(Fluids.LAVA), 123_000);
    }

    private static void give(ServerPlayer player, ItemStack terminal) {
        player.closeContainer();
        player.getInventory().clearContent();
        player.getInventory().setItem(0, terminal);
        player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
    }

    static ItemStack processingPattern() {
        return PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.IRON_INGOT, 4), stack(Items.REDSTONE, 2), stack(Items.OAK_LOG, 1),
                        stack(Items.GLASS, 1), stack(Items.PAPER, 1)), List.of(stack(Items.PISTON, 1)));
    }

    private static GenericStack stack(Item item, int amount) {
        return new GenericStack(AEItemKey.of(item), amount);
    }

    /** A cell for the cell workbenches, with the first items of the game as its filter and one upgrade. */
    static ItemStack filteredCell(int filterSize) {
        var cell = AEItems.ITEM_CELL_4K.stack();
        var filter = AEItems.ITEM_CELL_4K.get().getConfigInventory(cell);
        var items = BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).limit(filterSize).toList();
        for (int slot = 0; slot < items.size(); slot++) {
            filter.setStack(slot, new GenericStack(AEItemKey.of(items.get(slot)), 0));
        }
        AEItems.ITEM_CELL_4K.get().getUpgrades(cell).addItems(AEItems.INVERTER_CARD.stack());
        return cell;
    }

    private static void terminal(ServerPlayer player, boolean collapsed, ExtendedUIType panel) {
        WirelessTerminalItem item = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        var terminal = TestPlayer.linked(item, network.accessPoint());
        terminal.set(ModComponents.TERMINAL_COLLAPSED.get(), collapsed);
        TestPlayer.install(terminal, new ItemStack(ModItems.DRIVE_CARD.get()));
        var card = switch (panel) {
            case ADVANCED_CODING -> ModItems.ADVANCED_CODING_CARD;
            case COSMETIC_ARMOR -> ModItems.COSMETIC_ARMOR_CARD;
            case CURIOS -> ModItems.CURIOS_CARD;
            case TOOL_SLOTS_BOX -> ModItems.TOOL_SLOTS_BOX_CARD;
            case TOOLKIT -> ModItems.TOOLKIT_CARD;
            case RESONATING_LIGHTNING_PATTERN_CODING -> ModItems.RESONATING_LIGHTNING_PATTERN_CODING_CARD;
            case DRIVE, NONE -> null;
        };
        if (card != null) {
            TestPlayer.install(terminal, new ItemStack(card.get()));
        }
        give(player, terminal);
        WirelessComprehensiveWorkTerminalMenuHost.setPendingExtendedUi(player, panel);
    }
}
