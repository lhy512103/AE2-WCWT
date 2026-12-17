package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络数据包注册类
 */
@EventBusSubscriber(modid = WcwtMod.MOD_ID)
public class WcwtPackets {
    /**
     * Has to change whenever the content of a packet changes. The game then refuses to connect a client and a server
     * that do not understand each other, instead of disconnecting the player when the first such packet arrives.
     */
    private static final String PROTOCOL_VERSION = "2";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(WcwtPracticePacket.Request.TYPE, WcwtPracticePacket.Request.CODEC,
                WcwtPracticePacket.Request::handle);
        registrar.playToClient(WcwtPracticePacket.State.TYPE, WcwtPracticePacket.State.CODEC,
                com.lhy.wcwt.client.WcwtPracticeClient::receive);
        registrar.playToServer(OmniversalPatternTransferPacket.TYPE,
                OmniversalPatternTransferPacket.STREAM_CODEC, OmniversalPatternTransferPacket::handle);
        
        // 注册各种数据包
        registrar.playToServer(
            ExtendedUIPacket.TYPE,
            ExtendedUIPacket.STREAM_CODEC,
            ExtendedUIPacket::handle
        );
        
        registrar.playToServer(
            PatternSelectionPacket.TYPE,
            PatternSelectionPacket.STREAM_CODEC,
            PatternSelectionPacket::handle
        );
        
        registrar.playToServer(
            PatternMultiplierPacket.TYPE,
            PatternMultiplierPacket.STREAM_CODEC,
            PatternMultiplierPacket::handle
        );

        registrar.playToServer(
            PatternModePacket.TYPE,
            PatternModePacket.STREAM_CODEC,
            PatternModePacket::handle
        );

        registrar.playToServer(
            ManualWorkspaceModePacket.TYPE,
            ManualWorkspaceModePacket.STREAM_CODEC,
            ManualWorkspaceModePacket::handle
        );

        registrar.playToServer(
            ManualAnvilNamePacket.TYPE,
            ManualAnvilNamePacket.STREAM_CODEC,
            ManualAnvilNamePacket::handle
        );

        registrar.playToServer(
            EncodePatternPacket.TYPE,
            EncodePatternPacket.STREAM_CODEC,
            EncodePatternPacket::handle
        );
        registrar.optional().playToServer(EncodePatternPacket.Localized.TYPE, EncodePatternPacket.Localized.STREAM_CODEC,
                EncodePatternPacket.Localized::handle);

        registrar.playToServer(
            PatternEncodingModePacket.TYPE,
            PatternEncodingModePacket.STREAM_CODEC,
            PatternEncodingModePacket::handle
        );

        registrar.playToServer(
            PatternEncodingOptionPacket.TYPE,
            PatternEncodingOptionPacket.STREAM_CODEC,
            PatternEncodingOptionPacket::handle
        );

        registrar.playToServer(
            StonecuttingRecipeSelectionPacket.TYPE,
            StonecuttingRecipeSelectionPacket.STREAM_CODEC,
            StonecuttingRecipeSelectionPacket::handle
        );

        registrar.playToServer(
            CycleProcessingOutputPacket.TYPE,
            CycleProcessingOutputPacket.STREAM_CODEC,
            CycleProcessingOutputPacket::handle
        );

        registrar.playToServer(
            TopActionPacket.TYPE,
            TopActionPacket.STREAM_CODEC,
            TopActionPacket::handle
        );

        registrar.playToServer(
            WirelessSettingsPacket.TYPE,
            WirelessSettingsPacket.STREAM_CODEC,
            WirelessSettingsPacket::handle
        );

        registrar.playToServer(
            WcwtPickBlockPacket.TYPE,
            WcwtPickBlockPacket.STREAM_CODEC,
            WcwtPickBlockPacket::handle
        );

        registrar.playToClient(
            WcwtRestockAmountsPacket.TYPE,
            WcwtRestockAmountsPacket.STREAM_CODEC,
            WcwtRestockAmountsPacket::handle
        );

        registrar.playToClient(
            WcwtToolkitMenuBindPacket.TYPE,
            WcwtToolkitMenuBindPacket.STREAM_CODEC,
            WcwtToolkitMenuBindPacket::handle
        );

        registrar.playToServer(
            JeiCraftingTransferPacket.TYPE,
            JeiCraftingTransferPacket.STREAM_CODEC,
            JeiCraftingTransferPacket::handle
        );

        registrar.playToServer(
            WcwtPullRecipeInputsPacket.TYPE,
            WcwtPullRecipeInputsPacket.STREAM_CODEC,
            WcwtPullRecipeInputsPacket::handle
        );
        
        registrar.playToServer(
            DirectionChangePacket.TYPE,
            DirectionChangePacket.STREAM_CODEC,
            DirectionChangePacket::handle
        );

        registrar.playToServer(
            CopyPatternPacket.TYPE,
            CopyPatternPacket.STREAM_CODEC,
            CopyPatternPacket::handle
        );

