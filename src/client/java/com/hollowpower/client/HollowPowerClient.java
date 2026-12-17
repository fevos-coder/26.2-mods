package com.hollowpower.client;

import com.hollowpower.ActivatePayload;
import com.hollowpower.PosePayload;
import com.hollowpower.StatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class HollowPowerClient implements ClientModInitializer {
    private static KeyMapping activateKey;

    @Override
    public void onInitializeClient() {
        activateKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.hollowpower.activate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));

        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE,
                (payload, context) -> context.client().execute(() -> CinematicCamera.onState(context.client(), payload)));

        ClientPlayNetworking.registerGlobalReceiver(PosePayload.TYPE,
                (payload, context) -> context.client().execute(() -> PoseClient.set(payload.id(), payload.pose())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (activateKey.consumeClick()) {
                if (client.player == null) continue;
                if (CinematicCamera.isActive()) CinematicCamera.skip(client);   // camera cholar somoy H = skip
                else ClientPlayNetworking.send(new ActivatePayload());
            }
            CinematicCamera.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CinematicCamera.stop(client);
            PoseClient.clear();
        });
    }
}
