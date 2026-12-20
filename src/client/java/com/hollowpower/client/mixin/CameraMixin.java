package com.hollowpower.client.mixin;

import com.hollowpower.client.CinematicCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Cinematic cholar somoy Camera er rotation ar position (setter er argument) nijer value diye bodle dey.
 * require = 0: method na mille crash na kore, shudhu camera notun jaygay jabe na.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private float hollowpower$yaw(float yRot) {
        return CinematicCamera.isReady() ? CinematicCamera.frame().yaw() : yRot;
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float hollowpower$pitch(float xRot) {
        return CinematicCamera.isReady() ? CinematicCamera.frame().pitch() : xRot;
    }

    @ModifyVariable(method = "setPosition(DDD)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private double hollowpower$x(double x) {
        return CinematicCamera.isReady() ? CinematicCamera.frame().x() : x;
    }

    @ModifyVariable(method = "setPosition(DDD)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private double hollowpower$y(double y) {
        return CinematicCamera.isReady() ? CinematicCamera.frame().y() : y;
    }

    @ModifyVariable(method = "setPosition(DDD)V", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private double hollowpower$z(double z) {
        return CinematicCamera.isReady() ? CinematicCamera.frame().z() : z;
    }
}
