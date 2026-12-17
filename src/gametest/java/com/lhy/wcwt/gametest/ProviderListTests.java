package com.lhy.wcwt.gametest;

import appeng.api.stacks.AEItemKey;
import com.lhy.wcwt.network.PatternProviderListPacket;
import com.lhy.wcwt.network.PatternProviderSlotSyncPacket;
import com.lhy.wcwt.util.PatternProviderIds;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProviderListTests {
    /** Longer than the interval in which the list is refreshed. */
    private static final int SETTLE_TICKS = 25;

    /** The providers as the client knows them after the packets it received. */
    private static final class ListMirror {
        private final TestPlayer player;
        private List<PatternProviderListPacket.Entry> entries = List.of();
        private int packets;
        private int sentEntries;
        private String searchText = "";

        private ListMirror(TestPlayer player) {
            this.player = player;
        }

        private void receive() {
            packets = 0;
            sentEntries = 0;
            for (var packet : TestPlayer.payloads(player.drain(), PatternProviderListPacket.class)) {
                var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.get().registryAccess(),
                        ConnectionType.NEOFORGE);
                try {
                    PatternProviderListPacket.STREAM_CODEC.encode(buf, packet);
                    var received = PatternProviderListPacket.STREAM_CODEC.decode(buf);
                    packets++;
                    sentEntries += received.entries().size();
                    entries = received.applyTo(entries);
                    searchText = received.resolvedSearchText();
                } finally {
                    buf.release();
                }
            }
        }

        private String differenceToNetwork() {
            var providers = player.menu().getPatternProviders();
            if (!entries.stream().map(PatternProviderListPacket.Entry::providerId).toList()
                    .equals(providers.stream().map(PatternProviderIds::idOf).toList())) {
                return entries.size() + " providers in another order instead of " + providers.size();
            }
            for (int i = 0; i < entries.size(); i++) {
                var entry = entries.get(i);
                var provider = providers.get(i);
                if (!entry.group().equals(provider.getTerminalGroup())) {
                    return entry.group() + " instead of " + provider.getTerminalGroup();
                }
                var inventory = provider.getTerminalPatternInventory();
                for (int slot = 0; slot < inventory.size(); slot++) {
                    if (!ItemStack.matches(entry.slots().getOrDefault(slot, ItemStack.EMPTY),
                            inventory.getStackInSlot(slot))) {
                        return "another pattern in slot " + slot + " of " + entry.group();
                    }
                }
            }
            return null;
        }
    }

    private static void assertInSync(GameTestHelper helper, ListMirror mirror) {
        var difference = mirror.differenceToNetwork();
        helper.assertTrue(difference == null, "The provider list is wrong: " + difference);
    }

    @GameTest(template = "room", timeoutTicks = 400)
    public static void onlyChangedProvidersAreSent(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 8);
        var keys = network.fillWithDistinctItems(63);
        network.fillPatterns(keys);
        var state = new Object() {
            TestPlayer player;
            ListMirror mirror;
        };
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    state.player = TestPlayer.join(helper);
                    state.player.giveTerminal(0, network.accessPoint());
                    state.player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
                    var menu = state.player.openTerminal(0);
                    state.mirror = new ListMirror(state.player);
                    menu.requestPatternProviderList(state.player.get(), true, " iron ", false);
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.entries.size() == 8, "Not all providers were sent");
                    helper.assertTrue(state.mirror.searchText.equals("iron"), "The search text was not answered");
                    assertInSync(helper, state.mirror);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.packets == 0, "Sent the list again without a change");
                    state.player.menu().requestPatternProviderSyncSubscription();
                    var patterns = network.providers().get(2).getLogic().getPatternInv();
                    patterns.setItemDirect(0, patterns.getStackInSlot(1).copy());
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.sentEntries == 1,
                            "One provider changed but " + state.mirror.sentEntries + " were sent");
                    assertInSync(helper, state.mirror);
                    state.player.menu().requestPatternProviderSyncSubscription();
                    // Moves to the front of the list.
                    network.providers().get(5).setName("A first provider");
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.sentEntries == 1,
                            "One provider was renamed but " + state.mirror.sentEntries + " were sent");
                    assertInSync(helper, state.mirror);
                    state.player.menu().requestPatternProviderSyncSubscription();
                    var provider = network.providers().get(3);
                    provider.getLevel().destroyBlock(provider.getBlockPos(), false);
                })
                .thenIdle(SETTLE_TICKS)
                .thenExecute(() -> {
                    state.mirror.receive();
                    helper.assertTrue(state.mirror.entries.size() == 7, "The removed provider is still listed");
                    assertInSync(helper, state.mirror);
                    state.player.close();
                })
                .thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 200)
    public static void providerSlotsFollowTheirProvider(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 2);
        network.fillPatterns(List.of(AEItemKey.of(Items.STONE), AEItemKey.of(Items.DIRT), AEItemKey.of(Items.SAND)));
        var state = new Object() {
            TestPlayer player;
            Slot slot;
        };
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    state.player = TestPlayer.join(helper);
                    state.player.giveTerminal(0, network.accessPoint());
                    state.player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
                    var menu = state.player.openTerminal(0);
                    var provider = network.providers().getFirst();
                    menu.setPatternProviderSlotSync(List.of(new PatternProviderSlotSyncPacket.Mapping(0,
                            PatternProviderIds.idOf(provider), 4)));
                    state.slot = menu.slots.stream().filter(slot -> ItemStack.matches(slot.getItem(),
                                    provider.getLogic().getPatternInv().getStackInSlot(4)) && !slot.getItem().isEmpty())
                            .findFirst().orElseThrow();
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    var patterns = network.providers().getFirst().getLogic().getPatternInv();
                    patterns.setItemDirect(4, ItemStack.EMPTY);
                    helper.assertTrue(state.slot.getItem().isEmpty(), "The slot shows a pattern that is gone");
                    var pattern = patterns.getStackInSlot(5).copy();
                    helper.assertTrue(state.slot.mayPlace(pattern), "The slot refuses a pattern");
                    state.slot.set(pattern);
                    helper.assertTrue(ItemStack.matches(patterns.getStackInSlot(4), pattern),
                            "The pattern did not reach the provider");
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    var provider = network.providers().getFirst();
                    provider.getLevel().destroyBlock(provider.getBlockPos(), false);
                    helper.assertTrue(state.slot.getItem().isEmpty(), "The slot shows a pattern of a broken provider");
                    helper.assertFalse(state.slot.mayPickup(state.player.get()), "Can take from a broken provider");
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(state.slot.getItem().isEmpty() && !state.slot.mayPickup(state.player.get()),
                            "The slot still reaches the broken provider");
                    state.player.close();
                })
                .thenSucceed();
    }
}
