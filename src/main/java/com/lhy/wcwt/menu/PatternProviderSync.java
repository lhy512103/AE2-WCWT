package com.lhy.wcwt.menu;

import com.lhy.wcwt.config.WcwtServerConfig;
import com.lhy.wcwt.network.PatternProviderListPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Keeps the pattern providers that a screen shows up to date. The server only looks for changes while the client keeps
 * asking for them, which it does as long as the list is visible.
 */
final class PatternProviderSync {
    private static final int INTERVAL_TICKS = 20;
    private static final long SUBSCRIPTION_TICKS = 100L;
    private static final long MIN_TICKS_BETWEEN_REQUESTS = 5L;

    private final NetworkPatternProviders providers;
    private final PatternProviderListSync list = new PatternProviderListSync();
    private int cooldown;
    private long subscribedUntil;
    private long lastRequest = Long.MIN_VALUE;
    private boolean changed;
    private @Nullable String changedSearchText;

    /** Client: the providers as the server last described them, whether or not a screen shows them. */
    private List<PatternProviderListPacket.Entry> clientProviders = List.of();
    /** Client: the search text of an update that no screen has shown yet. */
    private @Nullable String unseenSearchText;

    PatternProviderSync(NetworkPatternProviders providers) {
        this.providers = providers;
    }

    void tick(ServerPlayer player) {
        if (changed) {
            changed = false;
            sendChanges(player, changedSearchText);
        }
        if (!isSubscribed(player)) {
            cooldown = 0;
        } else if (cooldown > 0) {
            cooldown--;
        } else {
            send(player, "", false);
        }
    }

    void subscribe(ServerPlayer player) {
        subscribedUntil = Math.max(subscribedUntil, player.serverLevel().getGameTime() + SUBSCRIPTION_TICKS);
    }

    private boolean isSubscribed(ServerPlayer player) {
        return WcwtServerConfig.patternProviderActiveRefresh()
                && player.serverLevel().getGameTime() <= subscribedUntil;
    }

    void request(ServerPlayer player, boolean subscribe, @Nullable String searchText, boolean onlyWhenChanged) {
        long gameTime = player.serverLevel().getGameTime();
        if (subscribe) {
            subscribe(player);
        }
        // The regular sync already checks for changes while the subscription is active.
        if (onlyWhenChanged && isSubscribed(player)
                || lastRequest != Long.MIN_VALUE && gameTime - lastRequest < MIN_TICKS_BETWEEN_REQUESTS) {
            return;
        }
        lastRequest = gameTime;
        if (onlyWhenChanged) {
            send(player, searchText, false);
        } else {
            sendAll(player, searchText);
        }
    }

    /** Sends the whole list together with the answer to a search text. */
    void sendAll(ServerPlayer player, @Nullable String searchText) {
        list.reset();
        sendChanges(player, searchText);
    }

    /** Sends what changed, and the search text even if nothing did. */
    void sendChanges(ServerPlayer player, @Nullable String searchText) {
        send(player, searchText, true);
    }

    /** Sends the changes with the next tick, so that several actions need only one update. */
    void markChanged(@Nullable String searchText) {
        changed = true;
        changedSearchText = searchText;
    }

    private void send(ServerPlayer player, @Nullable String searchText, boolean always) {
        cooldown = INTERVAL_TICKS;
        var changes = list.update(providers);
        if (changes == null) {
            if (!always) {
                return;
            }
            changes = PatternProviderListPacket.unchanged();
        }
        PacketDistributor.sendToPlayer(player, changes.withSearchText(searchText == null ? "" : searchText.trim()));
    }

    void receive(PatternProviderListPacket packet) {
        clientProviders = packet.applyTo(clientProviders);
        unseenSearchText = packet.resolvedSearchText();
    }

    List<PatternProviderListPacket.Entry> clientProviders() {
        return clientProviders;
    }

    /** Returns the search text of the last update once, then null until the next one. */
    @Nullable
    String takeUpdate() {
        var searchText = unseenSearchText;
        unseenSearchText = null;
        return searchText;
    }
}
