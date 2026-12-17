package com.hollowpower;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

/** Server -> sobar client: kon player er hat er pose koto number. */
public record PosePayload(UUID id, int pose) implements CustomPacketPayload {
    public static final Type<PosePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(HollowPowerMod.MOD_ID, "pose"));
    public static final StreamCodec<FriendlyByteBuf, PosePayload> CODEC = StreamCodec.ofMember(PosePayload::write, PosePayload::read);

    private static PosePayload read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        int pose = buf.readUnsignedByte();
        return new PosePayload(id, pose);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeByte(pose);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
