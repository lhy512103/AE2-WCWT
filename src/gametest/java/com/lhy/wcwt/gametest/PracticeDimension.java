package com.lhy.wcwt.gametest;

import com.google.gson.JsonParser;
import com.lhy.wcwt.practice.WcwtPractice;
import com.mojang.serialization.JsonOps;
import net.minecraft.Util;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/** The game test server only has the vanilla dimensions, so the one of the practice room is added by hand. */
final class PracticeDimension {
    private PracticeDimension() {
    }

    static void ensure(MinecraftServer server) {
        if (server.getLevel(WcwtPractice.DIMENSION) != null) {
            return;
        }
        LevelStem stem;
        try (var json = new InputStreamReader(Objects.requireNonNull(WcwtPractice.class.getResourceAsStream(
                "/data/wcwt/dimension/practice.json")), StandardCharsets.UTF_8)) {
            stem = LevelStem.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()),
                    JsonParser.parseReader(json)).getOrThrow();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        LevelStorageSource.LevelStorageAccess storage = ObfuscationReflectionHelper.getPrivateValue(
                MinecraftServer.class, server, "storageSource");
        var worldData = server.getWorldData();
        var level = new ServerLevel(server, Util.backgroundExecutor(), storage,
                new DerivedLevelData(worldData, worldData.overworldData()), WcwtPractice.DIMENSION, stem,
                LoggerChunkProgressListener.create(0), false, 0, List.of(), false, null);
        server.forgeGetWorldMap().put(WcwtPractice.DIMENSION, level);
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
    }
}
