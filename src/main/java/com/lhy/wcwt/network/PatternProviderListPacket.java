package com.lhy.wcwt.network;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/**
 * Server -> client: the pattern providers on the terminal's network. After a {@code complete} packet, later ones only
 * contain the entries that changed.
 *
 * @param order ids of all providers in the order they are shown, or empty if that did not change
 * @param resolvedSearchText the answer to the search text of the request this packet belongs to, if any
 */
public record PatternProviderListPacket(boolean complete, List<Long> order, List<Entry> entries,
                                        String resolvedSearchText) implements CustomPacketPayload {
    public static final Type<PatternProviderListPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "pattern_provider_list"));

    // 解码侧防御上限：必须 ≥ 配置允许的最大值（编码条目数由配置在服务端截断）。
    private static final StreamCodec<RegistryFriendlyByteBuf, Int2ObjectMap<ItemStack>> SLOTS_CODEC =
            ByteBufCodecs.map(Int2ObjectArrayMap::new, ByteBufCodecs.SHORT.map(Short::intValue, Integer::shortValue),
                    ItemStack.OPTIONAL_STREAM_CODEC, WcwtServerConfig.MAX_SYNCED_PROVIDER_SLOTS);

    public static final StreamCodec<RegistryFriendlyByteBuf, PatternProviderListPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            PatternProviderListPacket::complete,
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()),
            PatternProviderListPacket::order,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            PatternProviderListPacket::entries,
            ByteBufCodecs.STRING_UTF8,
            PatternProviderListPacket::resolvedSearchText,
            PatternProviderListPacket::new);

    public static PatternProviderListPacket unchanged() {
        return new PatternProviderListPacket(false, List.of(), List.of(), "");
    }

    public PatternProviderListPacket withSearchText(String text) {
        return new PatternProviderListPacket(complete, order, entries, text);
    }

    /** Applies this packet to the entries the client knows. */
    public List<Entry> applyTo(List<Entry> known) {
        if (complete) {
            return entries;
        }
        var byId = new LinkedHashMap<Long, Entry>();
        known.forEach(entry -> byId.put(entry.providerId(), entry));
        entries.forEach(entry -> byId.put(entry.providerId(), entry));
        return order.isEmpty() ? List.copyOf(byId.values())
                : order.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PatternProviderListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> handleClient(packet));
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(PatternProviderListPacket packet) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
            menu.receivePatternProviders(packet);
            if (minecraft.screen instanceof WirelessComprehensiveWorkTerminalScreen screen
                    && screen.getMenu() == menu) {
                screen.takePatternProviders();
            }
            // JEI and terminal settings can replace the screen. It takes the list when it is shown again.
        }
    }

    public record Location(@Nullable BlockPos pos, @Nullable ResourceKey<Level> dimension, @Nullable Direction face) {
        public static final Location UNKNOWN = new Location(null, null, null);
    }

    public record Entry(long providerId, PatternContainerGroup group, int inventorySize,
                        Int2ObjectMap<ItemStack> slots, Location location) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
                (buf, entry) -> entry.write(buf),
                Entry::read);

        @Nullable
        public BlockPos pos() {
            return location.pos();
        }

        @Nullable
        public ResourceKey<Level> dimension() {
            return location.dimension();
        }

        @Nullable
        public Direction face() {
            return location.face();
        }

        private static Entry read(RegistryFriendlyByteBuf buf) {
            long providerId = buf.readVarLong();
            var group = PatternContainerGroup.readFromPacket(buf);
            int inventorySize = buf.readVarInt();
            var slots = SLOTS_CODEC.decode(buf);
            return new Entry(providerId, group, inventorySize, slots, new Location(
                    buf.readNullable(reader -> reader.readBlockPos()),
                    buf.readNullable(reader -> reader.readResourceKey(Registries.DIMENSION)),
                    buf.readNullable(reader -> reader.readEnum(Direction.class))));
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarLong(providerId);
            group.writeToPacket(buf);
            buf.writeVarInt(inventorySize);
            SLOTS_CODEC.encode(buf, slots);
            buf.writeNullable(location.pos(), (writer, pos) -> writer.writeBlockPos(pos));
            buf.writeNullable(location.dimension(), FriendlyByteBuf::writeResourceKey);
            buf.writeNullable(location.face(), FriendlyByteBuf::writeEnum);
        }
    }

    public record Request(boolean subscribe, String searchText) implements CustomPacketPayload {
        public static final Type<Request> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "pattern_provider_list_request"));
        public static final StreamCodec<ByteBuf, Request> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL,
                Request::subscribe,
                ByteBufCodecs.stringUtf8(WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH),
                Request::searchText,
                Request::new);

        public Request {
            searchText = WcwtPacketLimits.truncate(searchText, WcwtPacketLimits.MAX_SEARCH_TEXT_LENGTH);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Request packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                // Scope requests to the active terminal menu, where they share a server-side throttle.
                if (context.player() instanceof ServerPlayer player
                        && player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
                    menu.requestPatternProviderList(player, packet.subscribe(), packet.searchText(), false);
                }
            });
        }
    }

    /** Renew automatic refresh and send a snapshot only if the client is behind. */
    public record Refresh(int containerId) implements CustomPacketPayload {
        public static final Type<Refresh> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "pattern_provider_list_refresh"));
        public static final StreamCodec<ByteBuf, Refresh> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(Refresh::new, Refresh::containerId);

        @Override
        public Type<Refresh> type() {
            return TYPE;
        }

        public static void handle(Refresh packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                        && player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                        && menu.containerId == packet.containerId()) {
                    menu.requestPatternProviderList(player, true, "", true);
                }
            });
        }
    }
}
