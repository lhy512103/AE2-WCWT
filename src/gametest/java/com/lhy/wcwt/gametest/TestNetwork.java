package com.lhy.wcwt.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.StorageCells;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** A powered ME network with one wireless access point, built out of real AE2 blocks. */
public final class TestNetwork {
    private final GameTestHelper helper;
    private final List<DriveBlockEntity> drives = new ArrayList<>();
    private final List<PatternProviderBlockEntity> providers = new ArrayList<>();
    private final BlockPos accessPoint;

    private TestNetwork(GameTestHelper helper, int driveCount, int providerCount) {
        this.helper = helper;
        int width = helper.getBounds().getXsize() > 20 ? 38 : 7;
        // Every machine sits next to the previous one in a serpentine row, so the line is one connected network.
        var cursor = new Cursor(width);
        place(cursor.next(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        accessPoint = cursor.next();
        var access = AEBlocks.WIRELESS_ACCESS_POINT.block();
        // The access point only connects through its back, so it hangs on top of the next machine.
        for (int i = 0; i < driveCount; i++) {
            var pos = i == 0 ? accessPoint : cursor.next();
            place(pos, AEBlocks.DRIVE.block().defaultBlockState());
            drives.add((DriveBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos)));
        }
        place(accessPoint.above(), access.getOrientationStrategy().setFacing(access.defaultBlockState(), Direction.UP));
        for (int i = 0; i < providerCount; i++) {
            var pos = cursor.next();
            place(pos, AEBlocks.PATTERN_PROVIDER.block().defaultBlockState());
            providers.add((PatternProviderBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos)));
        }
    }

    public static TestNetwork build(GameTestHelper helper, int drives, int providers) {
        return new TestNetwork(helper, drives, providers);
    }

    private void place(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        helper.setBlock(pos, state);
    }

    public GlobalPos accessPoint() {
        return GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(accessPoint.above()));
    }

    public IGrid grid() {
        var grid = drives.getFirst().getMainNode().getGrid();
        if (grid == null) {
            throw new IllegalStateException("The test network has not formed yet");
        }
        return grid;
    }

    public List<DriveBlockEntity> drives() {
        return drives;
    }

    public List<PatternProviderBlockEntity> providers() {
        return providers;
    }

    public long insert(AEKey key, long amount) {
        return grid().getStorageService().getInventory()
                .insert(key, amount, Actionable.MODULATE, IActionSource.empty());
    }

    public long stored(AEKey key) {
        return grid().getStorageService().getInventory().getAvailableStacks().get(key);
    }

    public void addCell(int drive) {
        var inventory = drives.get(drive).getInternalInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStackInSlot(slot).isEmpty()) {
                inventory.setItemDirect(slot, AEItems.ITEM_CELL_64K.stack());
                return;
            }
        }
        throw new IllegalStateException("Drive is full");
    }

    /** Fills the drives with distinct item keys, 63 per cell, and returns them. */
    public List<AEItemKey> fillWithDistinctItems(int types) {
        var keys = new ArrayList<AEItemKey>(types);
        int cell = 0;
        for (var drive : drives) {
            for (int slot = 0; slot < drive.getCellCount() && keys.size() < types; slot++, cell++) {
                var stack = AEItems.ITEM_CELL_64K.stack();
                var inventory = StorageCells.getCellInventory(stack, null);
                for (int i = 0; i < 63 && keys.size() < types; i++) {
                    var key = distinctItem(keys.size());
                    inventory.insert(key, 64 + keys.size(), Actionable.MODULATE, IActionSource.empty());
                    keys.add(key);
                }
                inventory.persist();
                drive.getInternalInventory().setItemDirect(slot, stack);
            }
        }
        if (keys.size() < types) {
            throw new IllegalStateException("Not enough drives for " + types + " item types");
        }
        return keys;
    }

    private static final net.minecraft.world.item.Item[] BASES = {Items.STONE, Items.OAK_PLANKS, Items.IRON_INGOT,
            Items.COBBLESTONE, Items.GLASS, Items.REDSTONE, Items.GOLD_INGOT, Items.PAPER};

    public static AEItemKey distinctItem(int index) {
        var stack = new ItemStack(BASES[index % BASES.length]);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Item " + index));
        return AEItemKey.of(stack);
    }

    /** Walks x back and forth, stepping z by one at each end, so consecutive cells always touch. */
    private static final class Cursor {
        private final int width;
        private int index;

        private Cursor(int width) {
            this.width = width;
        }

        BlockPos next() {
            int row = index / width;
            int column = index % width;
            index++;
            return new BlockPos(1 + (row % 2 == 0 ? column : width - 1 - column), 1, 1 + row);
        }
    }
}
