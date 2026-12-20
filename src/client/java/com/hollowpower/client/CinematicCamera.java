package com.hollowpower.client;

import com.hollowpower.StatePayload;
import com.hollowpower.V3;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

import java.lang.reflect.Field;
import java.util.Random;

/**
 * Auto cinematic camera.
 * Player nijei camera entity thake + third-person (detached) camera, tai Minecraft nijer character ke render kore.
 * Camera er position/rotation CameraMixin diye override kora hoy (frame() theke).
 *  0 LIFT   : niche theke low-angle, uthche
 *  1,2 BLUE/RED : samne theke static shot (character majhkhane, dui pase dui orb)
 *  3 MERGE  : samne theke, duita orb majhkhane mile purple, character orb er pichone
 *  4 PURPLE : mukh/hat close-up, tarpor pase theke hat + orb
 *  5 FLIGHT : projectile er pichone theke follow
 *  6 IMPACT : ucho theke wide shot, wave barle camera dure + upore soriye jay
 */
public final class CinematicCamera {
    /** Vanilla third-person camera setar por je doorotto e pichone soriye dey. Ta compensate kora hoy. */
    private static final double VANILLA_ZOOM = 4.0;

    public record Frame(double x, double y, double z, float yaw, float pitch) {}

    private static final Random RNG = new Random();

    private static boolean active = false;
    private static boolean skipped = false;
    private static ClientInput savedInput;
    private static CameraType savedType;
    private static boolean savedHud;

    private static int phase, phaseTick;
    private static V3 anchor = V3.ZERO;
    private static V3 aim = new V3(0, 0, 1);
    private static float wave;

    // smooth target (pos/look) + tick-to-tick interpolation
    private static V3 pos, look;
    private static double px, py, pz, cx, cy, cz;
    private static float pYaw, pPitch, cYaw, cPitch;
    private static long tickNanos;
    private static boolean haveFrame;

    private CinematicCamera() {}

    public static boolean isActive() { return active; }

    public static boolean isReady() { return active && haveFrame; }

    public static void onState(Minecraft mc, StatePayload s) {
        if (s.phase() == 0 && s.tick() <= 1) skipped = false;     // notun ability = camera abar chalu
        if (!s.cinematic()) { stop(mc); return; }
        if (skipped || mc.player == null || mc.level == null) return;
        if (!active) start(mc);
        phase = s.phase();
        phaseTick = s.tick();
        anchor = new V3(s.x(), s.y(), s.z());
        aim = new V3(s.ax(), s.ay(), s.az());
        wave = s.wave();
    }

    private static ClientInput dummyInput() {
        ClientInput in = new ClientInput();
        in.keyPresses = new Input(false, false, false, false, false, false, false);
        return in;
    }

