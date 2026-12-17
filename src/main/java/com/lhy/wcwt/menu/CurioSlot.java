package com.lhy.wcwt.menu;

import com.lhy.wcwt.compat.CuriosBridge;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.items.SlotItemHandler;

/** A slot of Curios API. Inventory Profiles Next is told to leave these slots alone by their class name. */
public final class CurioSlot extends SlotItemHandler implements WcwtActivatableSlot {
    private final WirelessComprehensiveWorkTerminalMenuHost host;
    private final String identifier;
    private final boolean canToggleRendering;
    private boolean renderStatus;
    private boolean active = true;

    CurioSlot(CuriosBridge.CurioSlotSpec spec, WirelessComprehensiveWorkTerminalMenuHost host) {
        super(spec.handler(), spec.slotIndex(), 0, 0);
        this.host = host;
        this.identifier = spec.identifier();
        this.canToggleRendering = spec.canToggleRendering();
        this.renderStatus = spec.renderStatus();
        setBackground(InventoryMenu.BLOCK_ATLAS, spec.icon());
    }

    public String getIdentifier() {
        return identifier;
    }

    public boolean canToggleRendering() {
        return canToggleRendering;
    }

    public boolean getRenderStatus() {
        return renderStatus;
    }

    public void toggleRenderStatus() {
        renderStatus = !renderStatus;
    }

    @Override
    public boolean mayPickup(Player player) {
        return getItem() != host.getItemStack() && super.mayPickup(player);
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
