package com.lhy.wcwt.gametest;

import appeng.api.networking.pathing.ChannelMode;
import appeng.core.AEConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Development-only companion mod for the in-game tests and benchmarks. */
@Mod(WcwtGameTestMod.MOD_ID)
public final class WcwtGameTestMod {
    public static final String MOD_ID = "wcwt_gametest";
    public static final String BENCHMARK_ID = "wcwt_benchmark";

    public WcwtGameTestMod(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> {
            // Channel routing is not what these tests are about, and large networks would need controllers.
            try {
                AEConfig.instance().setChannelModel(ChannelMode.INFINITE);
            } catch (NullPointerException ignored) {
                // AE2 sets the value and then saves its client config, which a dedicated server does not have.
            }
        });
    }
}
