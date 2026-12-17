package com.lhy.wcwt.gametest;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.AEBaseMenu;
import appeng.menu.locator.MenuLocators;
import com.lhy.wcwt.api.IExtendedUIHost;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Server-side cost of one open terminal on a large network. Every scenario drives the menu once per real server
 * tick, so caches and intervals behave as they do in play.
 */
@GameTestHolder(WcwtGameTestMod.BENCHMARK_ID)
@PrefixGameTestTemplate(false)
public final class TerminalBenchmarks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int ITEM_TYPES = Integer.getInteger("wcwt.benchmark.types", 10_000);
    private static final int PROVIDERS = 300;
    private static final int WARMUP_TICKS = 300;
    private static final int MEASURED_TICKS = 400;

    private record Scenario(String name, Consumer<Setup> open, Consumer<Setup> eachTick) {
    }

    private static final class Setup {
        private final GameTestHelper helper;
        private final TestNetwork network;
        private final TestPlayer player;
        private final List<AEItemKey> keys;
        private AEBaseMenu menu;

        private Setup(GameTestHelper helper, TestNetwork network, TestPlayer player, List<AEItemKey> keys) {
            this.helper = helper;
            this.network = network;
            this.player = player;
            this.keys = keys;
        }

        private WirelessComprehensiveWorkTerminalMenu terminalMenu() {
            return (WirelessComprehensiveWorkTerminalMenu) menu;
        }

        private void openTerminal(boolean collapsed) {
            var terminal = player.giveTerminal(0, network.accessPoint());
            terminal.set(com.lhy.wcwt.init.ModComponents.TERMINAL_COLLAPSED.get(), collapsed);
            player.install(terminal, new ItemStack(ModItems.DRIVE_CARD.get()));
            menu = player.openTerminal(0);
        }
    }

    @GameTest(template = "hall", timeoutTicks = 200_000)
    public static void openTerminalTick(GameTestHelper helper) {
        var network = TestNetwork.build(helper, (ITEM_TYPES + 629) / 630, PROVIDERS);
        var player = TestPlayer.join(helper);
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 3, 4)));
        var keys = network.fillWithDistinctItems(ITEM_TYPES);
        fillPatterns(network, keys, helper);
        var setup = new Setup(helper, network, player, keys);

        var scenarios = new ArrayList<Scenario>();
        scenarios.add(new Scenario("AE2 wireless crafting terminal (reference)", TerminalBenchmarks::openAe2, s -> { }));
        scenarios.add(new Scenario("collapsed, idle", s -> s.openTerminal(true), s -> { }));
        scenarios.add(new Scenario("expanded, 36 provider slots mapped", s -> {
            s.openTerminal(false);
            var mappings = new ArrayList<PatternProviderSlotSyncPacket.Mapping>();
            for (int i = 0; i < 36; i++) {
                mappings.add(mapping(s, i));
            }
            s.terminalMenu().setPatternProviderSlotSync(mappings);
        }, s -> { }));
        scenarios.add(new Scenario("expanded, provider list subscribed", s -> s.openTerminal(false), s -> {
            if (s.helper.getTick() % 40 == 0) {
                s.terminalMenu().requestPatternProviderSyncSubscription();
            }
        }));
        scenarios.add(new Scenario("drive panel", s -> {
            s.openTerminal(true);
            s.terminalMenu().getMenuHost().setCurrentExtendedUI(IExtendedUIHost.ExtendedUIType.DRIVE);
        }, s -> { }));
        scenarios.add(new Scenario("toolkit panel", s -> {
            s.openTerminal(true);
            s.terminalMenu().getMenuHost().setCurrentExtendedUI(IExtendedUIHost.ExtendedUIType.TOOLKIT);
        }, s -> { }));
        scenarios.add(new Scenario("collapsed, one type changes every tick", s -> s.openTerminal(true),
                s -> s.network.insert(s.keys.get((int) (s.helper.getTick() % 600)), 1)));

        var sequence = helper.startSequence().thenIdle(40);
        // The first pass only lets the JIT see every scenario, so the order does not decide the numbers.
        var passes = new ArrayList<>(scenarios);
        passes.addAll(scenarios);
        for (int pass = 0; pass < passes.size(); pass++) {
            var scenario = passes.get(pass);
            boolean reported = pass >= scenarios.size();
            var samples = new long[MEASURED_TICKS];
            var packets = new long[2];
            var openNanos = new long[1];
            sequence = sequence.thenExecute(() -> {
                long start = System.nanoTime();
                scenario.open().accept(setup);
                openNanos[0] = System.nanoTime() - start;
            });
            sequence = sequence.thenExecuteFor(WARMUP_TICKS, () -> {
                tickMenu(setup, scenario);
                setup.player.drain();
            });
            var index = new int[1];
            sequence = sequence.thenExecuteFor(MEASURED_TICKS, () -> {
                if (index[0] >= MEASURED_TICKS) {
                    return;
                }
                samples[index[0]++] = tickMenu(setup, scenario);
                for (var packet : setup.player.drain()) {
                    packets[0]++;
                    packets[1] += setup.player.encodedSize(packet);
                }
            });
            sequence = sequence.thenExecute(() -> {
                if (reported) {
                    report(scenario.name(), samples, packets, openNanos[0]);
                }
                setup.player.get().containerMenu = setup.menu;
                setup.player.get().closeContainer();
                setup.player.drain();
            }).thenIdle(2);
        }
        sequence.thenExecute(() -> measureClosed(setup))
                .thenExecute(player::close)
                .thenSucceed();
    }

    /** The menu is only attached while it is measured, so the player's own tick does not run it a second time. */
    private static long tickMenu(Setup setup, Scenario scenario) {
        scenario.eachTick().accept(setup);
        var serverPlayer = setup.player.get();
        serverPlayer.containerMenu = setup.menu;
        long start = System.nanoTime();
        setup.menu.broadcastChanges();
        long elapsed = System.nanoTime() - start;
        serverPlayer.containerMenu = serverPlayer.inventoryMenu;
        return elapsed;
    }

    private static void openAe2(Setup setup) {
        var item = AEItems.WIRELESS_CRAFTING_TERMINAL.asItem();
        var terminal = new ItemStack(item);
        WirelessTerminalItem.LINKABLE_HANDLER.link(terminal, setup.network.accessPoint());
        item.injectAEPower(terminal, item.getAEMaxPower(terminal), Actionable.MODULATE);
        setup.player.get().getInventory().setItem(0, terminal);
        item.openFromInventory(setup.player.get(), MenuLocators.forInventorySlot(0));
        setup.menu = (AEBaseMenu) setup.player.get().containerMenu;
    }

    private static PatternProviderSlotSyncPacket.Mapping mapping(Setup setup, int index) {
        var provider = setup.network.providers().get(index);
        return new PatternProviderSlotSyncPacket.Mapping(index,
                com.lhy.wcwt.util.PatternProviderIds.idOf(provider), index % 9);
    }

    private static void fillPatterns(TestNetwork network, List<AEItemKey> keys, GameTestHelper helper) {
        int next = 0;
        for (var provider : network.providers()) {
            var inventory = provider.getLogic().getPatternInv();
            for (int slot = 0; slot < inventory.size(); slot++) {
                var input = new appeng.api.stacks.GenericStack(keys.get(next % keys.size()), 4);
                var output = new appeng.api.stacks.GenericStack(keys.get((next + 1) % keys.size()), 1);
                inventory.setItemDirect(slot, appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(
                        List.of(input), List.of(output)));
                next++;
            }
        }
    }

    /** What every player pays for the mod while no terminal is open. */
    private static void measureClosed(Setup setup) {
        var serverPlayer = setup.player.get();
        var terminal = setup.player.giveTerminal(0, setup.network.accessPoint());
        setup.player.install(terminal, new ItemStack(ModItems.DRIVE_CARD.get()));
        for (int slot = 1; slot < 36; slot++) {
            serverPlayer.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        var samples = new long[MEASURED_TICKS];
        for (int i = -5_000; i < samples.length; i++) {
            long start = System.nanoTime();
            net.neoforged.neoforge.event.EventHooks.firePlayerTickPost(serverPlayer);
            long elapsed = System.nanoTime() - start;
            if (i >= 0) {
                samples[i] = elapsed;
            }
        }
        report("menu closed, player tick handlers", samples, new long[2], 0L);
    }

    private static void report(String name, long[] samples, long[] packets, long openNanos) {
        var sorted = samples.clone();
        Arrays.sort(sorted);
        LOGGER.info(String.format(Locale.ROOT,
                "BENCH %-44s mean=%8.1fus median=%8.1fus p95=%8.1fus max=%8.1fus open=%7.1fms packets=%5d bytes=%8d",
                name, Arrays.stream(samples).average().orElse(0) / 1000.0, sorted[sorted.length / 2] / 1000.0,
                sorted[sorted.length * 95 / 100] / 1000.0, sorted[sorted.length - 1] / 1000.0,
                openNanos / 1_000_000.0, packets[0], packets[1]));
    }
}
