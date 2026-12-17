package com.lhy.wcwt.gametest;

import appeng.api.stacks.AEKey;
import appeng.core.network.clientbound.MEInventoryUpdatePacket;
import appeng.menu.me.common.GridInventoryEntry;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the client would show after the storage updates sent to it, following AE2's {@code Repo}. */
public final class RepoMirror {
    private final TestPlayer player;
    private final Map<Long, GridInventoryEntry> entries = new HashMap<>();
    private int received;

    public RepoMirror(TestPlayer player) {
        this.player = player;
    }

    public void receive() {
        receive(player.drain());
    }

    public void receive(List<Packet<?>> packets) {
        for (var update : TestPlayer.payloads(packets, MEInventoryUpdatePacket.class)) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.get().registryAccess(),
                    ConnectionType.NEOFORGE);
            try {
                MEInventoryUpdatePacket.STREAM_CODEC.encode(buf, update);
                apply(MEInventoryUpdatePacket.STREAM_CODEC.decode(buf));
            } finally {
                buf.release();
            }
        }
    }

    private void apply(MEInventoryUpdatePacket update) {
        if (update.fullUpdate()) {
            entries.clear();
        }
        for (var entry : update.entries()) {
            received++;
            var known = entries.get(entry.getSerial());
            if (!entry.isMeaningful()) {
                entries.remove(entry.getSerial());
            } else if (entry.getWhat() != null) {
                entries.put(entry.getSerial(), entry);
            } else if (known != null) {
                entries.put(entry.getSerial(), new GridInventoryEntry(entry.getSerial(), known.getWhat(),
                        entry.getStoredAmount(), entry.getRequestableAmount(), entry.isCraftable()));
            } else {
                throw new IllegalStateException("Update for an entry the client does not know");
            }
        }
    }

    /** The number of entries received since the last call. */
    public int takeReceived() {
        int result = received;
        received = 0;
        return result;
    }

    public long serialOf(AEKey key) {
        return entries.values().stream().filter(entry -> key.equals(entry.getWhat())).findFirst()
                .orElseThrow(() -> new IllegalStateException(key + " is not visible")).getSerial();
    }

    /** Describes the first difference to the network, or returns null if there is none. */
    public String differenceTo(TestNetwork network) {
        Map<AEKey, Long> stored = new HashMap<>();
        Set<AEKey> craftable = new HashSet<>();
        for (var entry : entries.values()) {
            if (entry.getStoredAmount() != 0) {
                stored.put(entry.getWhat(), entry.getStoredAmount());
            }
            if (entry.isCraftable()) {
                craftable.add(entry.getWhat());
            }
        }
        Map<AEKey, Long> expected = new HashMap<>();
        for (var entry : network.grid().getStorageService().getInventory().getAvailableStacks()) {
            if (entry.getLongValue() != 0) {
                expected.put(entry.getKey(), entry.getLongValue());
            }
        }
        if (!stored.equals(expected)) {
            return "stored amounts: client " + stored + " but network " + expected;
        }
        var patterns = network.grid().getCraftingService().getCraftables(key -> true);
        return craftable.equals(patterns) ? null : "craftables: client " + craftable + " but network " + patterns;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
