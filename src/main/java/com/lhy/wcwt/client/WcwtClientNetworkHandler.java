package com.lhy.wcwt.client;

import com.google.common.collect.Maps;
import com.extendedae_plus.client.screen.ProviderSelectScreen;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.OpenEaepProviderSelectScreenPacket;
import com.lhy.wcwt.network.PatternProviderFocusPacket;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.WcwtRestockAmountsPacket;
import com.lhy.wcwt.network.WcwtUpdateRestockPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public final class WcwtClientNetworkHandler {
    private WcwtClientNetworkHandler() {
    }

    public static void handlePatternProviderList(PatternProviderListPacket packet) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || !(minecraft.player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu)
                || menu.containerId != packet.containerId()) {
            return;
        }
        if (minecraft.screen instanceof WirelessComprehensiveWorkTerminalScreen screen && screen.getMenu() == menu) {
            menu.deferClientPatternProviders(null);
            screen.updatePatternProviders(packet.entries());
        } else {
            menu.deferClientPatternProviders(packet);
        }
    }

    public static void handleDriveList(com.lhy.wcwt.network.DriveListPacket packet) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof WirelessComprehensiveWorkTerminalScreen terminal) {
            terminal.updateDriveList(packet.drives());
        } else if (screen instanceof com.lhy.wcwt.client.gui.WcwtDrivePrioritySubScreen sub) {
            sub.getParent().updateDriveList(packet.drives());
        }
    }

    public static void handleDriveCellDetail(com.lhy.wcwt.network.DriveCellDetailPacket packet) {
        if (Minecraft.getInstance().screen instanceof WirelessComprehensiveWorkTerminalScreen screen) {
            screen.updateDriveCellDetail(packet);
        }
    }

    public static void handlePatternProviderFocus(PatternProviderFocusPacket packet) {
        if (Minecraft.getInstance().screen instanceof WirelessComprehensiveWorkTerminalScreen screen) {
            screen.focusPatternProviderSlot(packet.providerId(), packet.slot());
        }
    }

    @SuppressWarnings("deprecation")
    public static void handleRestockAmounts(WcwtRestockAmountsPacket packet) {
        HashMap<Item, Long> map = Maps.newHashMapWithExpectedSize(packet.items().size());
        packet.items().forEach((itemId, count) ->
                BuiltInRegistries.ITEM.getOptional(itemId).ifPresent(item -> map.put(item, count)));
        WcwtRestockState.update(packet.enabled(), map);
    }

    public static void handleUpdateRestock(WcwtUpdateRestockPacket packet) {
        var player = Minecraft.getInstance().player;
        if (player != null && packet.slot() >= 0 && packet.slot() < player.getInventory().getContainerSize()) {
            player.getInventory().getItem(packet.slot()).setCount(packet.amount());
        }
    }

    public static void openEaepProviderSelectScreen(OpenEaepProviderSelectScreenPacket packet) {
        if (ModList.get().isLoaded("extendedae_plus")) {
            EaepScreen.open(packet);
        }
    }

    // Keep the optional screen out of the shared packet handler's class verification.
    private static final class EaepScreen {
        static void open(OpenEaepProviderSelectScreenPacket packet) {
            Minecraft minecraft = Minecraft.getInstance();
            List<Long> ids = new ArrayList<>(packet.entries().size());
            List<String> names = new ArrayList<>(packet.entries().size());
            List<Integer> emptySlots = new ArrayList<>(packet.entries().size());
            for (var entry : packet.entries()) {
                ids.add(entry.providerId());
                names.add(entry.providerName());
                emptySlots.add(entry.emptySlots());
            }
            minecraft.setScreen(new ProviderSelectScreen(minecraft.screen, ids, names, emptySlots));
        }
    }
}
