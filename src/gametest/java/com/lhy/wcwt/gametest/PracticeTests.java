package com.lhy.wcwt.gametest;

import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.practice.WcwtPractice;
import com.lhy.wcwt.practice.WcwtPracticeChapter;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PracticeTests {
    private static CuriosBridge.CurioSlotSpec terminalCurioSlot(TestPlayer player) {
        return CuriosBridge.getVisibleSlots(player.get()).stream()
                .filter(slot -> slot.identifier().equals("wireless_comprehensive_work_terminal")).findFirst().orElseThrow();
    }

    /** Nothing may be carried into the room or out of it. */
    @GameTest(template = "room", timeoutTicks = 200)
    public static void belongingsStayOutsideThePracticeRoom(GameTestHelper helper) {
        PracticeDimension.ensure(helper.getLevel().getServer());
        var player = TestPlayer.join(helper);
        var serverPlayer = player.get();
        var home = helper.absoluteVec(new Vec3(4, 2, 4));
        serverPlayer.moveTo(home);
        serverPlayer.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 7));
        serverPlayer.setHealth(11);
        var worn = new ItemStack(ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get());
        worn.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Mine"));
        boolean curios = CuriosBridge.isLoaded();

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    if (curios) {
                        terminalCurioSlot(player).handler().setStackInSlot(0, worn.copy());
                    }
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(WcwtPractice.start(serverPlayer, false, WcwtPracticeChapter.STORAGE),
                            "The practice room did not open");
                    helper.assertTrue(serverPlayer.level().dimension().equals(WcwtPractice.DIMENSION),
                            "The player is not in the practice room");
                    helper.assertFalse(serverPlayer.getInventory().contains(new ItemStack(Items.DIAMOND)),
                            "Diamonds got into the practice room");
                    if (curios) {
                        helper.assertTrue(terminalCurioSlot(player).handler().getStackInSlot(0).isEmpty(),
                                "The worn terminal got into the practice room");
                        terminalCurioSlot(player).handler().setStackInSlot(0, serverPlayer.getInventory().getItem(0).copy());
                    }
                    serverPlayer.setHealth(20);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    WcwtPractice.exit(serverPlayer);
                    helper.assertTrue(serverPlayer.level() == helper.getLevel()
                            && serverPlayer.position().distanceTo(home) < 1, "The player did not return");
                    helper.assertTrue(ItemStack.matches(serverPlayer.getInventory().getItem(3),
                            new ItemStack(Items.DIAMOND, 7)), "The inventory was not restored");
                    helper.assertTrue(serverPlayer.getInventory().items.stream().filter(stack -> !stack.isEmpty())
                            .count() == 1, "Practice items left the room");
                    helper.assertTrue(serverPlayer.getHealth() == 11, "The practice room healed the player");
                    if (curios) {
                        helper.assertTrue(ItemStack.matches(terminalCurioSlot(player).handler().getStackInSlot(0), worn),
                                "The worn terminal was not restored");
                    }
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(serverPlayer.getInventory().items.stream().filter(stack -> !stack.isEmpty())
                            .count() == 1, "Practice items appeared later");
                    player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void aChapterChosenTooSoonOpensLater(GameTestHelper helper) {
        PracticeDimension.ensure(helper.getLevel().getServer());
        var player = TestPlayer.join(helper);
        var serverPlayer = player.get();
        serverPlayer.moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(WcwtPractice.start(serverPlayer, false, WcwtPracticeChapter.STORAGE),
                            "The practice room did not open");
                    WcwtPractice.selectChapter(serverPlayer, WcwtPracticeChapter.MANUAL);
                    helper.assertTrue(practiceStep(serverPlayer) == WcwtPracticeChapter.STORAGE.firstStep().ordinal(),
                            "The practice room was rebuilt without a pause");
                })
                .thenIdle(5)
                // Players without a network connection are not ticked.
                .thenExecute(serverPlayer::doTick)
                .thenExecute(() -> helper.assertTrue(
                        practiceStep(serverPlayer) == WcwtPracticeChapter.STORAGE.firstStep().ordinal(),
                        "The practice room was rebuilt without a pause"))
                .thenIdle(25)
                .thenExecute(serverPlayer::doTick)
                .thenExecute(() -> {
                    helper.assertTrue(practiceStep(serverPlayer) == WcwtPracticeChapter.MANUAL.firstStep().ordinal(),
                            "The chosen chapter was forgotten");
                    WcwtPractice.exit(serverPlayer);
                    player.close();
                })
                .thenSucceed();
    }

    private static int practiceStep(ServerPlayer player) {
        return player.getPersistentData().getCompound("PlayerPersisted").getCompound("wcwtPractice").getInt("Step");
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void thePracticeRoomIsNoWayOutOfAFight(GameTestHelper helper) {
        PracticeDimension.ensure(helper.getLevel().getServer());
        var player = TestPlayer.join(helper);
        var serverPlayer = player.get();
        serverPlayer.moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        helper.startSequence()
                // New players cannot be hurt for three seconds.
                .thenIdle(62)
                .thenExecute(() -> {
                    helper.assertTrue(serverPlayer.hurt(helper.getLevel().damageSources().generic(), 1),
                            "The test did not hurt the player");
                    helper.assertFalse(WcwtPractice.start(serverPlayer, false, WcwtPracticeChapter.STORAGE),
                            "The practice room opened for a player who was just hurt");
                    player.close();
                })
                .thenSucceed();
    }
}
