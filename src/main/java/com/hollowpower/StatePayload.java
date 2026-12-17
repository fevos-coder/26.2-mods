package com.hollowpower;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> caster: camera er jonno state (phase, tick, projectile/impact position, wave radius). */
public record StatePayload(int phase, int tick, double x, double y, double z,
                           float ax, float ay, float az, float wave, boolean cinematic) implements CustomPacketPayload {
    public static final Type<StatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(HollowPowerMod.MOD_ID, "state"));
    public static final StreamCodec<FriendlyByteBuf, StatePayload> CODEC = StreamCodec.ofMember(StatePayload::write, StatePayload::read);

    private static StatePayload read(FriendlyByteBuf buf) {
        int phase = buf.readUnsignedByte();
        int tick = buf.readInt();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        float ax = buf.readFloat();
        float ay = buf.readFloat();
        float az = buf.readFloat();
        float wave = buf.readFloat();
        boolean cinematic = buf.readBoolean();
        return new StatePayload(phase, tick, x, y, z, ax, ay, az, wave, cinematic);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeByte(phase);
        buf.writeInt(tick);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(ax);
        buf.writeFloat(ay);
        buf.writeFloat(az);
        buf.writeFloat(wave);
        buf.writeBoolean(cinematic);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
