package com.lhy.wcwt.practice;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.plus.PlusPresence;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;

@EventBusSubscriber(modid = WcwtMod.MOD_ID)
public final class WcwtUploadTestServer {
    static final boolean ENABLED = Boolean.getBoolean("wcwt.uploadTest");
    private static WcwtPracticeRoom room;
    private static int lastCount;

    @SubscribeEvent
    public static void prepare(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!PlusPresence.available()) {
            throw new IllegalStateException("Upload test server is missing ExtendedAE Plus");
        }
        room = new WcwtPracticeRoom(player.server.overworld(), new BlockPos(0, 80, 0));
        room.build();
        // Replace the practice provider with an unnamed one to exercise the furnace's translated group name.
        var level = room.level();
        var provider = room.providerPos();
        var block = level.getBlockState(provider);
        level.setBlockAndUpdate(provider, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(provider, block);
        room.provision(player, true);
        room.teleportHere(player);
    }

    @SubscribeEvent
    public static void inspect(ServerTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        if (event.getServer().isDedicatedServer() && Files.exists(Path.of("stop-upload-test"))) {
            event.getServer().halt(false);
        }
        if (room != null && room.provider() != null) {
            int patterns = 0;
            for (var stack : room.provider().getLogic().getPatternInv()) {
                if (PatternDetailsHelper.isEncodedPattern(stack)) {
                    patterns++;
                }
            }
            if (patterns != lastCount) {
                lastCount = patterns;
                WcwtMod.LOGGER.info("WCWT upload test: provider inventory contains {} encoded patterns", patterns);
                if (patterns == 2) {
                    var level = room.level();
                    var second = room.providerPos().east();
                    level.setBlockAndUpdate(second, level.getBlockState(room.providerPos()));
                    var provider = (PatternProviderBlockEntity) level.getBlockEntity(second);
                    provider.setName("熔炉备用");
                    provider.setChanged();
                }
            }
        }
    }
}
