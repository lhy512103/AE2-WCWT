package com.lhy.wcwt.gametest;

import appeng.api.stacks.AEItemKey;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerminalSmokeTests {
    @GameTest(template = "room", timeoutTicks = 200)
    public static void opensLinkedAndStaysOpen(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 2);
        network.addCell(0);
        var player = TestPlayer.join(helper);
        player.giveTerminal(0, network.accessPoint());
        player.get().moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(4, 2, 4)));
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    network.insert(AEItemKey.of(Items.STONE), 100);
                    var menu = player.openTerminal(0);
                    helper.assertTrue(menu.getLinkStatus().connected(), "The terminal should be linked");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(player.menu().getLinkStatus().connected(), "The terminal should stay linked");
                    helper.assertTrue(network.stored(AEItemKey.of(Items.STONE)) == 100, "Storage must be unchanged");
                    player.close();
                })
                .thenSucceed();
    }
}
