package com.lhy.wcwt.network;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.helpers.patternprovider.PatternContainer;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.PatternDiskUploadCompat;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.util.PatternProviderIds;
import com.lhy.wcwt.util.PatternProviderSorts;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record PatternProviderListPacket(List<Entry> entries, String resolvedSearchText) implements CustomPacketPayload {
    private static final boolean DEBUG_PERF = Boolean.getBoolean("wcwt.debug.perf");
    /** More providers than this in one list is not a real network; entries past it are dropped with a warning. */
    private static final int MAX_SYNCED_PROVIDERS = 4096;
    private static final java.util.concurrent.atomic.AtomicBoolean TOTAL_LIMIT_WARNED =
            new java.util.concurrent.atomic.AtomicBoolean();

    public static final Type<PatternProviderListPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WcwtMod.MOD_ID, "pattern_provider_list"));

    // 解码侧防御上限：必须 ≥ 配置允许的最大值（编码条目数由配置在服务端截断）。
    private static final StreamCodec<RegistryFriendlyByteBuf, Int2ObjectMap<ItemStack>> SLOTS_CODEC =
            ByteBufCodecs.map(Int2ObjectArrayMap::new, ByteBufCodecs.SHORT.map(Short::intValue, Integer::shortValue),
                    ItemStack.OPTIONAL_STREAM_CODEC, WcwtServerConfig.MAX_SYNCED_PROVIDER_SLOTS);

    public static final StreamCodec<RegistryFriendlyByteBuf, PatternProviderListPacket> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            PatternProviderListPacket::entries,
            ByteBufCodecs.STRING_UTF8,
            PatternProviderListPacket::resolvedSearchText,
            PatternProviderListPacket::new);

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
        if (minecraft.player == null
                || !(minecraft.player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu)) {
            return;
        }
        if (minecraft.screen instanceof WirelessComprehensiveWorkTerminalScreen screen && screen.getMenu() == menu) {
            menu.takeDeferredClientPatternProviderList();
            screen.updatePatternProviders(packet.entries(), packet.resolvedSearchText());
        } else {
            // JEI and terminal settings can replace the screen while the same menu remains subscribed.
            menu.deferClientPatternProviderList(packet);
        }
    }

    public record Entry(long providerId,
                        PatternContainerGroup group,
                        String mappedDisplayName,
                        int inventorySize,
                        Int2ObjectMap<ItemStack> slots,
                        @Nullable BlockPos pos,
                        @Nullable ResourceKey<Level> dimension,
                        @Nullable Direction face) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
                (buf, entry) -> entry.write(buf),
                Entry::read);

        private static Entry read(RegistryFriendlyByteBuf buf) {
            long providerId = buf.readVarLong();
            PatternContainerGroup group = PatternContainerGroup.readFromPacket(buf);
            String mappedDisplayName = buf.readUtf();
            int inventorySize = buf.readVarInt();
            var slots = SLOTS_CODEC.decode(buf);
            BlockPos pos = buf.readBoolean() ? BlockPos.of(buf.readLong()) : null;
            ResourceKey<Level> dimension = buf.readBoolean() ? buf.readResourceKey(Registries.DIMENSION) : null;
            Direction face = buf.readBoolean() ? buf.readEnum(Direction.class) : null;
            return new Entry(providerId, group, mappedDisplayName, inventorySize, slots, pos, dimension, face);
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarLong(providerId);
            group.writeToPacket(buf);
            buf.writeUtf(mappedDisplayName);
            buf.writeVarInt(inventorySize);
            SLOTS_CODEC.encode(buf, slots);
            buf.writeBoolean(pos != null);
            if (pos != null) {
                buf.writeLong(pos.asLong());
            }
            buf.writeBoolean(dimension != null);
            if (dimension != null) {
                buf.writeResourceKey(dimension);
            }
            buf.writeBoolean(face != null);
            if (face != null) {
                buf.writeEnum(face);
            }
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

    public static PatternProviderListPacket buildForPlayer(ServerPlayer player) {
        return buildForPlayer(player, "");
    }

    public static PatternProviderListPacket buildForPlayer(ServerPlayer player, @Nullable String searchText) {
        return buildForPlayer(player, searchText, scanProvidersFor(player));
    }

    /** Builds the list from providers the caller already resolved, usually the menu's per-tick cache. */
    public static PatternProviderListPacket buildForPlayer(ServerPlayer player, @Nullable String searchText,
                                                            List<PatternContainer> providers) {
        long totalStartNs = DEBUG_PERF ? System.nanoTime() : 0L;
        String resolvedSearchText = normalizeSearchText(searchText);
        var entries = new ArrayList<Entry>();
        int copiedNonEmptySlots = 0;
        int totalInventorySlots = 0;
        int maxSyncedSlots = WcwtServerConfig.maxSyncedSlotsPerProvider();
        // The whole packet has to fit Minecraft's size limit; the per-provider limit alone does not bound it.
        int maxSyncedTotal = WcwtServerConfig.maxSyncedSlotsTotal();
        int droppedProviders = 0;
        for (var container : providers) {
            InternalInventory inv = container.getTerminalPatternInventory();
            if (inv == null || container.getTerminalGroup() == null) {
                continue;
            }
            if (entries.size() >= MAX_SYNCED_PROVIDERS) {
                droppedProviders++;
                continue;
            }
            totalInventorySlots += inv.size();
            var slots = new Int2ObjectArrayMap<ItemStack>();
            // SLOTS_CODEC 的 map 上限为 MAX_SYNCED_PROVIDER_SLOTS，slot 索引以 short 编码；
            // 超限会导致整包编码失败并断开客户端，这里截断并告警。
            int truncatedSlots = 0;
            for (int i = 0; i < inv.size(); i++) {
                var stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (slots.size() >= maxSyncedSlots || i > Short.MAX_VALUE || copiedNonEmptySlots >= maxSyncedTotal) {
                    truncatedSlots++;
                    continue;
                }
                slots.put(i, stack.copy());
                copiedNonEmptySlots++;
            }
            if (truncatedSlots > 0 && copiedNonEmptySlots < maxSyncedTotal) {
                WcwtMod.LOGGER.warn(
                        "Pattern provider '{}' has too many pattern slots to sync; {} non-empty slots not shown in the terminal (limit {} per provider, configurable via maxSyncedSlotsPerProvider)",
                        providerLogName(container), truncatedSlots, maxSyncedSlots);
            }
            var location = getLocation(container);
            entries.add(new Entry(PatternProviderIds.idOf(container), container.getTerminalGroup(), getMappedProviderDisplayName(container), inv.size(), slots,
                    location.pos, location.dimension, location.face));
        }

        if ((copiedNonEmptySlots >= maxSyncedTotal || droppedProviders > 0) && TOTAL_LIMIT_WARNED.compareAndSet(false, true)) {
            WcwtMod.LOGGER.warn(
                    "Pattern provider list for '{}' hit the sync limit ({} providers dropped, at most {} patterns synced, configurable via maxSyncedSlotsTotal); patterns beyond it are not shown in the terminal",
                    player.getScoreboardName(), droppedProviders, maxSyncedTotal);
        }
        if (DEBUG_PERF) {
            long totalNs = System.nanoTime() - totalStartNs;
            WcwtMod.LOGGER.info(
                    "WCWT perf: providerList build player={}, totalMs={}, providers={}, inventorySlots={}, copiedStacks={}",
                    player.getScoreboardName(),
                    String.format(java.util.Locale.ROOT, "%.3f", totalNs / 1_000_000.0D),
                    providers.size(),
                    totalInventorySlots,
                    copiedNonEmptySlots);
        }

        return new PatternProviderListPacket(entries, resolvedSearchText);
    }

    /** A fresh scan for callers without a terminal menu cache. */
    private static List<PatternContainer> scanProvidersFor(ServerPlayer player) {
        var menu = player.containerMenu;
        if (!(menu instanceof appeng.menu.AEBaseMenu baseMenu)) {
            return List.of();
        }
        var target = baseMenu.getTarget();
        if (!(target instanceof appeng.api.networking.security.IActionHost host) || host.getActionableNode() == null) {
            return List.of();
        }
        var grid = host.getActionableNode().getGrid();
        if (grid == null) {
            return List.of();
        }

        var providers = new ArrayList<PatternContainer>();
        for (var machineClass : grid.getMachineClasses()) {
            if (!PatternContainer.class.isAssignableFrom(machineClass)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Class<? extends PatternContainer> containerClass = (Class<? extends PatternContainer>) machineClass;
            for (var container : grid.getActiveMachines(containerClass)) {
                if (container == null || !container.isVisibleInTerminal()) {
                    continue;
                }
                InternalInventory inv = container.getTerminalPatternInventory();
                if (inv == null || (inv.size() == 0 && !PatternDiskUploadCompat.supports(inv))) {
                    continue;
                }
                if (container.getTerminalGroup() == null) {
                    continue;
                }
                providers.add(container);
            }
        }
        PatternProviderSorts.sortStable(providers);
        return providers;
    }

    private static Location getLocation(PatternContainer container) {
        if (container instanceof appeng.helpers.patternprovider.PatternProviderLogicHost host) {
            BlockEntity be = host.getBlockEntity();
            if (be != null && be.getLevel() != null) {
                return new Location(be.getBlockPos(), be.getLevel().dimension(), getSingleTarget(host));
            }
        }
        if (container instanceof BlockEntity be && be.getLevel() != null) {
            return new Location(be.getBlockPos(), be.getLevel().dimension(), null);
        }
        if (container instanceof appeng.parts.AEBasePart part && part.getLevel() != null) {
            return new Location(part.getBlockEntity().getBlockPos(), part.getLevel().dimension(), part.getSide());
        }
        return new Location(null, null, null);
    }

    public static int providerMetadataHash(PatternContainer provider) {
        return 31 * Objects.hashCode(provider.getTerminalGroup()) + getLocation(provider).hashCode();
    }

    @Nullable
    private static Direction getSingleTarget(appeng.helpers.patternprovider.PatternProviderLogicHost host) {
        var targets = host.getTargets();
        return targets != null && targets.size() == 1 ? targets.iterator().next() : null;
    }

    private static String getMappedProviderDisplayName(PatternContainer provider) {
        // Leave empty so the client renders PatternContainerGroup.name() in the
        // player's language. Resolving Component.getString() here would freeze
        // the server language (usually en_us) into the list.
        return "";
    }

    private static String providerLogName(PatternContainer provider) {
        if (provider == null || provider.getTerminalGroup() == null) {
            return "";
        }
        return provider.getTerminalGroup().name().getString();
    }

    private static String normalizeSearchText(@Nullable String searchText) {
        if (searchText == null) {
            return "";
        }
        String trimmed = searchText.trim();
        return trimmed.isEmpty() ? "" : trimmed;
    }

    private record Location(@Nullable BlockPos pos, @Nullable ResourceKey<Level> dimension, @Nullable Direction face) {
    }
}
