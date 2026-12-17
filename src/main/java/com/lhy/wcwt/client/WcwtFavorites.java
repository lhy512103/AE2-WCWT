package com.lhy.wcwt.client;

import appeng.api.stacks.AEKey;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.config.WcwtClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * WCWT 客户端收藏项管理。
 * 仅影响当前客户端的排序与角标显示，不与服务端同步。
 */
public final class WcwtFavorites {
    /** The favorites of this world and how each one is written in the config, in the order they were added. */
    private static final Map<AEKey, String> FAVORITES = new LinkedHashMap<>();
    /** Entries this world cannot read, for example of a mod that is not installed here. They are kept as they are. */
    private static final List<String> UNREADABLE = new ArrayList<>();
    private static boolean loaded;

    private WcwtFavorites() {
    }

    public static void ensureLoaded() {
        var level = Minecraft.getInstance().level;
        if (loaded || level == null) {
            return;
        }
        loaded = true;
        for (String serialized : WcwtClientConfig.favoritedKeys()) {
            AEKey key = deserializeKey(serialized, level.registryAccess());
            if (key == null) {
                UNREADABLE.add(serialized);
            } else {
                FAVORITES.putIfAbsent(key, serialized);
            }
        }
    }

    /** Keys may refer to the registries of the world they were read in, so each world reads them again. */
    public static void unload() {
        loaded = false;
        FAVORITES.clear();
        UNREADABLE.clear();
    }

    public static boolean isEnabled() {
        return WcwtClientConfig.favoritedItemsFirst();
    }

    public static void setEnabled(boolean enabled) {
        WcwtClientConfig.setFavoritedItemsFirst(enabled);
    }

    public static boolean isFavorited(@Nullable AEKey key) {
        ensureLoaded();
        return key != null && FAVORITES.containsKey(key);
    }

    public static boolean isEmpty() {
        ensureLoaded();
        return FAVORITES.isEmpty();
    }

    public static boolean toggle(@Nullable AEKey key) {
        ensureLoaded();
        var level = Minecraft.getInstance().level;
        if (key == null || level == null) {
            return false;
        }
        boolean added = FAVORITES.remove(key) == null;
        if (added) {
            String serialized = serializeKey(key, level.registryAccess());
            if (serialized == null) {
                return false;
            }
            FAVORITES.put(key, serialized);
        }
        var entries = new ArrayList<>(FAVORITES.values());
        entries.addAll(UNREADABLE);
        WcwtClientConfig.setFavoritedKeys(entries);
        return added;
    }

    public static Collection<AEKey> getFavoritedKeys() {
        ensureLoaded();
        return new ArrayList<>(FAVORITES.keySet());
    }

    @Nullable
    private static String serializeKey(AEKey key, HolderLookup.Provider registries) {
        try {
            var output = new ByteArrayOutputStream();
            NbtIo.writeCompressed(key.toTagGeneric(registries), output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException | RuntimeException e) {
            WcwtMod.LOGGER.warn("Cannot save the favorite {}", key, e);
            return null;
        }
    }

    @Nullable
    private static AEKey deserializeKey(String serialized, HolderLookup.Provider registries) {
        try {
            var input = new ByteArrayInputStream(Base64.getDecoder().decode(serialized));
            return AEKey.fromTagGeneric(registries, NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap()));
        } catch (IOException | RuntimeException e) {
            WcwtMod.LOGGER.warn("Cannot read a favorite of the WCWT terminal", e);
            return null;
        }
    }
}
