package com.hollowpower.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ability cholar somoy player er hat er pose (Gojo video dekhe).
 * 1 = dui hat chest e jora (blue/red/merge), 2 = dan hat mukher kache tola, 3 = dan hat samne extend (launch),
 * 4 = dui hat dui pase khola + matha pichone (haoa te uthar somoy).
 * Prottek pose = { R xRot, R yRot, R zRot,  L xRot, L yRot, L zRot,  head xRot delta }  (radian)
 */
public final class PoseClient {
    /** Render state e pose angle rakhar jonno key. Length 7 hole pose ache, 0 hole nai. */
    public static final RenderStateDataKey<float[]> KEY = RenderStateDataKey.create(() -> "Hollow Power arm pose");
    public static final float[] NONE = new float[0];

    private static final float[][] POSES = {
            {0f, 0f, 0f, 0f, 0f, 0f, 0f},
            {-1.2f, -0.5f, 0f, -1.2f, 0.5f, 0f, 0f},          // 1 hat chest e jora
            {-2.1f, -0.15f, 0.1f, -1.2f, 0.7f, 0f, 0f},       // 2 dan hat mukher kache, bam hat chest e
            {-1.6f, 0f, 0.05f, -0.9f, 0.8f, 0.1f, 0f},        // 3 dan hat pura samne, bam hat chest e
            {-0.15f, 0f, 1.95f, -0.5f, 0f, -1.25f, -0.55f}    // 4 dui hat dui pase khola, matha pichone (uthar somoy)
    };

    private static final Map<UUID, Integer> TARGET = new HashMap<>();
    private static final Map<UUID, float[]> CURRENT = new HashMap<>();

    private PoseClient() {}

    public static void set(UUID id, int pose) {
        if (pose <= 0 || pose >= POSES.length) {
            TARGET.remove(id);
            CURRENT.remove(id);
        } else {
            TARGET.put(id, pose);
        }
    }

    public static void clear() {
        TARGET.clear();
        CURRENT.clear();
    }

    /** Ei player er ekhon-kar (smooth) arm angle. Pose na thakle NONE. */
    public static float[] angles(UUID id) {
        Integer pose = TARGET.get(id);
        if (pose == null) return NONE;
        float[] cur = CURRENT.computeIfAbsent(id, k -> new float[7]);
        float[] tgt = POSES[pose];
        for (int i = 0; i < 7; i++) cur[i] += (tgt[i] - cur[i]) * 0.25f;
        return cur;
    }
}
