package com.lhy.wcwt.gametest;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import appeng.crafting.pattern.AECraftingPattern;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.crafting.pattern.AESmithingTablePattern;
import appeng.crafting.pattern.AEStonecuttingPattern;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.locator.MenuLocators;
import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.api.IExtendedUIHost.ExtendedUIType;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.init.ModItems;
import com.lhy.wcwt.menu.WcwtSlotSemantics;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.menu.ManualWorkspaceMode;
import com.lhy.wcwt.pattern.PatternMultiplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.BiConsumer;

/** What players do in the terminal, checked by where the items end up. */
@GameTestHolder(WcwtGameTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerminalActionTests {
    private record Session(GameTestHelper helper, TestNetwork network, TestPlayer player,
                           WirelessComprehensiveWorkTerminalMenu menu) {
        Slot slot(SlotSemantic semantic, int index) {
            return menu.getSlots(semantic).get(index);
        }

        void act(InventoryAction action, SlotSemantic semantic) {
            menu.doAction(player.get(), action, slot(semantic, 0).index, 0);
        }

        long stored(Item item) {
            return network.stored(AEItemKey.of(item));
        }

        int carriedByPlayer(Item item) {
            return player.get().getInventory().countItem(item);
        }

        void assertCount(String what, long actual, long expected) {
            helper.assertTrue(actual == expected, what + ": " + actual + " instead of " + expected);
        }

        void assertStack(String what, ItemStack actual, Item item, int count) {
            helper.assertTrue(actual.is(item) && actual.getCount() == count,
                    what + ": " + actual + " instead of " + count + " " + item);
        }
    }

    /** Opens a linked terminal next to a small network and runs the actions in one tick. */
    private static void withTerminal(GameTestHelper helper, BiConsumer<TestNetwork, TestPlayer> setup,
                                     java.util.function.Consumer<Session> actions) {
        var network = TestNetwork.build(helper, 1, 1);
        network.addCell(0);
        var player = TestPlayer.join(helper);
        player.giveTerminal(0, network.accessPoint());
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> setup.accept(network, player))
                .thenIdle(2)
                .thenExecute(() -> player.openTerminal(0))
                .thenIdle(2)
                .thenExecute(() -> {
                    try {
                        actions.accept(new Session(helper, network, player, player.menu()));
                    } finally {
                        player.close();
                    }
                })
                .thenSucceed();
    }

    private static void put(Session session, SlotSemantic semantic, int index, Item item, int count) {
        session.slot(semantic, index).set(new ItemStack(item, count));
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void smallRecipesReturnEveryContainer(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> { }, session -> {
            session.menu().setManualCraftingItemSubstitution(true);
            for (int index : new int[]{0, 1, 3, 4}) {
                put(session, SlotSemantics.CRAFTING_GRID, index, Items.HONEY_BOTTLE, 1);
            }
            session.act(InventoryAction.CRAFT_ITEM, SlotSemantics.CRAFTING_RESULT);
            session.assertStack("Crafted", session.menu().getCarried(), Items.HONEY_BLOCK, 1);
            for (int index : new int[]{0, 1, 3, 4}) {
                session.assertStack("Container in slot " + index,
                        session.slot(SlotSemantics.CRAFTING_GRID, index).getItem(), Items.GLASS_BOTTLE, 1);
            }
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void craftingRestocksFromTheNetwork(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            network.insert(AEItemKey.of(Items.OAK_PLANKS), 100);
        }, session -> {
            session.menu().setManualCraftingItemSubstitution(true);
            for (int index = 0; index < 4; index++) {
                put(session, SlotSemantics.CRAFTING_GRID, index < 2 ? index : index + 1, Items.OAK_PLANKS, 1);
            }
            session.act(InventoryAction.CRAFT_SHIFT, SlotSemantics.CRAFTING_RESULT);
            session.assertCount("Crafting tables", session.carriedByPlayer(Items.CRAFTING_TABLE), 26);
            session.assertCount("Planks left", session.stored(Items.OAK_PLANKS), 0);
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void stonecutterUsesTheNetwork(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            network.insert(AEItemKey.of(Items.STONE), 100);
        }, session -> {
            var menu = session.menu();
            menu.setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, 0, Items.STONE, 1);
            var recipe = menu.getManualStonecutterRecipes().stream()
                    .filter(holder -> holder.value().getResultItem(helper.getLevel().registryAccess())
                            .is(Items.STONE_SLAB)).findFirst().orElseThrow();
            menu.setManualStonecutterRecipeId(recipe.id());
            session.act(InventoryAction.CRAFT_SHIFT, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
            session.assertCount("Slabs", session.carriedByPlayer(Items.STONE_SLAB), 64);
            session.assertCount("Stone left", session.stored(Items.STONE)
                    + session.slot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, 0).getItem().getCount(), 101 - 32);

            session.act(InventoryAction.CRAFT_ITEM, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
            session.assertStack("Single craft", menu.getCarried(), Items.STONE_SLAB, 2);
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void smithingAndAnvilConsumeTheirInputs(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> player.get().giveExperienceLevels(30), session -> {
            var menu = session.menu();
            menu.setManualWorkspaceMode(ManualWorkspaceMode.SMITHING);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_TEMPLATE, 0, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE, 0, Items.DIAMOND_PICKAXE, 1);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_ADDITION, 0, Items.NETHERITE_INGOT, 1);
            session.act(InventoryAction.CRAFT_SHIFT, WcwtSlotSemantics.WCWT_MANUAL_SMITHING_RESULT);
            session.assertCount("Upgraded pickaxes", session.carriedByPlayer(Items.NETHERITE_PICKAXE), 1);
            helper.assertTrue(session.slot(WcwtSlotSemantics.WCWT_MANUAL_SMITHING_BASE, 0).getItem().isEmpty(),
                    "The smithing input was not used up");

            menu.setManualWorkspaceMode(ManualWorkspaceMode.ANVIL);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, 0, Items.DIAMOND_SWORD, 1);
            menu.setManualAnvilName("Test");
            session.act(InventoryAction.CRAFT_ITEM, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT);
            helper.assertTrue(menu.getCarried().getHoverName().getString().equals("Test"),
                    "The sword was not renamed: " + menu.getCarried());
            session.assertCount("Levels left", session.player().get().experienceLevel, 29);
            helper.assertTrue(session.slot(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, 0).getItem().isEmpty(),
                    "The anvil input was not used up");
        });
    }

    private static void selectSlab(Session session) {
        var menu = session.menu();
        menu.setManualStonecutterRecipeId(menu.getManualStonecutterRecipes().stream()
                .filter(holder -> holder.value().getResultItem(session.helper().getLevel().registryAccess())
                        .is(Items.STONE_SLAB)).findFirst().orElseThrow().id());
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void stonecutterStopsWhenTheInventoryIsFull(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            network.insert(AEItemKey.of(Items.STONE), 5000);
        }, session -> {
            var menu = session.menu();
            menu.setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, 0, Items.STONE, 10);
            selectSlab(session);

            session.act(InventoryAction.CRAFT_STACK, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
            session.assertStack("A stack in the hand", menu.getCarried(), Items.STONE_SLAB, 64);
            menu.quickMoveStack(session.player().get(),
                    session.slot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT, 0).index);
            session.assertCount("Slabs after shift-clicking", session.carriedByPlayer(Items.STONE_SLAB), 64);

            var inventory = session.player().get().getInventory();
            int free = (int) inventory.items.stream().filter(ItemStack::isEmpty).count();
            session.act(InventoryAction.CRAFT_ALL, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
            int slabs = 64 * (free + 1);
            session.assertCount("Slabs in a full inventory", session.carriedByPlayer(Items.STONE_SLAB), slabs);
            session.assertCount("Stone left", session.stored(Items.STONE)
                    + session.slot(WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, 0).getItem().getCount(),
                    5010 - (slabs + 64) / 2);

            session.act(InventoryAction.CRAFT_ALL, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_RESULT);
            session.assertCount("Slabs after another try", session.carriedByPlayer(Items.STONE_SLAB), slabs);
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void substitutionTakesOtherItemsOfTheRecipe(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            network.insert(AEItemKey.of(Items.OAK_PLANKS), 2);
            network.insert(AEItemKey.of(Items.BIRCH_PLANKS), 6);
            network.insert(AEItemKey.of(Items.COBBLESTONE), 100);
        }, session -> {
            session.menu().setManualCraftingItemSubstitution(true);
            for (int index = 0; index < 4; index++) {
                put(session, SlotSemantics.CRAFTING_GRID, index < 2 ? index : index + 1, Items.OAK_PLANKS, 1);
            }
            session.act(InventoryAction.CRAFT_STACK, SlotSemantics.CRAFTING_RESULT);
            session.assertStack("Crafting tables", session.menu().getCarried(), Items.CRAFTING_TABLE, 3);
            session.assertCount("Oak planks left", session.stored(Items.OAK_PLANKS), 0);
            session.assertCount("Birch planks left", session.stored(Items.BIRCH_PLANKS), 0);
            session.assertCount("Cobblestone left", session.stored(Items.COBBLESTONE), 100);
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void onlyTheOpenWorkstationCrafts(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> player.get().giveExperienceLevels(30), session -> {
            var menu = session.menu();
            menu.setManualWorkspaceMode(ManualWorkspaceMode.ANVIL);
            put(session, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, 0, Items.DIAMOND_SWORD, 1);
            menu.setManualAnvilName("Test");
            menu.setManualWorkspaceMode(ManualWorkspaceMode.STONECUTTER);
            session.act(InventoryAction.CRAFT_ITEM, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT);
            helper.assertTrue(menu.getCarried().isEmpty(), "A hidden anvil renamed something");

            put(session, WcwtSlotSemantics.WCWT_MANUAL_STONECUTTER_INPUT, 0, Items.STONE, 10);
            menu.moveManualWorkspaceToNetwork(ManualWorkspaceMode.STONECUTTER);
            session.assertCount("Stored stone", session.stored(Items.STONE), 10);

            menu.setManualWorkspaceMode(ManualWorkspaceMode.ANVIL);
            session.act(InventoryAction.CRAFT_SHIFT, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_RESULT);
            session.assertCount("Renamed swords", session.carriedByPlayer(Items.DIAMOND_SWORD), 1);

            put(session, WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, 0, Items.DIAMOND_AXE, 1);
            menu.clearToPlayerInventory();
            session.assertCount("Axes taken back", session.carriedByPlayer(Items.DIAMOND_AXE), 1);
            helper.assertTrue(session.slot(WcwtSlotSemantics.WCWT_MANUAL_ANVIL_LEFT, 0).getItem().isEmpty(),
                    "The anvil was not cleared");
        });
    }

    private static void setInputs(Session session, Object... itemsAndCounts) {
        var inputs = session.menu().getMenuHost().getLogic().getEncodedInputInv();
        inputs.clear();
        for (int i = 0; i < itemsAndCounts.length; i += 2) {
            if (itemsAndCounts[i] != null) {
                inputs.setStack(i / 2, new GenericStack(AEItemKey.of((Item) itemsAndCounts[i]),
                        ((Number) itemsAndCounts[i + 1]).longValue()));
            }
        }
    }

    /** The pattern ends up in the first free cache slot and takes one blank pattern. */
    private static <T> T encode(Session session, EncodingMode mode, Class<T> type) {
        var menu = session.menu();
        long blanks = blankPatterns(session);
        menu.setPatternEncodingMode(mode);
        menu.encodePattern(mode);
        session.assertCount("Blank patterns after encoding " + mode, blankPatterns(session), blanks - 1);
        var cache = menu.getMenuHost().getPatternCacheInventory();
        for (int slot = 0; slot < cache.size(); slot++) {
            var stack = cache.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                cache.setItemDirect(slot, ItemStack.EMPTY);
                var details = PatternDetailsHelper.decodePattern(stack, session.player().get().level());
                session.helper().assertTrue(type.isInstance(details), mode + " encoded as " + details);
                return type.cast(details);
            }
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("No pattern for " + mode);
    }

    private static long blankPatterns(Session session) {
        var key = AEItemKey.of(AEItems.BLANK_PATTERN.asItem());
        return session.network().stored(key) + session.slot(SlotSemantics.BLANK_PATTERN, 0).getItem().getCount();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void allPatternTypesAreEncoded(GameTestHelper helper) {
        withTerminal(helper, (network, player) ->
                network.insert(AEItemKey.of(AEItems.BLANK_PATTERN.asItem()), 100), session -> {
            var logic = session.menu().getMenuHost().getLogic();
            session.menu().setTerminalCollapsed(false);
            setInputs(session, Items.OAK_PLANKS, 1, Items.OAK_PLANKS, 1, null, 0, Items.OAK_PLANKS, 1,
                    Items.OAK_PLANKS, 1);
            var crafting = encode(session, EncodingMode.CRAFTING, AECraftingPattern.class);
            helper.assertTrue(crafting.getPrimaryOutput().what().equals(AEItemKey.of(Items.CRAFTING_TABLE)),
                    "Crafting output " + crafting.getPrimaryOutput());

            setInputs(session, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, Items.DIAMOND_PICKAXE, 1,
                    Items.NETHERITE_INGOT, 1);
            var smithing = encode(session, EncodingMode.SMITHING_TABLE, AESmithingTablePattern.class);
            helper.assertTrue(smithing.getPrimaryOutput().what().equals(AEItemKey.of(Items.NETHERITE_PICKAXE)),
                    "Smithing output " + smithing.getPrimaryOutput());

            setInputs(session, Items.STONE, 1);
            session.menu().setPatternEncodingMode(EncodingMode.STONECUTTING);
            session.menu().setStonecuttingRecipeId(session.menu().getStonecuttingRecipes().stream()
                    .filter(holder -> holder.value().getResultItem(helper.getLevel().registryAccess())
                            .is(Items.STONE_SLAB)).findFirst().orElseThrow().id());
            var stonecutting = encode(session, EncodingMode.STONECUTTING, AEStonecuttingPattern.class);
            helper.assertTrue(stonecutting.getPrimaryOutput().what().equals(AEItemKey.of(Items.STONE_SLAB)),
                    "Stonecutting output " + stonecutting.getPrimaryOutput());

            setInputs(session, Items.IRON_ORE, 3, null, 0, Items.COAL, 2);
            logic.getEncodedOutputInv().setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 3));
            var processing = encode(session, EncodingMode.PROCESSING, AEProcessingPattern.class);
            session.assertCount("Processing inputs", processing.getInputs().length, 2);

            session.menu().setTerminalCollapsed(true);
            session.menu().encodePattern(EncodingMode.PROCESSING);
            helper.assertTrue(PatternDetailsHelper.isEncodedPattern(session.menu().getEncodedPatternSlot().getItem()),
                    "The collapsed terminal did not keep the pattern in the edit slot");
            helper.assertTrue(processing.getPrimaryOutput().equals(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 3)),
                    "Processing output " + processing.getPrimaryOutput());
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void encodingNeedsABlankPattern(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> { }, session -> {
            setInputs(session, Items.IRON_ORE, 1);
            session.menu().getMenuHost().getLogic().getEncodedOutputInv()
                    .setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1));
            session.menu().setPatternEncodingMode(EncodingMode.PROCESSING);
            session.menu().encodePattern(EncodingMode.PROCESSING);
            helper.assertTrue(session.menu().getMenuHost().getPatternCacheInventory().isEmpty()
                    && session.menu().getEncodedPatternSlot().getItem().isEmpty(), "Encoded without a blank pattern");
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void quickMoveStoresAndEquips(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            player.get().getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
            player.get().getInventory().setItem(10, new ItemStack(Items.IRON_HELMET));
        }, session -> {
            var menu = session.menu();
            var player = session.player().get();
            menu.quickMoveStack(player, playerSlot(session, 9).index);
            session.assertCount("Stored cobblestone", session.stored(Items.COBBLESTONE), 64);
            session.assertCount("Cobblestone kept", session.carriedByPlayer(Items.COBBLESTONE), 0);
            menu.quickMoveStack(player, playerSlot(session, 10).index);
            long helmets = session.stored(Items.IRON_HELMET) + session.carriedByPlayer(Items.IRON_HELMET);
            session.assertCount("Helmets", helmets, 1);
        });
    }

    private static Slot playerSlot(Session session, int inventoryIndex) {
        return session.menu().slots.stream().filter(slot -> slot.container == session.player().get().getInventory()
                && slot.getContainerSlot() == inventoryIndex).findFirst().orElseThrow();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void panelsNeedTheirCard(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> TestPlayer.install(player.get().getInventory().getItem(0),
                new ItemStack(ModItems.TOOLKIT_CARD.get())), session -> {
            var host = session.menu().getMenuHost();
            for (var type : ExtendedUIType.values()) {
                host.setCurrentExtendedUI(type);
                var expected = type == ExtendedUIType.TOOLKIT ? type : ExtendedUIType.NONE;
                helper.assertTrue(host.getCurrentExtendedUI() == expected,
                        "Asked for panel " + type + " and got " + host.getCurrentExtendedUI());
            }
        });
    }

    /** A change must replace what is stored on the terminal, or copies of it change too and the client is not told. */
    @GameTest(template = "room", timeoutTicks = 100)
    public static void copiesOfATerminalAreIndependent(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> { }, session -> {
            var registries = session.player().get().registryAccess();
            var host = session.menu().getMenuHost();
            session.menu().transferJeiRecipe(java.util.List.of(new GenericStack(AEItemKey.of(Items.IRON_ORE), 3)),
                    java.util.List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 3)), false,
                    EncodingMode.PROCESSING);
            host.getPickupFilter().items().setStack(0, new GenericStack(AEItemKey.of(Items.DIRT), 1));
            var copy = host.getItemStack().copy();
            var before = copy.save(registries);
            setInputs(session, Items.GOLD_ORE, 5);
            host.getPickupFilter().items().setStack(0, new GenericStack(AEItemKey.of(Items.SAND), 1));
            helper.assertTrue(before.equals(copy.save(registries)), "Editing the terminal changed a copy of it");
            helper.assertFalse(ItemStack.matches(copy, host.getItemStack()), "The change of the terminal is invisible");
        });
    }

    /** Encoded patterns stack, so an edit of a stack must not turn it into a single pattern. */
    @GameTest(template = "room", timeoutTicks = 100)
    public static void editingAStackOfPatternsKeepsAllOfThem(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> { }, session -> {
            var menu = session.menu();
            for (boolean collapsed : new boolean[]{true, false}) {
                menu.setTerminalCollapsed(collapsed);
                var slot = session.slot(collapsed ? SlotSemantics.ENCODED_PATTERN
                        : WcwtSlotSemantics.WCWT_PATTERN_CACHE, 0);
                var pattern = PatternDetailsHelper.encodeProcessingPattern(
                        java.util.Arrays.asList(new GenericStack(AEItemKey.of(Items.IRON_ORE), 2), null,
                                new GenericStack(AEItemKey.of(Items.COAL), 4)),
                        java.util.List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 2),
                                new GenericStack(AEItemKey.of(Items.IRON_NUGGET), 6)));
                slot.set(pattern.copyWithCount(3));
                menu.applyPatternMultiplier(PatternMultiplier.TIMES_5, false);
                assertProcessing(session, slot, Items.IRON_ORE, 10, Items.IRON_INGOT, 10);
                menu.applyPatternMultiplier(PatternMultiplier.SWAP, false);
                assertProcessing(session, slot, Items.IRON_ORE, 10, Items.IRON_NUGGET, 30);
                menu.applyPatternMultiplier(PatternMultiplier.EQUALS_1, false);
                assertProcessing(session, slot, Items.IRON_ORE, 1, Items.IRON_NUGGET, 3);
                menu.applyPatternMultiplier(PatternMultiplier.DIVIDE_2, false);
                assertProcessing(session, slot, Items.IRON_ORE, 1, Items.IRON_NUGGET, 3);
                menu.replaceInPatterns(AEItemKey.of(Items.IRON_ORE), AEItemKey.of(Items.GOLD_ORE));
                assertProcessing(session, slot, Items.GOLD_ORE, 1, Items.IRON_NUGGET, 3);
                // A pattern needs its primary product.
                menu.replaceInPatterns(AEItemKey.of(Items.IRON_NUGGET), null);
                assertProcessing(session, slot, Items.GOLD_ORE, 1, Items.IRON_NUGGET, 3);
                slot.set(ItemStack.EMPTY);
            }
        });
    }

    private static void assertProcessing(Session session, Slot slot, Item input, long inputAmount, Item output,
                                         long outputAmount) {
        session.assertCount("Patterns", slot.getItem().getCount(), 3);
        var details = (AEProcessingPattern) PatternDetailsHelper.decodePattern(slot.getItem(),
                session.helper().getLevel());
        session.helper().assertTrue(new GenericStack(AEItemKey.of(input), inputAmount)
                .equals(details.getSparseInputs().getFirst()), "First ingredient: " + details.getSparseInputs());
        session.helper().assertTrue(new GenericStack(AEItemKey.of(output), outputAmount)
                .equals(details.getPrimaryOutput()), "Primary product: " + details.getPrimaryOutput());
    }

    /** Taking the terminal away would make its menu write to the empty stack, which the whole game shares. */
    @GameTest(template = "room", timeoutTicks = 100)
    public static void openTerminalStaysInTheOffhand(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        var player = TestPlayer.join(helper);
        player.giveTerminal(Inventory.SLOT_OFFHAND, network.accessPoint());
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            try {
                var menu = player.openTerminal(Inventory.SLOT_OFFHAND);
                int slot = menu.getSlots(WcwtSlotSemantics.AE2WTLIB_OFFHAND).getFirst().index;
                menu.clicked(slot, 0, ClickType.PICKUP, player.get());
                menu.clicked(slot, 3, ClickType.SWAP, player.get());
                helper.assertTrue(player.get().getOffhandItem().is(
                        ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get()), "The open terminal was taken away");
                player.get().getInventory().setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
                menu.setTerminalCollapsed(false);
                menu.getMenuHost().getPatternCacheInventory().setItemDirect(0, new ItemStack(Items.STONE));
                helper.assertTrue(ItemStack.EMPTY.getComponentsPatch().isEmpty(), "The empty stack was changed");
            } finally {
                player.close();
            }
        }).thenSucceed();
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void cellFilterIsKeptFromTheFirstChange(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            var cell = AEItems.ITEM_CELL_1K.stack();
            AEItems.ITEM_CELL_1K.get().getConfigInventory(cell).setStack(0,
                    new GenericStack(AEItemKey.of(Items.DIRT), 0));
            var host = new WirelessComprehensiveWorkTerminalMenuHost(ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get(),
                    player.get(), MenuLocators.forInventorySlot(0), (p, menu) -> { });
            host.getSubInventory(WirelessComprehensiveWorkTerminalMenuHost.INV_STORAGE_CELL).setItemDirect(0, cell);
        }, session -> {
            var menu = session.menu();
            menu.setCellConfigSlot(1, AEItemKey.of(Items.SAND));
            var cell = session.slot(WcwtSlotSemantics.WCWT_STORAGE_CELL, 0);
            var filter = AEItems.ITEM_CELL_1K.get().getConfigInventory(cell.getItem());
            helper.assertTrue(AEItemKey.of(Items.DIRT).equals(filter.getKey(0))
                    && AEItemKey.of(Items.SAND).equals(filter.getKey(1)), "The change of the filter is lost");

            // Another cell without a filter gets the one that was kept.
            menu.toggleCellCopyMode();
            cell.set(ItemStack.EMPTY);
            cell.set(AEItems.ITEM_CELL_4K.stack());
            filter = AEItems.ITEM_CELL_4K.get().getConfigInventory(cell.getItem());
            helper.assertTrue(AEItemKey.of(Items.SAND).equals(filter.getKey(1)), "The filter was not copied");

            menu.toggleCellCopyMode();
            cell.set(ItemStack.EMPTY);
            cell.set(AEItems.ITEM_CELL_1K.stack());
            helper.assertTrue(AEItems.ITEM_CELL_1K.get().getConfigInventory(cell.getItem()).isEmpty(),
                    "The filter was copied although it should have been cleared");
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void toolkitRemembersItsSlots(GameTestHelper helper) {
        withTerminal(helper, (network, player) -> {
            TestPlayer.install(player.get().getInventory().getItem(0), ModItems.TOOLKIT_CARD.get().getDefaultInstance());
        }, session -> {
            var menu = session.menu();
            menu.getMenuHost().setCurrentExtendedUI(ExtendedUIType.TOOLKIT);
            var toolkit = menu.getSlots(WcwtSlotSemantics.WCWT_TOOLKIT);
            toolkit.get(5).set(new ItemStack(Items.IRON_PICKAXE));
            menu.setToolkitMemorySlot(5, true);
            toolkit.get(5).set(ItemStack.EMPTY);
            menu.setToolkitMemorySlot(0, true);
            var inventory = session.player().get().getInventory();
            inventory.setItem(9, new ItemStack(Items.IRON_PICKAXE));
            inventory.setItem(10, new ItemStack(Items.IRON_SHOVEL));
            for (var slot : menu.getSlots(SlotSemantics.PLAYER_INVENTORY).subList(0, 2)) {
                menu.quickMoveStack(session.player().get(), slot.index);
            }
            session.assertStack("Reserved slot", toolkit.get(5).getItem(), Items.IRON_PICKAXE, 1);
            session.assertStack("First free slot", toolkit.get(0).getItem(), Items.IRON_SHOVEL, 1);
            menu.quickMoveStack(session.player().get(), toolkit.get(5).index);
            session.assertCount("Pickaxes taken out", session.carriedByPlayer(Items.IRON_PICKAXE), 1);
        });
    }

    @GameTest(template = "room", timeoutTicks = 100)
    public static void accessPointCanBeBrokenWhileTheTerminalIsOpen(GameTestHelper helper) {
        var network = TestNetwork.build(helper, 1, 1);
        var player = TestPlayer.join(helper);
        player.giveTerminal(0, network.accessPoint());
        player.get().moveTo(helper.absoluteVec(new Vec3(4, 2, 4)));
        helper.startSequence().thenIdle(20)
                .thenExecute(() -> player.openTerminal(0))
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(player.menu().getMenuHost().getLinkStatus().connected(), "Not connected");
                    helper.getLevel().destroyBlock(network.accessPoint().pos(), false);
                    player.menu().broadcastChanges();
                    helper.assertFalse(player.menu().getMenuHost().getLinkStatus().connected(), "Still connected");
                    helper.assertTrue(player.menu().getMenuHost().getActionableNode() == null, "Still has a node");
                })
                .thenIdle(5)
                .thenExecute(player::close)
                .thenSucceed();
    }
}
