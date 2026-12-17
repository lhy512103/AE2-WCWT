package com.lhy.wcwt.gametest;

import appeng.api.stacks.AEItemKey;
import appeng.core.definitions.AEItems;
import appeng.me.cells.BasicCellInventory;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.network.DriveActionPacket;
import com.lhy.wcwt.network.DriveListPacket;
import com.lhy.wcwt.network.DriveVisibleOrderPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DrivePanelTests {
    /** Longer than the interval in which the panel is refreshed. */
    private static final int SETTLE_TICKS = 13;

    /** The drives as the client knows them after the packets it received. */
    private static final class PanelMirror {
        private final TestPlayer player;
        private List<DriveListPacket.Drive> drives = List.of();
        private int packets;
        private int sentCells;

        private PanelMirror(TestPlayer player) {
            this.player = player;
        }

        private void receive() {
            packets = 0;
            sentCells = 0;
            for (var packet : TestPlayer.payloads(player.drain(), DriveListPacket.class)) {
                var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.get().registryAccess(),
                        ConnectionType.NEOFORGE);
                try {
                    DriveListPacket.STREAM_CODEC.encode(buf, packet);
                    var received = DriveListPacket.STREAM_CODEC.decode(buf);
                    packets++;
                    for (var drive : received.drives()) {
                        sentCells += (int) drive.cells().stream()
                                .filter(cell -> cell != DriveListPacket.Cell.UNCHANGED).count();
                    }
                    drives = received.applyTo(drives);
                } finally {
                    buf.release();
                }
            }
        }

        private String differenceTo(TestNetwork network) {
            var expected = network.drives().stream().filter(drive -> !drive.isRemoved()).toList();
            if (drives.size() != expected.size()) {
                return drives.size() + " drives instead of " + expected.size();
            }
            for (var block : expected) {
                long pos = block.getBlockPos().asLong();
                var shown = drives.stream().filter(drive -> drive.pos() == pos).findFirst().orElse(null);
                if (shown == null || shown.priority() != block.getPriority()) {
                    return "drive at " + block.getBlockPos() + ": " + shown;
                }
                for (int slot = 0; slot < block.getCellCount(); slot++) {
                    var cell = shown.cells().get(slot);
                    var stack = block.getInternalInventory().getStackInSlot(slot);
                    if (!ItemStack.matches(cell.stack(), stack)) {
                        return "slot " + slot + " shows " + cell.stack() + " instead of " + stack;
                    }
                    if (block.getOriginalCellInventory(slot) instanceof BasicCellInventory inventory
                            && cell.stats().usedBytes() != inventory.getUsedBytes()) {
                        return "slot " + slot + " shows " + cell.stats() + " instead of " + inventory.getUsedBytes();
                    }
                }
            }
            return null;
        }
    }

    private static TestPlayer openPanel(GameTestHelper helper, TestNetwork network, boolean withCard) {
        var player = TestPlayer.join(helper);
        var terminal = player.giveTerminal(0, network.accessPoint());
        if (withCard) {
            TestPlayer.install(terminal, new ItemStack(ModItems.DRIVE_CARD.get()));
        }
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        player.openTerminal(0).getMenuHost().setCurrentExtendedUI(ExtendedUIType.DRIVE);
        return player;
    }

    private static void assertInSync(GameTestHelper helper, PanelMirror mirror, TestNetwork network) {
        var difference = mirror.differenceTo(network);
        helper.assertTrue(difference == null, "The drive panel is wrong: " + difference);
    }

    @GameTest(template = "room", timeoutTicks = 300)
    public static void onlyChangedCellsAreSent(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 2, 1);
        network.fillWithDistinctItems(63 * 12);
        var state = new Object() {
            TestPlayer player;
            PanelMirror mirror;
        };
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    state.player = openPanel(helper, network, true);
                    state.mirror = new PanelMirror(state.player);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    assertInSync(helper, state.mirror, network);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.packets == 0, "Sent the list again without a change");
                    network.insert(TestNetwork.distinctItem(3), 100);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.sentCells == 1,
                            "One cell changed but " + state.mirror.sentCells + " were sent");
                    assertInSync(helper, state.mirror, network);
                    network.replaceCell(1, 0, ItemStack.EMPTY);
                    network.replaceCell(1, 9, AEItems.ITEM_CELL_1K.stack());
                    network.drives().getFirst().setPriority(7);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.sentCells == 2,
                            "Two cells changed but " + state.mirror.sentCells + " were sent");
                    assertInSync(helper, state.mirror, network);
                    var drive = network.drives().get(1);
                    drive.getLevel().destroyBlock(drive.getBlockPos(), false);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    assertInSync(helper, state.mirror, network);
                    // Opening the panel again starts from scratch.
                    state.player.menu().getMenuHost().setCurrentExtendedUI(ExtendedUIType.NONE);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    state.mirror = new PanelMirror(state.player);
                    state.player.menu().getMenuHost().setCurrentExtendedUI(ExtendedUIType.DRIVE);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    assertInSync(helper, state.mirror, network);
                    state.player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void drivesAreOutOfReachWithoutTheCard(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        network.fillWithDistinctItems(63);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    var player = openPanel(helper, network, false);
                    var drive = network.drives().getFirst();
                    player.menu().handleDriveAction(player.get(), new DriveActionPacket(
                            DriveActionPacket.Action.CELL_CLICK, drive.getBlockPos().asLong(), 0, 0, null));
                    helper.assertTrue(player.menu().getCarried().isEmpty(), "Took a cell without the Drive Card");
                    helper.assertFalse(drive.getInternalInventory().getStackInSlot(0).isEmpty(), "The cell is gone");
                    player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void cellsMoveBetweenDriveAndPlayer(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 2, 1);
        network.fillWithDistinctItems(63);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    var player = openPanel(helper, network, true);
                    var menu = player.menu();
                    var first = network.drives().get(0);
                    var second = network.drives().get(1);
                    var cell = first.getInternalInventory().getStackInSlot(0).copy();
                    menu.handleDriveAction(player.get(), new DriveActionPacket(
                            DriveActionPacket.Action.CELL_CLICK, first.getBlockPos().asLong(), 0, 1, null));
                    helper.assertTrue(first.getInternalInventory().getStackInSlot(0).isEmpty(),
                            "Shift-click left the cell in the drive");
                    int slot = player.get().getInventory().findSlotMatchingItem(cell);
                    helper.assertTrue(slot >= 0, "The cell did not reach the inventory intact");
                    // The player only sees the second drive, so that is where the cell belongs.
                    menu.handleDriveVisibleOrder(new DriveVisibleOrderPacket(List.of(second.getBlockPos().asLong())));
                    var menuSlot = menu.slots.stream().filter(candidate ->
                            candidate.container == player.get().getInventory()
                                    && candidate.getContainerSlot() == slot).findFirst().orElseThrow();
                    menu.quickMoveStack(player.get(), menuSlot.index);
                    helper.assertTrue(player.get().getInventory().getItem(slot).isEmpty(), "The cell was not moved");
                    helper.assertTrue(ItemStack.matches(second.getInternalInventory().getStackInSlot(0), cell),
                            "The cell is not in the drive the player sees");
                    helper.assertTrue(network.stored(AEItemKey.of(Items.STONE)) == 0, "Unexpected items");
                    player.close();
                })
                .thenSucceed();
    }
}
