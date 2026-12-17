package com.hollowpower;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: H chapa hoyeche. */
public record ActivatePayload() implements CustomPacketPayload {
    public static final Type<ActivatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(HollowPowerMod.MOD_ID, "activate"));
    public static final StreamCodec<FriendlyByteBuf, ActivatePayload> CODEC = StreamCodec.ofMember(ActivatePayload::write, ActivatePayload::read);

    private static ActivatePayload read(FriendlyByteBuf buf) {
        return new ActivatePayload();
    }

    private void write(FriendlyByteBuf buf) {
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
