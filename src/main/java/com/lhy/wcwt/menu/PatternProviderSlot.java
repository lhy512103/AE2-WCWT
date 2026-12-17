package com.lhy.wcwt.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.helpers.patternprovider.PatternContainer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.LongFunction;

/**
 * A slot for a pattern of a provider in the network. Which one it shows changes with the scroll position; the client
 * only knows the patterns from the provider list and predicts its own clicks.
 */
public final class PatternProviderSlot extends Slot implements WcwtActivatableSlot {
    private final NetworkPatternProviders providers;
    private final boolean clientSide;
    private final int visibleIndex;
    private boolean active;
    private long providerId = -1L;
    private int providerSlot = -1;
    private ItemStack clientDisplayStack = ItemStack.EMPTY;
    private boolean clientDisplayDirty;

    PatternProviderSlot(NetworkPatternProviders providers, boolean clientSide, int visibleIndex) {
        super(new SimpleContainer(1), 0, 0, 0);
        this.providers = providers;
        this.clientSide = clientSide;
        this.visibleIndex = visibleIndex;
    }

    public int visibleIndex() {
        return visibleIndex;
    }

    public long providerId() {
        return providerId;
    }

    public int providerSlot() {
        return providerSlot;
    }

    public void setClientDisplayStack(ItemStack stack) {
        ItemStack next = stack == null ? ItemStack.EMPTY : stack.copy();
        if (clientDisplayDirty && !ItemStack.matches(clientDisplayStack, next)) {
            return;
        }
        this.clientDisplayStack = next;
        this.clientDisplayDirty = false;
    }

    public void forceClientDisplayStack(ItemStack stack) {
        this.clientDisplayStack = stack == null ? ItemStack.EMPTY : stack.copy();
        this.clientDisplayDirty = false;
    }

    public void setMapping(long providerId, int providerSlot) {
        if (this.providerId != providerId || this.providerSlot != providerSlot) {
            this.clientDisplayStack = ItemStack.EMPTY;
            this.clientDisplayDirty = false;
        }
        this.providerId = providerId;
        this.providerSlot = providerSlot;
        this.active = providerId > 0 && providerSlot >= 0;
    }

    public void clearMapping() {
        this.providerId = -1L;
        this.providerSlot = -1;
        this.clientDisplayStack = ItemStack.EMPTY;
        this.clientDisplayDirty = false;
        this.active = false;
    }

    @Nullable
    private InternalInventory resolveInventory() {
        return inventoryOf(providers::byId);
    }

    @Nullable
    private InternalInventory inventoryOf(LongFunction<PatternContainer> lookup) {
        if (providerId <= 0 || providerSlot < 0 || clientSide) {
            return null;
        }
        var provider = lookup.apply(providerId);
        if (provider == null) {
            return null;
        }
        var inv = provider.getTerminalPatternInventory();
        return inv != null && providerSlot < inv.size() ? inv : null;
    }

    @Override
    public ItemStack getItem() {
        var inv = inventoryOf(providers::byIdForDisplay);
        if (inv == null) {
            return clientDisplayStack;
        }
        return inv.getStackInSlot(providerSlot);
    }

    @Override
    public boolean hasItem() {
        return !getItem().isEmpty();
    }

    @Override
    public void set(ItemStack stack) {
        var inv = resolveInventory();
        if (inv == null) {
            clientDisplayStack = stack == null ? ItemStack.EMPTY : stack.copy();
            clientDisplayDirty = true;
            return;
        }
        inv.setItemDirect(providerSlot, stack == null ? ItemStack.EMPTY : stack.copy());
    }

    @Override
    public ItemStack remove(int amount) {
        var inv = resolveInventory();
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (inv == null) {
            ItemStack extracted = clientDisplayStack.split(amount);
            if (!extracted.isEmpty()) {
                clientDisplayDirty = true;
            }
            return extracted;
        }
        return inv.extractItem(providerSlot, amount, false);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return active
                && !stack.isEmpty()
                && PatternDetailsHelper.isEncodedPattern(stack)
                && (clientSide || resolveInventory() != null);
    }

    @Override
    public boolean mayPickup(Player player) {
        if (!active) {
            return false;
        }
        if (clientSide) {
            return !clientDisplayStack.isEmpty();
        }
        var inv = resolveInventory();
        return inv != null && !inv.getStackInSlot(providerSlot).isEmpty();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setWcwtActive(boolean active) {
        this.active = active;
    }
}
