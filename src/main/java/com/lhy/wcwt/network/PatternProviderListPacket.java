package com.lhy.wcwt.network;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.helpers.patternprovider.PatternContainer;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.util.PatternProviderSorts;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import com.lhy.wcwt.compat.minecraft.network.RegistryFriendlyByteBuf;
import com.lhy.wcwt.compat.minecraft.network.codec.ByteBufCodecs;
import com.lhy.wcwt.compat.minecraft.network.codec.StreamCodec;
import com.lhy.wcwt.compat.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record PatternProviderListPacket(int containerId, List<Entry> entries) implements CustomPacketPayload {
    private static final boolean DEBUG_PERF = Boolean.getBoolean("wcwt.debug.perf");

    public static final Type<PatternProviderListPacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "pattern_provider_list"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Int2ObjectMap<ItemStack>> SLOTS_CODEC = StreamCodec.of(
            (buf, slots) -> {
                buf.writeVarInt(slots.size());
                for (var entry : slots.int2ObjectEntrySet()) {
                    buf.writeShort(entry.getIntKey());
                    buf.writeItem(entry.getValue());
                }
            },
            buf -> {
                int size = buf.readVarInt();
                Int2ObjectMap<ItemStack> result = new Int2ObjectArrayMap<>(size);
                for (int i = 0; i < size; i++) {
                    result.put((int) buf.readShort(), buf.readItem());
                }
                return result;
            });

    public static final StreamCodec<RegistryFriendlyByteBuf, PatternProviderListPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.containerId());
                buf.writeVarInt(packet.entries().size());
                for (var entry : packet.entries()) {
                    Entry.STREAM_CODEC.encode(buf, entry);
                }
            },
            buf -> {
                int containerId = buf.readVarInt();
                int size = buf.readVarInt();
                List<Entry> entries = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    entries.add(Entry.STREAM_CODEC.decode(buf));
                }
                return new PatternProviderListPacket(containerId, entries);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PatternProviderListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.lhy.wcwt.client.WcwtClientNetworkHandler.handlePatternProviderList(packet)));
    }

    public boolean sameContents(@Nullable PatternProviderListPacket previous) {
        if (previous == null || previous.containerId() != containerId || previous.entries().size() != entries.size()) {
            return false;
        }
        for (int i = 0; i < entries.size(); i++) {
            if (!entries.get(i).sameContents(previous.entries().get(i))) {
                return false;
            }
        }
        return true;
    }

    public record Entry(long providerId,
                        PatternContainerGroup group,
                        int inventorySize,
                        Int2ObjectMap<ItemStack> slots,
                        @Nullable BlockPos pos,
                        @Nullable ResourceKey<Level> dimension,
                        @Nullable Direction face) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
                (buf, entry) -> entry.write(buf),
                Entry::read);

        private boolean sameContents(Entry previous) {
            if (providerId != previous.providerId || inventorySize != previous.inventorySize
                    || !Objects.equals(group, previous.group) || !Objects.equals(pos, previous.pos)
                    || !Objects.equals(dimension, previous.dimension) || face != previous.face
                    || slots.size() != previous.slots.size()) {
                return false;
            }
            // Snapshots write occupied slots in inventory order.
            var previousSlots = previous.slots.int2ObjectEntrySet().iterator();
            for (var slot : slots.int2ObjectEntrySet()) {
                var previousSlot = previousSlots.next();
                if (slot.getIntKey() != previousSlot.getIntKey()
                        || !ItemStack.matches(slot.getValue(), previousSlot.getValue())) {
                    return false;
                }
            }
            return true;
        }

        private static Entry read(RegistryFriendlyByteBuf buf) {
            long providerId = buf.readVarLong();
            PatternContainerGroup group = PatternContainerGroup.readFromPacket(buf);
            int inventorySize = buf.readVarInt();
            var slots = SLOTS_CODEC.decode(buf);
            BlockPos pos = buf.readBoolean() ? BlockPos.of(buf.readLong()) : null;
            ResourceKey<Level> dimension = buf.readBoolean() ? buf.readResourceKey(Registries.DIMENSION) : null;
            Direction face = buf.readBoolean() ? buf.readEnum(Direction.class) : null;
            return new Entry(providerId, group, inventorySize, slots, pos, dimension, face);
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarLong(providerId);
            group.writeToPacket(buf);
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

    public record Request(int containerId, boolean forceSnapshot) implements CustomPacketPayload {
        public static final Type<Request> TYPE =
                new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "pattern_provider_list_request"));
        public static final StreamCodec<ByteBuf, Request> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Request::containerId,
                ByteBufCodecs.BOOL, Request::forceSnapshot,
                Request::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Request packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                        && player.containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu
                        && menu.containerId == packet.containerId()) {
                    menu.handlePatternProviderListRequest(player, packet.forceSnapshot());
                }
            });
        }
    }

    public static PatternProviderListPacket buildForPlayer(ServerPlayer player) {
        long totalStartNs = DEBUG_PERF ? System.nanoTime() : 0L;
        var entries = new ArrayList<Entry>();
        var menu = player.containerMenu;
        if (!(menu instanceof appeng.menu.AEBaseMenu baseMenu)) {
            return new PatternProviderListPacket(menu.containerId, List.of());
        }
        var target = baseMenu.getTarget();
        if (!(target instanceof appeng.api.networking.security.IActionHost host) || host.getActionableNode() == null) {
            return new PatternProviderListPacket(menu.containerId, List.of());
        }
        var grid = host.getActionableNode().getGrid();
        if (grid == null) {
            return new PatternProviderListPacket(menu.containerId, List.of());
        }

        var providers = new ArrayList<PatternContainer>();
        int machineClassCount = 0;
        for (var machineClass : grid.getMachineClasses()) {
            machineClassCount++;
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
                if (inv == null || inv.size() <= 0) {
                    continue;
                }
                var group = container.getTerminalGroup();
                if (group == null) {
                    continue;
                }
                providers.add(container);
            }
        }

        providers.sort(PatternProviderSorts.STABLE);
        int maxSyncedSlotsPerProvider = WcwtServerConfig.maxSyncedSlotsPerProvider();
        long id = 1;
        int copiedNonEmptySlots = 0;
        int totalInventorySlots = 0;
        for (var container : providers) {
            InternalInventory inv = container.getTerminalPatternInventory();
            totalInventorySlots += inv.size();
            var slots = new Int2ObjectArrayMap<ItemStack>();
            int nonEmptySlots = 0;
            int skippedNonEmptySlots = 0;
            for (int i = 0; i < inv.size(); i++) {
                var stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (nonEmptySlots >= maxSyncedSlotsPerProvider) {
                    skippedNonEmptySlots++;
                    continue;
                }
                slots.put(i, stack.copy());
                nonEmptySlots++;
                copiedNonEmptySlots++;
            }
            if (skippedNonEmptySlots > 0) {
                WcwtMod.LOGGER.warn(
                        "WCWT provider sync truncated provider={}, inventorySlots={}, syncedNonEmptySlots={}, skippedNonEmptySlots={}, limit={}",
                        container.getClass().getName(),
                        inv.size(),
                        nonEmptySlots,
                        skippedNonEmptySlots,
                        maxSyncedSlotsPerProvider);
            }
            var location = getLocation(container);
            entries.add(new Entry(id++, container.getTerminalGroup(), inv.size(), slots,
                    location.pos, location.dimension, location.face));
        }

        if (DEBUG_PERF) {
            long totalNs = System.nanoTime() - totalStartNs;
            WcwtMod.LOGGER.info(
                    "WCWT perf: providerList build player={}, totalMs={}, machineClasses={}, providers={}, inventorySlots={}, copiedStacks={}",
                    player.getScoreboardName(),
                    String.format(java.util.Locale.ROOT, "%.3f", totalNs / 1_000_000.0D),
                    machineClassCount,
                    providers.size(),
                    totalInventorySlots,
                    copiedNonEmptySlots);
        }

        return new PatternProviderListPacket(menu.containerId, entries);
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

    @Nullable
    private static Direction getSingleTarget(appeng.helpers.patternprovider.PatternProviderLogicHost host) {
        var targets = host.getTargets();
        return targets != null && targets.size() == 1 ? targets.iterator().next() : null;
    }

    private record Location(@Nullable BlockPos pos, @Nullable ResourceKey<Level> dimension, @Nullable Direction face) {
    }
}

