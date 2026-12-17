package com.lhy.wcwt.gametest.client;

import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.config.ViewItems;
import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import appeng.menu.me.common.GridInventoryEntry;
import com.lhy.wcwt.gametest.TestNetwork;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Feeds storage updates to an open terminal, checks the displayed list and measures how long they take. */
final class RepoUpdates {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int UPDATES = 60;
    private static final int CHANGES = 20;

    private RepoUpdates() {
    }

    static void run(String scene, MEStorageScreen<?> screen) {
        Repo repo = ObfuscationReflectionHelper.getPrivateValue(MEStorageScreen.class, screen, "repo");
        List<GridInventoryEntry> view = ObfuscationReflectionHelper.getPrivateValue(Repo.class, repo, "view");
        var config = screen.getMenu().getConfigManager();
        var oldOrder = config.getSetting(Settings.SORT_BY);
        var oldDirection = config.getSetting(Settings.SORT_DIRECTION);
        var oldMode = config.getSetting(Settings.VIEW_MODE);
        var random = new Random(1);
        long serial = 1_000_000;
        for (var order : SortOrder.values()) {
            for (var mode : ViewItems.values()) {
                config.putSetting(Settings.SORT_BY, order);
                config.putSetting(Settings.SORT_DIRECTION, random.nextBoolean() ? SortDir.ASCENDING : SortDir.DESCENDING);
                config.putSetting(Settings.VIEW_MODE, mode);
                for (boolean newItems : new boolean[]{false, true}) {
                    repo.updateView();
                    long time = 0;
                    long rebuildTime = 0;
                    for (int update = 0; update < UPDATES; update++) {
                        var known = new ArrayList<>(repo.getAllEntries());
                        var changes = new ArrayList<GridInventoryEntry>();
                        for (int i = 0; i < CHANGES; i++) {
                            var entry = known.remove(random.nextInt(known.size()));
                            boolean vanish = newItems && i % 5 == 0;
                            long amount = vanish ? 0 : newItems ? random.nextInt(1000)
                                    : entry.getStoredAmount() == 0 ? 0 : 1 + random.nextInt(1000);
                            changes.add(new GridInventoryEntry(entry.getSerial(), null, amount, 0,
                                    vanish ? i % 2 == 0 : entry.isCraftable()));
                        }
                        if (newItems) {
                            for (int i = 0; i < 4; i++) {
                                serial++;
                                changes.add(new GridInventoryEntry(serial,
                                        (AEItemKey) TestNetwork.distinctItem((int) serial), random.nextInt(50), 0,
                                        random.nextBoolean()));
                            }
                        }
                        long start = System.nanoTime();
                        repo.handleUpdate(false, changes);
                        long updated = System.nanoTime();
                        var shown = new ArrayList<>(view);
                        long rebuild = System.nanoTime();
                        repo.updateView();
                        rebuildTime += System.nanoTime() - rebuild;
                        time += updated - start;
                        if (!shown.equals(view)) {
                            int at = 0;
                            while (at < Math.min(shown.size(), view.size()) && shown.get(at).equals(view.get(at))) {
                                at++;
                            }
                            throw new IllegalStateException("The list of " + scene + " differs from a rebuilt one in "
                                    + order + "/" + mode + " at " + at + " of " + shown.size() + "/" + view.size());
                        }
                    }
                    LOGGER.info(String.format(Locale.ROOT,
                            "CLIENTBENCH update %-22s %-6s %-9s newItems=%-5s update=%7.1fus rebuild=%7.1fus entries=%d",
                            scene, order, mode, newItems, time / 1000.0 / UPDATES, rebuildTime / 1000.0 / UPDATES,
                            view.size()));
                }
            }
        }
        config.putSetting(Settings.SORT_BY, oldOrder);
        config.putSetting(Settings.SORT_DIRECTION, oldDirection);
        config.putSetting(Settings.VIEW_MODE, oldMode);
        repo.updateView();
    }
}
