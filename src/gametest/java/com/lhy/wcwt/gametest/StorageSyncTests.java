package com.lhy.wcwt.gametest;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.helpers.InventoryAction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The client must end up with exactly the network's contents, however the server skips redundant work. */
@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StorageSyncTests {
    /** Longer than the terminal's storage refresh interval. */
    private static final int SETTLE_TICKS = 8;
    private static final AEItemKey STONE = AEItemKey.of(Items.STONE);
    private static final AEItemKey DIRT = AEItemKey.of(Items.DIRT);
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);

    private static TestPlayer player(GameTestHelper helper, TestNetwork network) {
        var player = TestPlayer.join(helper);
        player.giveTerminal(0, network.accessPoint());
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        return player;
    }

    private static void assertInSync(GameTestHelper helper, RepoMirror mirror, TestNetwork network) {
        mirror.receive();
        var difference = mirror.differenceTo(network);
        helper.assertTrue(difference == null, "Out of sync, " + difference);
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void clientFollowsNetworkChanges(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        network.addCell(0);
        var player = player(helper, network);
        var mirror = new RepoMirror(player);
        var storage = new Object() {
            void extract(AEItemKey key, long amount) {
                network.grid().getStorageService().getInventory()
                        .extract(key, amount, Actionable.MODULATE, IActionSource.empty());
            }
        };
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    network.insert(STONE, 100);
                    network.insert(IRON, 5);
                    player.openTerminal(0);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    // Changed, new and removed keys in one refresh interval.
                    network.insert(STONE, 1);
                    network.insert(DIRT, 7);
                    storage.extract(IRON, 5);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    mirror.takeReceived();
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    helper.assertTrue(mirror.takeReceived() == 0, "Nothing changed, so nothing should be sent");
                    // A key that disappears and returns with its old amount between two looks.
                    storage.extract(DIRT, 7);
                    network.insert(DIRT, 7);
                    storage.extract(STONE, 50);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void clientFollowsPatternChanges(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        network.addCell(0);
        var player = player(helper, network);
        var mirror = new RepoMirror(player);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    network.insert(STONE, 3);
                    player.openTerminal(0);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    var patterns = network.providers().getFirst().getLogic().getPatternInv();
                    patterns.setItemDirect(0, PatternDetailsHelper.encodeProcessingPattern(
                            List.of(new GenericStack(STONE, 1)), List.of(new GenericStack(DIRT, 1))));
                    patterns.setItemDirect(1, PatternDetailsHelper.encodeProcessingPattern(
                            List.of(new GenericStack(DIRT, 1)), List.of(new GenericStack(STONE, 1))));
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    helper.assertTrue(network.grid().getCraftingService().getCraftables(key -> true).size() == 2,
                            "Both patterns should be known");
                    network.providers().getFirst().getLogic().getPatternInv().setItemDirect(0, ItemStack.EMPTY);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void ownActionsShowUpAtOnce(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        network.addCell(0);
        var player = player(helper, network);
        var mirror = new RepoMirror(player);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    network.insert(STONE, 100);
                    player.openTerminal(0);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    player.menu().handleInteraction(mirror.serialOf(STONE), InventoryAction.PICKUP_OR_SET_DOWN);
                    helper.assertTrue(player.menu().getCarried().getCount() == 64, "Should pick up a stack");
                })
                // Sooner than the next regular refresh. Neo ECO AE Extension shares snapshots for one tick.
                .thenIdle(2)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    player.menu().handleInteraction(mirror.serialOf(STONE), InventoryAction.PICKUP_OR_SET_DOWN);
                    helper.assertTrue(player.menu().getCarried().isEmpty(), "Should put the stack back");
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void losingTheLinkClearsTheClient(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        network.addCell(0);
        var player = player(helper, network);
        var mirror = new RepoMirror(player);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    network.insert(STONE, 100);
                    player.openTerminal(0);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    assertInSync(helper, mirror, network);
                    helper.getLevel().setBlock(network.accessPoint().pos(), Blocks.AIR.defaultBlockState(), 3);
                })
                .thenIdle(SETTLE_TICKS * 2)
                .thenExecute(() -> {
                    mirror.receive();
                    helper.assertFalse(player.menu().getLinkStatus().connected(), "The link should be lost");
                    helper.assertTrue(mirror.isEmpty(), "The client should not show an unreachable network");
                    player.close();
                })
                .thenSucceed();
    }
}