        registrar.playToServer(
            ReplacePatternPacket.TYPE,
            ReplacePatternPacket.STREAM_CODEC,
            ReplacePatternPacket::handle
        );

        registrar.playToServer(
            CellWorkbenchActionPacket.TYPE,
            CellWorkbenchActionPacket.STREAM_CODEC,
            CellWorkbenchActionPacket::handle
        );

        registrar.playToServer(
            CellConfigSetPacket.TYPE,
            CellConfigSetPacket.STREAM_CODEC,
            CellConfigSetPacket::handle
        );

        registrar.playToServer(
            PatternProviderListPacket.Request.TYPE,
            PatternProviderListPacket.Request.STREAM_CODEC,
            PatternProviderListPacket.Request::handle
        );
        registrar.optional().playToServer(PatternProviderListPacket.Refresh.TYPE,
                PatternProviderListPacket.Refresh.STREAM_CODEC, PatternProviderListPacket.Refresh::handle);

        registrar.playToClient(
            PatternProviderListPacket.TYPE,
            PatternProviderListPacket.STREAM_CODEC,
            PatternProviderListPacket::handle
        );

        registrar.playToClient(
            PatternProviderFocusPacket.TYPE,
            PatternProviderFocusPacket.STREAM_CODEC,
            PatternProviderFocusPacket::handle
        );

        registrar.playToServer(
            PatternProviderSlotSyncPacket.TYPE,
            PatternProviderSlotSyncPacket.STREAM_CODEC,
            PatternProviderSlotSyncPacket::handle
        );

        registrar.playToServer(
            PatternManagementActionPacket.TYPE,
            PatternManagementActionPacket.STREAM_CODEC,
            PatternManagementActionPacket::handle
        );

        registrar.playToServer(
            PatternManagementUploadSettingPacket.TYPE,
            PatternManagementUploadSettingPacket.STREAM_CODEC,
            PatternManagementUploadSettingPacket::handle
        );

        registrar.playToServer(
            ToolkitNetworkToolDepositPacket.TYPE,
            ToolkitNetworkToolDepositPacket.STREAM_CODEC,
            ToolkitNetworkToolDepositPacket::handle
        );

        registrar.playToServer(
            ToolkitMemorySlotPacket.TYPE,
            ToolkitMemorySlotPacket.STREAM_CODEC,
            ToolkitMemorySlotPacket::handle
        );

        registrar.playToServer(
            WcwtToolkitHotbarSelectionPacket.TYPE,
            WcwtToolkitHotbarSelectionPacket.STREAM_CODEC,
            WcwtToolkitHotbarSelectionPacket::handle
        );

        registrar.playToServer(
            WcwtToolkitHotbarDropPacket.TYPE,
            WcwtToolkitHotbarDropPacket.STREAM_CODEC,
            WcwtToolkitHotbarDropPacket::handle
        );

        registrar.playToClient(
            WcwtToolkitHotbarSyncPacket.TYPE,
            WcwtToolkitHotbarSyncPacket.STREAM_CODEC,
            WcwtToolkitHotbarSyncPacket::handle
        );

        registrar.playToServer(
            OpenTerminalHotkeyPacket.TYPE,
            OpenTerminalHotkeyPacket.STREAM_CODEC,
            OpenTerminalHotkeyPacket::handle
        );

        registrar.playToServer(
            OpenToolkitHotkeyPacket.TYPE,
            OpenToolkitHotkeyPacket.STREAM_CODEC,
            OpenToolkitHotkeyPacket::handle
        );

        registrar.playToServer(
            ResonatingLightningPatternActionPacket.TYPE,
            ResonatingLightningPatternActionPacket.STREAM_CODEC,
            ResonatingLightningPatternActionPacket::handle
        );

        registrar.playToClient(DriveListPacket.TYPE, DriveListPacket.STREAM_CODEC, DriveListPacket::handle);
        registrar.playToClient(DriveCellDetailPacket.TYPE, DriveCellDetailPacket.STREAM_CODEC,
                DriveCellDetailPacket::handle);
        registrar.playToServer(DriveActionPacket.TYPE, DriveActionPacket.STREAM_CODEC, DriveActionPacket::handle);
        registrar.playToServer(DriveImportBookmarksPacket.TYPE, DriveImportBookmarksPacket.STREAM_CODEC,
                DriveImportBookmarksPacket::handle);
        registrar.playToServer(DriveVisibleOrderPacket.TYPE, DriveVisibleOrderPacket.STREAM_CODEC,
                DriveVisibleOrderPacket::handle);
        registrar.playToServer(ManualStonecutterRecipePacket.TYPE, ManualStonecutterRecipePacket.STREAM_CODEC,
                ManualStonecutterRecipePacket::handle);
        registrar.playToServer(TerminalCollapsePacket.TYPE, TerminalCollapsePacket.STREAM_CODEC,
                TerminalCollapsePacket::handle);
    }
}
