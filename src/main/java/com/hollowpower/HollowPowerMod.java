package com.hollowpower;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class HollowPowerMod implements ModInitializer {
    public static final String MOD_ID = "hollowpower";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(ActivatePayload.TYPE, ActivatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PosePayload.TYPE, PosePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActivatePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            player.level().getServer().execute(() -> AbilityManager.start(player));
        });
        ServerTickEvents.END_SERVER_TICK.register(AbilityManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> AbilityManager.onDisconnect(handler.getPlayer()));
    }
}
