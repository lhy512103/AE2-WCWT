package com.lhy.wcwt.practice;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.block.crafting.PatternProviderBlock;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.WirelessTerminalItem;
import com.lhy.wcwt.init.ModComponents;
import com.lhy.wcwt.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

record WcwtPracticeRoom(ServerLevel level, BlockPos origin) {
    static final int LOG_COUNT = 16;
    static final String FIRST_PROVIDER = "WCWT Furnace A";

    BlockPos accessPoint() {
        return drive().above();
    }

    BlockPos drive() {
        return origin.offset(5, 1, 3);
    }

    BlockPos providerPos() {
        return origin.offset(6, 1, 3);
    }

    PatternProviderBlockEntity provider() {
        return (PatternProviderBlockEntity) level.getBlockEntity(providerPos());
    }

    AABB bounds() {
        return new AABB(Vec3.atLowerCornerOf(origin.offset(2, 0, 2)),
                Vec3.atLowerCornerOf(origin.offset(14, 6, 14)));
    }

    void build() {
        clear();
        for (var pos : BlockPos.betweenClosed(origin.offset(2, 0, 2), origin.offset(13, 3, 13))) {
            int x = pos.getX() - origin.getX();
            int y = pos.getY() - origin.getY();
            int z = pos.getZ() - origin.getZ();
            Block block = y == 0
                    ? (x == 2 || x == 13 || z == 2 || z == 13 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_QUARTZ)
                    : z == 2 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.AIR;
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
        level.setBlockAndUpdate(origin.offset(4, 1, 3), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        level.setBlockAndUpdate(drive(), AEBlocks.DRIVE.block().defaultBlockState());
        var access = AEBlocks.WIRELESS_ACCESS_POINT.block();
        level.setBlockAndUpdate(accessPoint(), access.getOrientationStrategy().setFacing(access.defaultBlockState(), Direction.UP));
        level.setBlockAndUpdate(providerPos(), AEBlocks.PATTERN_PROVIDER.block().defaultBlockState()
                .setValue(PatternProviderBlock.PUSH_DIRECTION, appeng.block.crafting.PushDirection.fromDirection(Direction.SOUTH)));
        level.setBlockAndUpdate(providerPos().south(), Blocks.FURNACE.defaultBlockState()
                .setValue(FurnaceBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(origin.offset(3, 1, 5), Blocks.STONECUTTER.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(4, 1, 5), Blocks.CRAFTING_TABLE.defaultBlockState());
        renameProvider(FIRST_PROVIDER);

        var cellStack = AEItems.ITEM_CELL_1K.stack();
        var cell = StorageCells.getCellInventory(cellStack, null);
        if (cell == null || !(level.getBlockEntity(drive()) instanceof DriveBlockEntity drive)) {
            throw new IllegalStateException("Could not initialize the practice storage cell");
        }
        cell.insert(AEItemKey.of(Items.OAK_LOG), LOG_COUNT, Actionable.MODULATE, IActionSource.empty());
        cell.persist();
        drive.getInternalInventory().setItemDirect(0, cellStack);
    }

    void clear() {
        level.getChunkAt(origin);
        // Empty block entities before replacing them. AE2 and vanilla containers drop their contents on removal.
        for (var pos : BlockPos.betweenClosed(origin.offset(2, 1, 2), origin.offset(13, 3, 13))) {
            var entity = level.getBlockEntity(pos);
            if (entity instanceof Clearable clearable) {
                clearable.clearContent();
            }
            if (!level.isEmptyBlock(pos)) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        clearDrops();
    }

    void provision(ServerPlayer player, boolean autoUpload) {
        var inv = player.getInventory();
        inv.clearContent();
        inv.setSelectedSlot(0);
        var item = ModItems.WIRELESS_COMPREHENSIVE_WORK_TERMINAL.get();
        var terminal = new ItemStack(item);
        terminal.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                Component.translatable("item.wcwt.practice_terminal"));
        terminal.set(ModComponents.TERMINAL_COLLAPSED.get(), true);
        terminal.set(ModComponents.PATTERN_MANAGEMENT_UPLOAD_ENABLED.get(), autoUpload);
        terminal.set(ModComponents.PATTERN_MANAGEMENT_SHOW_SLOTS.get(), true);
        WirelessTerminalItem.LINKABLE_HANDLER.link(terminal, GlobalPos.of(level.dimension(), accessPoint()));
        item.injectAEPower(terminal, item.getAEMaxPower(terminal), Actionable.MODULATE);
        inv.setItem(0, terminal);
        inv.setItem(1, new ItemStack(Items.RAW_COPPER));
        inv.setItem(2, new ItemStack(Items.COPPER_INGOT));
        inv.setItem(3, AEItems.BLANK_PATTERN.stack(16));
        inv.setChanged();
    }

    void renameProvider(String name) {
        provider().setName(name);
        provider().setChanged();
    }

    void teleportHere(ServerPlayer player) {
        player.teleportTo(level, origin.getX() + 6.5, origin.getY() + 1, origin.getZ() + 9.5, java.util.Set.of(), 180, 0, true);
    }

    private void clearDrops() {
        for (var item : level.getEntitiesOfClass(ItemEntity.class, bounds().inflate(1))) {
            item.discard();
        }
    }
}
