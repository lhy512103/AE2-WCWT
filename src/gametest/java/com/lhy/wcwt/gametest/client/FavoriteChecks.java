package com.lhy.wcwt.gametest.client;

import appeng.api.stacks.AEItemKey;
import com.lhy.wcwt.client.WcwtFavorites;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.world.item.Items;

import java.util.List;

/** Favorites of mods that are missing in one world must still be there in the next one. */
final class FavoriteChecks {
    private FavoriteChecks() {
    }

    static void run() {
        var saved = WcwtClientConfig.favoritedKeys();
        try {
            WcwtClientConfig.setFavoritedKeys(List.of("not readable here"));
            WcwtFavorites.unload();
            var key = AEItemKey.of(Items.STONE);
            check(WcwtFavorites.toggle(key) && WcwtFavorites.isFavorited(key), "adding a favorite");
            WcwtFavorites.unload();
            check(WcwtFavorites.isFavorited(key), "reading a favorite");
            check(!WcwtFavorites.toggle(key) && WcwtFavorites.isEmpty(), "removing a favorite");
            check(WcwtClientConfig.favoritedKeys().equals(List.of("not readable here")), "keeping unknown favorites");
            LogUtils.getLogger().info("CLIENTBENCH favorites are kept");
        } finally {
            WcwtClientConfig.setFavoritedKeys(saved);
            WcwtFavorites.unload();
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            LogUtils.getLogger().error("CLIENTBENCH FAILED: {}", what);
        }
    }
}
