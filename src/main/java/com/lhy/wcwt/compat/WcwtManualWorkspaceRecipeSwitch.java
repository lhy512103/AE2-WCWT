package com.lhy.wcwt.compat;

import appeng.parts.encoding.EncodingMode;
import com.lhy.wcwt.config.WcwtClientConfig;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import com.lhy.wcwt.network.ManualWorkspaceModePacket;
import com.lhy.wcwt.network.ModNetworking;
import org.jetbrains.annotations.Nullable;

public final class WcwtManualWorkspaceRecipeSwitch {
    private WcwtManualWorkspaceRecipeSwitch() {
    }

    public static void switchForTransfer(WirelessComprehensiveWorkTerminalMenu menu, EncodingMode encodingMode) {
        if (!WcwtClientConfig.autoSwitchManualWorkspaceOnRecipeTransfer()) {
            return;
        }
        forceSwitchForTransfer(menu, encodingMode);
    }

    /** 拉取材料到手动工作区时必须切到对应工作区，不受「自动切换」设置影响。 */
    public static void forceSwitchForTransfer(WirelessComprehensiveWorkTerminalMenu menu, EncodingMode encodingMode) {
        var target = targetMode(encodingMode);
        if (target == null || menu.getManualWorkspaceMode() == target) {
            return;
        }
        menu.setManualWorkspaceMode(target);
        ModNetworking.sendToServer(new ManualWorkspaceModePacket(target.ordinal()));
    }

    @Nullable
    private static WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode targetMode(EncodingMode encodingMode) {
        return switch (encodingMode) {
            case SMITHING_TABLE -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.SMITHING;
            case STONECUTTING -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.STONECUTTER;
            case CRAFTING, PROCESSING -> WirelessComprehensiveWorkTerminalMenu.ManualWorkspaceMode.CRAFTING;
        };
    }
}
