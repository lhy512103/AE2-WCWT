package com.lhy.wcwt.helpers;

import appeng.api.inventories.InternalInventory;
import appeng.items.contents.StackDependentSupplier;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.InternalInventoryHost;
import appeng.util.inv.SupplierInternalInventory;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.function.Function;
import java.util.function.Supplier;

/** Reads and writes what is stored on the terminal item. */
final class TerminalData {
    private final Player player;
    private final Supplier<ItemStack> terminal;

    TerminalData(Player player, Supplier<ItemStack> terminal) {
        this.player = player;
        this.terminal = terminal;
    }

    /** A value that is kept on the terminal. Reading it does not need to find the terminal again. */
    final class Setting<T> {
        private final DataComponentType<T> type;
        private T value;

        private Setting(DataComponentType<T> type, T defaultValue) {
            this.type = type;
            this.value = terminal.get().getOrDefault(type, defaultValue);
        }

        T get() {
            return value;
        }

        void set(T value) {
            this.value = value;
            TerminalData.this.set(type, value);
        }
    }

    <T> Setting<T> setting(DataComponentType<T> type, T defaultValue) {
        return new Setting<>(type, defaultValue);
    }

    <T> T get(DataComponentType<T> type, T defaultValue) {
        return terminal.get().getOrDefault(type, defaultValue);
    }

    <T> void set(DataComponentType<T> type, T value) {
        set(terminal.get(), type, value);
    }

    /** The terminal can be gone while its screen is open. The empty stack belongs to the whole game: never change it. */
    private static <T> void set(ItemStack stack, DataComponentType<T> type, T value) {
        if (!stack.isEmpty()) {
            stack.set(type, value);
        }
    }

    InternalInventory inventory(DataComponentType<ItemContainerContents> type, int size) {
        return inventory(type, size, () -> { });
    }

    /** @param onChange called on the server before a change is stored */
    InternalInventory inventory(DataComponentType<ItemContainerContents> type, int size, Runnable onChange) {
        return inventory(stack -> {
            var inventory = new AppEngInternalInventory(new Host(onChange) {
                @Override
                public void saveChangedInventory(AppEngInternalInventory changed) {
                    set(stack, type, changed.toItemContainerContents());
                }
            }, size);
            inventory.fromItemContainerContents(stack.getOrDefault(type, ItemContainerContents.EMPTY));
            return inventory;
        });
    }

    InternalInventory singleItem(DataComponentType<ItemStack> type) {
        return inventory(stack -> {
            var inventory = new AppEngInternalInventory(new Host(() -> { }) {
                @Override
                public void saveChangedInventory(AppEngInternalInventory changed) {
                    set(stack, type, changed.getStackInSlot(0));
                }
            }, 1, 1);
            inventory.setItemDirect(0, stack.getOrDefault(type, ItemStack.EMPTY));
            return inventory;
        });
    }

    /** The item can be replaced by another stack while the terminal is open, which has to be read again. */
    private InternalInventory inventory(Function<ItemStack, InternalInventory> load) {
        return new SupplierInternalInventory<>(new StackDependentSupplier<>(terminal, load));
    }

    private abstract class Host implements InternalInventoryHost {
        private final Runnable onChange;

        Host(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void onChangeInventory(AppEngInternalInventory inventory, int slot) {
            onChange.run();
        }

        @Override
        public boolean isClientSide() {
            return player.level().isClientSide();
        }
    }
}
