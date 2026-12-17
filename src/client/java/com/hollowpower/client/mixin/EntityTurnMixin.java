package com.hollowpower.client.mixin;

import com.hollowpower.client.CinematicCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cinematic cholar somoy mouse diye ghurano lock, jate character er mukh nijer jayga e thake. */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void hollowpower$lockLook(double yRot, double xRot, CallbackInfo ci) {
        if (CinematicCamera.isActive() && (Object) this == Minecraft.getInstance().player) {
            ci.cancel();
        }
    }
}