    private static Field hideGuiField() {
        try {
            Field f = Options.class.getDeclaredField("hideGui");
            f.setAccessible(true);
            return f;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean getHideGui(Minecraft mc) {
        try {
            Field f = hideGuiField();
            return f != null && f.getBoolean(mc.options);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setHideGui(Minecraft mc, boolean v) {
        try {
            Field f = hideGuiField();
            if (f != null) f.setBoolean(mc.options, v);
        } catch (Throwable ignored) {
        }
    }

    private static void start(Minecraft mc) {
        active = true;
        pos = null;
        look = null;
        haveFrame = false;
        savedType = mc.options.getCameraType();
        for (CameraType t : CameraType.values()) {                // third-person (pichon theke) = player render hoy
            if (!t.isFirstPerson() && !t.isMirrored()) {
                mc.options.setCameraType(t);
                break;
            }
        }
        savedHud = getHideGui(mc);
        setHideGui(mc, true);                                     // HUD + first-person hat lukao
        savedInput = mc.player.input;
        mc.player.input = dummyInput();                           // WASD / jump lock
    }

    public static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        pos = null;
        look = null;
        haveFrame = false;
        if (savedType != null) mc.options.setCameraType(savedType);
        setHideGui(mc, savedHud);
        if (mc.player != null && savedInput != null) mc.player.input = savedInput;
        savedInput = null;
        savedType = null;
    }

    /** Player H chepe camera skip korte chaile. */
    public static void skip(Minecraft mc) {
        skipped = true;
        stop(mc);
    }

    public static void tick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null || mc.level == null) { stop(mc); return; }

        V3 feet = new V3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        V3 body = feet.add(0, 1.4, 0);
        V3 eye = feet.add(0, 1.62, 0);
        V3 h = new V3(aim.x, 0, aim.z);
        h = h.length() < 1.0E-2 ? new V3(0, 0, 1) : h.normalized();
        V3 side = new V3(-h.z, 0, h.x);                           // character er dan dik

        V3 camT, lookT;
        double smooth, shake, u;

        switch (phase) {
            case 0 -> {                                           // LIFT: niche theke low-angle
                u = Math.min(1.0, phaseTick / 30.0);
                double ang = lerp(u, 1.1, 0.2);
                double dist = lerp(u, 8.0, 7.0);
                camT = body.add(h.scale(Math.cos(ang) * dist)).add(side.scale(Math.sin(ang) * dist))
                        .add(0, lerp(u, -1.4, -0.2), 0);
                lookT = body.add(0, 0.3, 0);
                smooth = 0.12;
                shake = 0.01 + 0.02 * u;
            }
            case 1, 2 -> {                                        // BLUE / RED: samne theke static shot
                u = Math.min(1.0, phaseTick / 30.0);
                camT = body.add(h.scale(lerp(u, 9.0, 8.0))).add(0, 0.2, 0);
                lookT = body.add(0, 0.2, 0);
                smooth = 0.08;
                shake = phase == 1 ? 0.03 + 0.03 * u : 0.05 + 0.03 * u;
            }
            case 3 -> {                                           // MERGE: orb majhkhane mile jay, character pichone
                u = Math.min(1.0, phaseTick / 40.0);
                V3 center = eye.add(aim.scale(3.0));
                camT = body.add(h.scale(lerp(u, 8.0, 6.0))).add(0, 0.4, 0);
                lookT = body.lerp(center, 0.45);                  // character + orb duitai frame e
                smooth = 0.12;
                shake = 0.06 + 0.10 * u;
            }
            case 4 -> {                                           // PURPLE: mukh/hat close-up, tarpor pase theke
                V3 hand = feet.add(0, 1.35, 0).add(side.scale(0.4)).add(aim.scale(0.9));
                V3 orb = eye.add(aim.scale(3.0));
                if (phaseTick < 12) {
                    camT = feet.add(0, 1.6, 0).add(h.scale(3.4)).add(side.scale(0.5));
                    lookT = feet.add(0, 1.4, 0).add(aim.scale(0.6));
                } else {
                    double d = lerp(Math.min(1.0, (phaseTick - 12) / 18.0), 5.5, 3.5);
                    camT = hand.add(side.scale(d)).add(aim.scale(-0.6)).add(0, 0.25, 0);
                    lookT = hand.lerp(orb, 0.55);
                }
                smooth = 0.2;
                shake = 0.10 + 0.12 * Math.min(1.0, phaseTick / 30.0);
            }
            case 5 -> {                                           // FLIGHT: projectile follow
                camT = anchor.sub(aim.scale(10)).add(side.scale(5)).add(0, 2.5, 0);
                lookT = anchor.add(aim.scale(6));
                smooth = 0.35;
                shake = 0.15;
            }
            default -> {                                          // IMPACT: ucho theke wide shot
                double dist = Math.min(30 + wave * 0.6, 80);
                double up = Math.min(18 + wave * 0.5, 70);
                camT = anchor.add(side.scale(dist)).sub(h.scale(8)).add(0, up, 0);
                lookT = anchor.add(0, 3, 0);
                smooth = 0.07;
                shake = Math.max(0.0, 1.0 - phaseTick / 80.0) * 0.9;
            }
        }

        boolean first = pos == null;
        if (first) {
            pos = camT;
            look = lookT;
        } else {
            pos = pos.lerp(camT, smooth);
            look = look.lerp(lookT, smooth);
        }

        V3 p = pos;
        if (shake > 0) {
            p = p.add((RNG.nextDouble() - 0.5) * shake, (RNG.nextDouble() - 0.5) * shake, (RNG.nextDouble() - 0.5) * shake);
        }
        V3 d = look.sub(p);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, horiz));
        if (shake > 0) {
            yaw += (float) ((RNG.nextDouble() - 0.5) * shake * 4);
            pitch += (float) ((RNG.nextDouble() - 0.5) * shake * 4);
        }
        if (haveFrame) {                                          // 360 er lafh theke bachao
            float diff = ((yaw - cYaw) % 360f + 540f) % 360f - 180f;
            yaw = cYaw + diff;
        }

        // prev <- current, current <- notun
        if (!haveFrame) {
            px = p.x; py = p.y; pz = p.z; pYaw = yaw; pPitch = pitch;
        } else {
            px = cx; py = cy; pz = cz; pYaw = cYaw; pPitch = cPitch;
        }
        cx = p.x; cy = p.y; cz = p.z; cYaw = yaw; cPitch = pitch;
        tickNanos = System.nanoTime();
        haveFrame = true;
    }

    /** Ei frame er camera: tick er moddhe smooth interpolate kora. CameraMixin eta use kore. */
    public static Frame frame() {
        double t = Math.max(0.0, Math.min(1.0, (System.nanoTime() - tickNanos) / 50_000_000.0));
        double x = px + (cx - px) * t;
        double y = py + (cy - py) * t;
        double z = pz + (cz - pz) * t;
        float yaw = (float) (pYaw + (cYaw - pYaw) * t);
        float pitch = (float) (pPitch + (cPitch - pPitch) * t);

        // vanilla third-person camera setar por VANILLA_ZOOM block pichone soriye dey, tai ager theke samne rakhi
        double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
        double fx = -Math.sin(yr) * Math.cos(pr), fy = -Math.sin(pr), fz = Math.cos(yr) * Math.cos(pr);
        return new Frame(x + fx * VANILLA_ZOOM, y + fy * VANILLA_ZOOM, z + fz * VANILLA_ZOOM, yaw, pitch);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }
}
