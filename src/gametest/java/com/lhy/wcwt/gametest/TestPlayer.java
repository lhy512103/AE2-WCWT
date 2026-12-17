package com.lhy.wcwt.gametest;

import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.mojang.authlib.GameProfile;
import appeng.api.config.Actionable;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.locator.MenuLocators;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A logged-in survival player whose outgoing packets stay readable. */
public final class TestPlayer implements AutoCloseable {
    private final ServerPlayer player;
    private final Connection connection;
    private final EmbeddedChannel channel;

    private TestPlayer(ServerPlayer player, Connection connection, EmbeddedChannel channel) {
        this.player = player;
        this.connection = connection;
        this.channel = channel;
    }

    public static TestPlayer join(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var id = UUID.randomUUID();
        var cookie = CommonListenerCookie.createInitial(
                new GameProfile(id, "wcwt" + id.toString().substring(0, 8)), false);
        var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        var test = new TestPlayer(player, connection, channel);
        test.drain();
        return test;
    }

    public ServerPlayer get() {
        return player;
    }

    /** Puts a charged terminal linked to the access point into the slot. */
    public ItemStack giveTerminal(int slot, GlobalPos accessPoint) {
        player.getInventory().setItem(slot,
                linked(ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get(), accessPoint));
        return player.getInventory().getItem(slot);
    }

    public static ItemStack linked(WirelessTerminalItem item, GlobalPos accessPoint) {
        var terminal = new ItemStack(item);
        WirelessTerminalItem.LINKABLE_HANDLER.link(terminal, accessPoint);
        item.injectAEPower(terminal, item.getAEMaxPower(terminal), Actionable.MODULATE);
        return terminal;
    }

    public static void install(ItemStack terminal, ItemStack... cards) {
        var item = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        var upgrades = item.getUpgrades(terminal);
        for (var card : cards) {
            if (!upgrades.addItems(card).isEmpty()) {
                throw new IllegalStateException("Upgrade card does not fit: " + card);
            }
        }
    }

    public WirelessComprehensiveWorkTerminalMenu openTerminal(int slot) {
        var item = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        if (!item.openFromInventory(player, MenuLocators.forInventorySlot(slot))) {
            throw new IllegalStateException("The terminal did not open");
        }
        return menu();
    }

    public WirelessComprehensiveWorkTerminalMenu menu() {
        if (player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
            return menu;
        }
        throw new IllegalStateException("Expected the terminal menu but found " + player.containerMenu);
    }

    /** Everything sent to this player since the last call. */
    public List<Packet<?>> drain() {
        // The server holds packets back until the end of its tick.
        connection.flushChannel();
        channel.runPendingTasks();
        var packets = new ArrayList<Packet<?>>();
        Object message;
        while ((message = channel.readOutbound()) != null) {
            if (message instanceof ClientboundBundlePacket bundle) {
                bundle.subPackets().forEach(packets::add);
            } else if (message instanceof Packet<?> packet) {
                packets.add(packet);
            }
        }
        return packets;
    }

    public static <T extends CustomPacketPayload> List<T> payloads(List<Packet<?>> packets, Class<T> type) {
        return packets.stream()
                .filter(ClientboundCustomPayloadPacket.class::isInstance)
                .map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
                .filter(type::isInstance).map(type::cast).toList();
    }

    public <T> int encodedSize(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T payload) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess(), ConnectionType.NEOFORGE);
        try {
            codec.encode(buf, payload);
            return buf.readableBytes();
        } finally {
            buf.release();
        }
    }

    /** Size on the wire, before compression. */
    @SuppressWarnings("unchecked")
    public int encodedSize(Packet<?> packet) {
        var protocol = GameProtocols.CLIENTBOUND_TEMPLATE.bind(
                RegistryFriendlyByteBuf.decorator(player.registryAccess(), ConnectionType.NEOFORGE));
        var buf = Unpooled.buffer();
        try {
            ((StreamCodec<io.netty.buffer.ByteBuf, Object>) (Object) protocol.codec()).encode(buf, packet);
            return buf.readableBytes();
        } finally {
            buf.release();
        }
    }

    @Override
    public void close() {
        player.closeContainer();
        player.getInventory().clearContent();
        player.server.getPlayerList().remove(player);
    }
}
