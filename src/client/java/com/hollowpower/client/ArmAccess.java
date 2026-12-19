package com.hollowpower.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

import java.lang.reflect.Field;

/**
 * HumanoidModel er rightArm / leftArm field reflection diye dhori, jate Minecraft e field er naam bodle gele
 * build fail na kore (shudhu pose dekhabe na).
 */
public final class ArmAccess {
    private static Field right, left;
    private static boolean tried;

    private ArmAccess() {}

    private static void init() {
        tried = true;
        try {
            right = HumanoidModel.class.getDeclaredField("rightArm");
            left = HumanoidModel.class.getDeclaredField("leftArm");
            right.setAccessible(true);
            left.setAccessible(true);
        } catch (Throwable t) {
            right = null;
            left = null;
        }
    }

    /** a = { R xRot, R yRot, R zRot, L xRot, L yRot, L zRot } */
    public static void apply(Object model, float[] a) {
        if (!tried) init();
        if (right == null || left == null) return;
        try {
            ModelPart r = (ModelPart) right.get(model);
            ModelPart l = (ModelPart) left.get(model);
            if (r == null || l == null) return;
            r.xRot = a[0];
            r.yRot = a[1];
            r.zRot = a[2];
            l.xRot = a[3];
            l.yRot = a[4];
            l.zRot = a[5];
        } catch (Throwable ignored) {
        }
    }
}
