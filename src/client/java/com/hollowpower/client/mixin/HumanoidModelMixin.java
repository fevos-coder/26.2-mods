package com.hollowpower.client.mixin;

import com.hollowpower.client.PoseClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Model er dui hat custom pose e rakhe. require = 0: target na mille crash na kore, shudhu pose dekhabe na. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
    private void hollowpower$arms(HumanoidRenderState state, CallbackInfo ci) {
        float[] a = state.getData(PoseClient.KEY);
        if (a == null || a.length < 6) return;
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
        self.rightArm.xRot = a[0];
        self.rightArm.yRot = a[1];
        self.rightArm.zRot = a[2];
        self.leftArm.xRot = a[3];
        self.leftArm.yRot = a[4];
        self.leftArm.zRot = a[5];
    }
}
