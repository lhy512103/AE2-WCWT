package com.lhy.wcwt.menu;

import appeng.api.config.Actionable;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import appeng.items.storage.ViewCellItem;
import appeng.util.prioritylist.IPartitionList;
import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.pull.WcwtMeIngredientExtraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** Moves items between an open terminal and its network. Nothing happens on the client, which has no storage. */
final class TerminalNetwork {
    private final Player player;
    private final @Nullable MEStorage storage;
    private final IEnergySource energy;
    private final Supplier<IActionSource> source;
    private final Supplier<List<ItemStack>> viewCells;

    TerminalNetwork(Player player, @Nullable MEStorage storage, IEnergySource energy, Supplier<IActionSource> source,
                    Supplier<List<ItemStack>> viewCells) {
        this.player = player;
        this.storage = player.level().isClientSide() ? null : storage;
        this.energy = energy;
        this.source = source;
        this.viewCells = viewCells;
    }

    /** What the view cells in the terminal allow, or null if they allow everything. */
    @Nullable
    IPartitionList viewCellFilter() {
        return ViewCellItem.createItemFilter(viewCells.get());
    }

    WcwtMeIngredientExtraction.AvailableItems availableItems() {
        return WcwtMeIngredientExtraction.AvailableItems.of(
                storage == null ? new appeng.api.stacks.KeyCounter() : storage.getAvailableStacks(), viewCellFilter());
    }

    long extract(AEKey key, long amount) {
        return storage == null || amount <= 0 ? 0
                : StorageHelper.poweredExtraction(energy, storage, key, amount, source.get());
    }

    /** Takes out the whole amount or nothing. */
    boolean extractAll(AEKey key, long amount) {
        if (storage == null || StorageHelper.poweredExtraction(energy, storage, key, amount, source.get(),
                Actionable.SIMULATE) < amount) {
            return false;
        }
        long extracted = extract(key, amount);
        if (extracted < amount) {
            giveBack(key, extracted);
            return false;
        }
        return true;
    }

    boolean canInsert(AEKey key, long amount) {
        return storage != null && StorageHelper.poweredInsert(energy, storage, key, amount, source.get(),
                Actionable.SIMULATE) >= amount;
    }

    long insert(AEKey key, long amount) {
        return storage == null || amount <= 0 ? 0
                : StorageHelper.poweredInsert(energy, storage, key, amount, source.get());
    }

    /**
     * Returns something that was just extracted. A powered insert can fall short when energy runs out, so the rest goes
     * in unpowered (the energy was paid on extraction), and whatever the network still refuses goes to the player rather
     * than vanishing.
     */
    void giveBack(AEKey key, long amount) {
        if (storage == null || amount <= 0) {
            return;
        }
        long remaining = amount - insert(key, amount);
        if (remaining > 0) {
            remaining -= storage.insert(key, remaining, Actionable.MODULATE, source.get());
        }
        if (remaining <= 0) {
            return;
        }
        if (!(key instanceof AEItemKey itemKey)) {
            WcwtMod.LOGGER.warn("WCWT could not return {} x {} to the network", remaining, key);
            return;
        }
        while (remaining > 0) {
            int count = (int) Math.min(remaining, itemKey.getMaxStackSize());
            ItemStack stack = itemKey.toStack(count);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            remaining -= count;
        }
    }

    /**
     * Puts one new item into every slot that crafting emptied, like AE2's crafting terminal. It does not restore the
     * former size of the stack.
     */
    void refillEmptied(InternalInventory ingredients, ItemStack[] before) {
        if (storage == null) {
            return;
        }
        var filter = viewCellFilter();
        for (int slot = 0; slot < Math.min(ingredients.size(), before.length); slot++) {
            AEItemKey key = AEItemKey.of(before[slot]);
            if (key == null || !ingredients.getStackInSlot(slot).isEmpty() || filter != null && !filter.isListed(key)
                    || extract(key, 1) <= 0) {
                continue;
            }
            giveBack(key, ingredients.insertItem(slot, key.toStack(1), false).getCount());
        }
    }
}
