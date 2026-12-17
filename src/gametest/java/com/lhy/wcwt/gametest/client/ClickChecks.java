package com.lhy.wcwt.gametest.client;

import appeng.api.config.Settings;
import appeng.api.config.SortOrder;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import com.lhy.wcwt.client.WirelessComprehensiveWorkTerminalScreen;
import com.lhy.wcwt.client.gui.widgets.ExtendedUIButton;
import com.lhy.wcwt.compat.LightningTechOverloadCompat;
import com.lhy.wcwt.compat.WcwtOptionalFeatureGates;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.gametest.TestNetwork;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ManualStonecutterRecipePacket;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.StreamSupport;

/** Clicks around in the open terminal, with and without an item on the cursor, and looks at what that did. */
final class ClickChecks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PAUSE = 10;
    /** The buttons of the extended panels, from top to bottom. */
    private static final int ADVANCED_CODING_BUTTON = 0;
    private static final int TOOLKIT_BUTTON = 1;
    private static final int SPECIAL_PATTERNS_BUTTON = 2;
    private static final boolean HAS_SPECIAL_PATTERNS =
            WcwtOptionalFeatureGates.isResonatingLightningPatternCodingAvailable();
    private static final int DRIVE_BUTTON = HAS_SPECIAL_PATTERNS ? 3 : 2;

    private final Minecraft mc;
    private final TestNetwork network;
    private final List<Runnable> steps = new ArrayList<>();
    private int ticks;

    ClickChecks(Minecraft mc, TestNetwork network) {
        this.mc = mc;
        this.network = network;
        List.of("toolkit", "advanced", "advanced_coding", "resonating_lightning", "drive").forEach(WcwtClientConfig::markGuideTopicSeen);

        // The game ignores the first release after a screen was opened, so this one is for nothing.
        steps.add(() -> press(right() - 20, bottom() - 3));
        steps.add(() -> release(right() - 20, bottom() - 3));
        carry(Items.COBBLESTONE, 5);
        clickButton(TOOLKIT_BUTTON);
        expectCarried("extension button keeps the carried item", 5);
        clickPanel(61, 7, 0);
        expectCarried("background of a panel keeps the carried item", 5);
        clickPanel(121, 3, 0);
        expectCarried("closing a panel keeps the carried item", 5);

        carry(Items.AIR, 0);
        onServer(player -> menu(player).getSlots(SlotSemantics.CRAFTING_GRID).getFirst()
                .set(new ItemStack(Items.OAK_LOG, 16)));
        clickSlot(SlotSemantics.CRAFTING_RESULT);
        expectCarried("a click on the crafting result crafts once", 4);
        clickSlot(SlotSemantics.CRAFTING_RESULT);
        expectCarried("a click with products on the cursor crafts once", 8);

        carry(Items.AIR, 0);
        onServer(player -> {
            menu(player).setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
            menu(player).getSlots(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT).getFirst()
                    .set(new ItemStack(Items.STONE, 16));
        });
        steps.add(() -> {
            var recipe = screen().getMenu().getManualStonecutterRecipes().stream()
                    .filter(candidate -> candidate.value().getResultItem(mc.level.registryAccess()).is(Items.STONE_SLAB))
                    .findFirst().orElseThrow().id();
            PacketDistributor.sendToServer(new ManualStonecutterRecipePacket(recipe));
        });
        clickSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
        expectCarried("a click on the stonecutter result crafts once", 2);
        clickSlot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
        expectCarried("a click with products of the stonecutter on the cursor crafts once", 4);

        carry(Items.AIR, 0);
        var sortOrder = new SortOrder[1];
        steps.add(() -> sortOrder[0] = screen().getSortBy());
        steps.add(() -> clickSortButton(0));
        steps.add(() -> clickSortButton(1));
        steps.add(() -> report("a right click on a setting goes back to the previous value",
                sortOrder[0], screen().getSortBy()));

        checkAdvancedCoding();
        if (HAS_SPECIAL_PATTERNS) {
            checkSpecialPatterns();
        }
        checkDrives();
    }

    private void checkAdvancedCoding() {
        carry(Items.AIR, 0);
        onServer(player -> {
            menu(player).getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL).getFirst().set(ClientBenchmark.filteredCell(30));
            menu(player).getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst()
                    .set(ClientBenchmark.processingPattern());
        });
        clickButton(ADVANCED_CODING_BUTTON);
        steps.add(() -> pressPanel(121, 130, 0));
        steps.add(() -> releasePanel(12, 135, 0));
        expectFilter("the end of a drag of the scrollbar changes no filter", 0, Items.STONE);
        clickPanel(12, 135, 0);
        expectFilter("a click without an item empties a filter", 0, null);
        carry(Items.DIAMOND, 3);
        clickPanel(30, 135, 0);
        expectFilter("a click with an item sets a filter", 1, Items.DIAMOND);
        steps.add(() -> releasePanel(48, 135, 0));
        expectFilter("an item can be dropped on a filter", 2, Items.DIAMOND);
        expectCarried("filters take no items", 3);
        clickPanel(30, 135, 1);
        expectFilter("a right click empties a filter", 1, null);

        carry(Items.AIR, 0);
        clickSlot(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
        expectCarried("the pattern stays in its slot while the panel is open", 0);
        clickPanel(37 + 13 + 5, 27, 0);
        carry(Items.IRON_INGOT, 1);
        clickPanel(59, 94, 0);
        carry(Items.GOLD_INGOT, 1);
        clickPanel(94, 94, 0);
        clickPanel(117, 94, 0);
        onServer(player -> {
            var pattern = PatternDetailsHelper.decodePattern(menu(player)
                    .getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst().getItem(), player.level());
            report("an ingredient is replaced", AEItemKey.of(Items.GOLD_INGOT),
                    pattern.getInputs()[0].getPossibleInputs()[0].what());
        });
        clickPanel(121, 3, 0);
    }

    /** With AE2 Lightning Tech and AE2 Crystal Science. */
    private void checkSpecialPatterns() {
        carry(Items.AIR, 0);
        onServer(player -> menu(player).getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst()
                .set(ClientBenchmark.processingPattern()));
        clickButton(SPECIAL_PATTERNS_BUTTON);
        clickSlot(WcwtSlotSemantics.WCWT_PATTERN_CACHE);
        // The switch of the second ingredient.
        clickPanel(102 + 11, 16 + 22 + 3 + 3 + 6, 0);
        onServer(player -> report("one ingredient of an overload pattern ignores components", Set.of(1),
                LightningTechOverloadCompat.inputIdOnlySlots(menu(player)
                        .getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst().getItem())));
        clickPanel(102 + 11, 16 + 22 + 3 + 3 + 6, 0);
        onServer(player -> report("the ingredient does not ignore components any more", Set.of(),
                LightningTechOverloadCompat.inputIdOnlySlots(menu(player)
                        .getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst().getItem())));

        onServer(player -> menu(player).getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst()
                .set(ClientBenchmark.processingPattern()));
        clickPanel(56 + 8, 105 + 8, 0);
        onServer(player -> {
            report("a converted pattern leaves its slot", false,
                    menu(player).getSlots(WcwtSlotSemantics.WCWT_PATTERN_CACHE).getFirst().hasItem());
            report("a resonating pattern is stored in the panel", 1L, menu(player)
                    .getSlots(WcwtSlotSemantics.WCWT_RESONATING_STORAGE).stream().filter(Slot::hasItem).count());
        });
        clickPanel(121, 3, 0);
    }

    private void checkDrives() {
        carry(Items.AIR, 0);
        onServer(player -> player.getInventory().setItem(9, AEItems.FUZZY_CARD.stack()));
        clickButton(DRIVE_BUTTON);
        // The first cell of the first drive.
        clickPanel(4 + 3 + 8, 16 + 15 + 8, 1);
        clickSlot(SlotSemantics.PLAYER_INVENTORY);
        expectCarried("an upgrade card can be taken while a cell is edited", 1);
        // The first upgrade in the drawer, which is 94 pixels high.
        clickPanel(25 + 8, 186 - 94 + 17 + 8, 0);
        expectCarried("a cell in a drive takes an upgrade card", 0);
        onServer(player -> report("the upgrade card is in the cell", 1L, network.drives().stream()
                .flatMap(drive -> StreamSupport.stream(drive.getInternalInventory().spliterator(), false))
                .filter(cell -> cell.getItem() instanceof ICellWorkbenchItem item
                        && item.getUpgrades(cell).isInstalled(AEItems.FUZZY_CARD)).count()));
    }

    private void clickSortButton(int button) {
        var widget = screen().children().stream().filter(SettingToggleButton.class::isInstance)
                .map(SettingToggleButton.class::cast).filter(candidate -> candidate.getSetting() == Settings.SORT_BY)
                .findFirst().orElseThrow();
        screen().mouseClicked(widget.getX() + 4, widget.getY() + 4, button);
        screen().mouseReleased(widget.getX() + 4, widget.getY() + 4, button);
    }

    private static void report(String check, Object expected, Object actual) {
        if (expected.equals(actual)) {
            LOGGER.info("CLIENTBENCH click check passed: {}", check);
        } else {
            LOGGER.error("CLIENTBENCH click check FAILED: {}: expected {} but got {}", check, expected, actual);
        }
    }

    /** Returns whether there is more to do. Has to be called once per tick. */
    boolean tick() {
        int step = ticks / PAUSE;
        if (ticks++ % PAUSE == 0 && step < steps.size()) {
            steps.get(step).run();
        }
        return step <= steps.size();
    }

    private WirelessComprehensiveWorkTerminalScreen screen() {
        return (WirelessComprehensiveWorkTerminalScreen) mc.screen;
    }

    private int right() {
        return screen().getGuiLeft() + screen().getXSize();
    }

    private int bottom() {
        return screen().getGuiTop() + screen().getYSize();
    }

    private void press(double x, double y) {
        screen().mouseClicked(x, y, 0);
    }

    private void release(double x, double y) {
        screen().mouseReleased(x, y, 0);
    }

    /** Large panels are 134 x 186 and stick out of the lower right corner. */
    private void pressPanel(int x, int y, int button) {
        screen().mouseClicked(right() - 1 + x, bottom() - 187 + y, button);
    }

    private void releasePanel(int x, int y, int button) {
        screen().mouseReleased(right() - 1 + x, bottom() - 187 + y, button);
    }

    private void clickPanel(int x, int y, int button) {
        steps.add(() -> pressPanel(x, y, button));
        steps.add(() -> releasePanel(x, y, button));
    }

    private void clickButton(int index) {
        int[] position = new int[2];
        steps.add(() -> {
            var button = screen().children().stream().filter(ExtendedUIButton.class::isInstance)
                    .map(ExtendedUIButton.class::cast).filter(candidate -> candidate.visible).skip(index).findFirst()
                    .orElseThrow(() -> new IllegalStateException("There is no button " + index));
            position[0] = button.getX() + 8;
            position[1] = button.getY() + 8;
            press(position[0], position[1]);
        });
        steps.add(() -> release(position[0], position[1]));
    }

    private void clickSlot(SlotSemantic semantic) {
        int[] position = new int[2];
        steps.add(() -> {
            var slot = screen().getMenu().getSlots(semantic).getFirst();
            position[0] = screen().getGuiLeft() + slot.x + 8;
            position[1] = screen().getGuiTop() + slot.y + 8;
            press(position[0], position[1]);
        });
        steps.add(() -> release(position[0], position[1]));
    }

    private void onServer(Consumer<ServerPlayer> action) {
        steps.add(() -> mc.getSingleplayerServer().execute(() -> {
            try {
                action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
            } catch (RuntimeException exception) {
                LOGGER.error("CLIENTBENCH click check FAILED", exception);
            }
        }));
    }

    private static WirelessComprehensiveWorkTerminalMenu menu(ServerPlayer player) {
        return (WirelessComprehensiveWorkTerminalMenu) player.containerMenu;
    }

    private void carry(Item item, int count) {
        onServer(player -> {
            menu(player).setCarried(new ItemStack(item, count));
            player.containerMenu.broadcastChanges();
        });
    }

    private void expectCarried(String check, int count) {
        onServer(player -> report(check, count, player.containerMenu.getCarried().getCount()));
    }

    private void expectFilter(String check, int slot, @Nullable Item item) {
        onServer(player -> {
            var cell = menu(player).getSlots(WcwtSlotSemantics.WCWT_STORAGE_CELL).getFirst().getItem();
            var key = AEItems.ITEM_CELL_4K.get().getConfigInventory(cell).getKey(slot);
            report(check, String.valueOf(item == null ? null : AEItemKey.of(item)), String.valueOf(key));
        });
    }
}
