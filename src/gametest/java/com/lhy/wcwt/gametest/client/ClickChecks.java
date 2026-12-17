package com.lhy.wcwt.gametest.client;

import appeng.api.config.Settings;
import appeng.api.config.SortOrder;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.widgets.ExtendedUIButton;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Clicks around in the open terminal, with and without an item on the cursor, and looks at what that did. */
final class ClickChecks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PAUSE = 10;

    private final Minecraft mc;
    private final List<Runnable> steps = new ArrayList<>();
    private int ticks;

    ClickChecks(Minecraft mc) {
        this.mc = mc;
        WcwtClientConfig.markGuideTopicSeen("toolkit");

        // The game ignores the first release after a screen was opened, so this one is for nothing.
        steps.add(() -> press(right() - 20, bottom() - 3));
        steps.add(() -> release(right() - 20, bottom() - 3));
        carry(Items.COBBLESTONE, 5);
        click(0, "toolkit button");
        expectCarried("extension button keeps the carried item", 5);
        // The panel is 134 x 186 and sticks out of the lower right corner.
        steps.add(() -> press(right() + 60, bottom() - 186 + 6));
        steps.add(() -> release(right() + 60, bottom() - 186 + 6));
        expectCarried("background of a panel keeps the carried item", 5);
        steps.add(() -> press(right() + 120, bottom() - 186 + 2));
        steps.add(() -> release(right() + 120, bottom() - 186 + 2));
        expectCarried("closing a panel keeps the carried item", 5);

        carry(Items.AIR, 0);
        onServer(player -> menu(player).getSlots(SlotSemantics.CRAFTING_GRID).getFirst()
                .set(new ItemStack(Items.OAK_LOG, 16)));
        clickSlot(SlotSemantics.CRAFTING_RESULT);
        expectCarried("a click on the crafting result crafts once", 4);
        clickSlot(SlotSemantics.CRAFTING_RESULT);
        expectCarried("a click with products on the cursor crafts once", 8);

        carry(Items.AIR, 0);
        onServer(player -> {
            menu(player).setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
            menu(player).getSlots(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT).getFirst()
                    .set(new ItemStack(Items.STONE, 16));
        });
        steps.add(() -> {
            var recipe = screen().getMenu().getManualStonecutterRecipes().stream()
                    .filter(candidate -> candidate.value().getResultItem(mc.level.registryAccess()).is(Items.STONE_SLAB))
                    .findFirst().orElseThrow().id();
            PacketDistributor.sendToServer(new ManualStonecutterRecipePacket(recipe));
        });
        clickSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
        expectCarried("a click on the stonecutter result crafts once", 2);
        clickSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
        expectCarried("a click with products of the stonecutter on the cursor crafts once", 4);

        carry(Items.AIR, 0);
        var sortOrder = new SortOrder[1];
        steps.add(() -> sortOrder[0] = screen().getSortBy());
        steps.add(() -> clickSortButton(0));
        steps.add(() -> clickSortButton(1));
        steps.add(() -> report("a right click on a setting goes back to the previous value",
                sortOrder[0], screen().getSortBy()));
    }

    private void clickSortButton(int button) {
        var widget = screen().children().stream().filter(SettingToggleButton.class::isInstance)
                .map(SettingToggleButton.class::cast).filter(candidate -> candidate.getSetting() == Settings.SORT_BY)
                .findFirst().orElseThrow();
        screen().mouseClicked(widget.getX() + 4, widget.getY() + 4, button);
        screen().mouseReleased(widget.getX() + 4, widget.getY() + 4, button);
    }

    private static void report(String check, Object expected, Object actual) {
        if (expected.equals(actual)) {
            LOGGER.info("CLIENTBENCH click check passed: {}", check);
        } else {
            LOGGER.error("CLIENTBENCH click check FAILED: {}: expected {} but got {}", check, expected, actual);
        }
    }

    /** Returns whether there is more to do. Has to be called once per tick. */
    boolean tick() {
        int step = ticks / PAUSE;
        if (ticks++ % PAUSE == 0 && step < steps.size()) {
            steps.get(step).run();
        }
        return step <= steps.size();
    }

    private WirelessComprehensiveWorkTerminalScreen screen() {
        return (WirelessComprehensiveWorkTerminalScreen) mc.screen;
    }

    private int right() {
        return screen().getGuiLeft() + screen().getXSize();
    }

    private int bottom() {
        return screen().getGuiTop() + screen().getYSize();
    }

    private void press(double x, double y) {
        screen().mouseClicked(x, y, 0);
    }

    private void release(double x, double y) {
        screen().mouseReleased(x, y, 0);
    }

    private void click(int index, String what) {
        int[] position = new int[2];
        steps.add(() -> {
            var button = screen().children().stream().filter(ExtendedUIButton.class::isInstance)
                    .map(ExtendedUIButton.class::cast).filter(candidate -> candidate.visible).skip(index).findFirst()
                    .orElseThrow(() -> new IllegalStateException("There is no " + what));
            position[0] = button.getX() + 8;
            position[1] = button.getY() + 8;
            press(position[0], position[1]);
        });
        steps.add(() -> release(position[0], position[1]));
    }

    private void clickSlot(SlotSemantic semantic) {
        int[] position = new int[2];
        steps.add(() -> {
            var slot = screen().getMenu().getSlots(semantic).getFirst();
            position[0] = screen().getGuiLeft() + slot.x + 8;
            position[1] = screen().getGuiTop() + slot.y + 8;
            press(position[0], position[1]);
        });
        steps.add(() -> release(position[0], position[1]));
    }

    private void onServer(Consumer<ServerPlayer> action) {
        steps.add(() -> mc.getSingleplayerServer().execute(() -> action.accept(
                mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()))));
    }

    private static WirelessComprehensiveWorkTerminalMenu menu(ServerPlayer player) {
        return (WirelessComprehensiveWorkTerminalMenu) player.containerMenu;
    }

    private void carry(Item item, int count) {
        onServer(player -> {
            menu(player).setCarried(new ItemStack(item, count));
            player.containerMenu.broadcastChanges();
        });
    }

    private void expectCarried(String check, int count) {
        onServer(player -> report(check, count, player.containerMenu.getCarried().getCount()));
    }
}
