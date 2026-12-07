package com.lhy.wcwt.network;

import com.lhy.wcwt.WcwtMod;
import com.lhy.wcwt.compat.minecraft.network.RegistryFriendlyByteBuf;
import com.lhy.wcwt.compat.minecraft.network.codec.StreamCodec;
import com.lhy.wcwt.compat.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.lhy.wcwt.menu.WirelessComprehensiveWorkTerminalMenu;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ManualStonecutterRecipePacket(ResourceLocation recipeId) implements CustomPacketPayload {
    public static final Type<ManualStonecutterRecipePacket> TYPE =
            new Type<>(com.lhy.wcwt.util.ResourceLocationCompat.id(WcwtMod.MOD_ID, "manual_stonecutter_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ManualStonecutterRecipePacket> STREAM_CODEC =
            StreamCodec.composite(
                    StreamCodec.of(RegistryFriendlyByteBuf::writeResourceLocation,
                            RegistryFriendlyByteBuf::readResourceLocation),
                    ManualStonecutterRecipePacket::recipeId,
                    ManualStonecutterRecipePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ManualStonecutterRecipePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof WirelessComprehensiveWorkTerminalMenu menu) {
                menu.selectManualStonecuttingRecipeFromServer(packet.recipeId());
            }
        });
    }
}
