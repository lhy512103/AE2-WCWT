package com.lhy.wcwt.menu;

import appeng.api.storage.ISubMenuHost;
import appeng.menu.AEBaseMenu;
import appeng.menu.ISubMenu;
import appeng.menu.slot.FakeSlot;
import appeng.util.ConfigMenuInventory;
import com.lhy.wcwt.helpers.WirelessComprehensiveWorkTerminalMenuHost;
import com.lhy.wcwt.init.ModMenus;
import com.lhy.wcwt.network.TopActionPacket;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import net.minecraft.world.entity.player.Inventory;

public class WcwtMagnetMenu extends AEBaseMenu implements ISubMenu {
    private final WirelessComprehensiveWorkTerminalMenuHost host;

    public WcwtMagnetMenu(int id, Inventory playerInventory, WirelessComprehensiveWorkTerminalMenuHost host) {
        super(ModMenus.WCWT_MAGNET_MENU.get(), id, playerInventory, host);
        this.host = host;

        addConfigSlots(host.getPickupFilter().items().createMenuWrapper(), AE2wtlibSlotSemantics.PICKUP_CONFIG);
        addConfigSlots(host.getInsertFilter().items().createMenuWrapper(), AE2wtlibSlotSemantics.INSERT_CONFIG);
        createPlayerInventorySlots(playerInventory);

        registerClientAction(WirelessComprehensiveWorkTerminalMenu.TOP_ACTION, TopActionPacket.Action.class,
                this::handleTopAction);
    }

    private void addConfigSlots(ConfigMenuInventory inv, appeng.menu.SlotSemantic semantic) {
        for (int i = 0; i < inv.size(); i++) {
            addSlot(new FakeSlot(inv, i), semantic);
        }
    }

    public WirelessComprehensiveWorkTerminalMenuHost getWcwtHost() {
        return host;
    }

    public void handleTopAction(TopActionPacket.Action action) {
        if (isClientSide()) {
            sendClientAction(WirelessComprehensiveWorkTerminalMenu.TOP_ACTION, action);
        }
        changeFilters(host, action);
    }

    static void changeFilters(WirelessComprehensiveWorkTerminalMenuHost host, TopActionPacket.Action action) {
        var pickup = host.getPickupFilter();
        var insert = host.getInsertFilter();
        switch (action) {
            case TOGGLE_PICKUP_MODE -> pickup.toggleMode();
            case TOGGLE_INSERT_MODE -> insert.toggleMode();
            case COPY_UP -> pickup.copyItemsFrom(insert);
            case COPY_DOWN -> insert.copyItemsFrom(pickup);
            case SWITCH_FILTERS -> pickup.swapItemsWith(insert);
            default -> {
            }
        }
    }

    @Override
    public ISubMenuHost getHost() {
        return host;
    }
}
