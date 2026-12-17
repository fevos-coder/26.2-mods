package com.hollowpower.client;

import com.hollowpower.StatePayload;
import com.hollowpower.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Input;

import java.util.Random;

/**
 * Auto cinematic camera. Ekta chhoto invisible "camera entity" (Marker) banai ar game er camera setake follow kore.
 *  0 LIFT   : niche theke low-angle, uthche
 *  1,2 BLUE/RED : samne theke static shot (video r moto), dui pase dui orb
 *  3 MERGE  : samne theke, duita orb majhkhane mile purple
 *  4 PURPLE : mukh/hat close-up, tarpor pase theke hat + orb
 *  5 FLIGHT : projectile er pichone theke follow
 *  6 IMPACT : ucho theke wide shot, wave barle camera dure + upore soriye jay
 */
public final class CinematicCamera {
    private static final Random RNG = new Random();

    private static boolean active = false;
    private static boolean skipped = false;
    private static Marker cam;
    private static ClientInput savedInput;

    private static int phase, phaseTick;
    private static V3 anchor = V3.ZERO;
    private static V3 aim = new V3(0, 0, 1);
    private static float wave;

    private static V3 pos, look;
    private static float lastYaw;

    private CinematicCamera() {}

    public static boolean isActive() { return active; }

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

    private static void start(Minecraft mc) {
        active = true;
        pos = null;
        look = null;
        cam = new Marker(EntityType.MARKER, mc.level);
        savedInput = mc.player.input;
        mc.player.input = dummyInput();                           // WASD / jump lock
        mc.setCameraEntity(cam);
    }

    public static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        pos = null;
        look = null;
        cam = null;
        if (mc.player != null) {
            if (savedInput != null) mc.player.input = savedInput;
            mc.setCameraEntity(mc.player);
        }
        savedInput = null;
    }

    /** Player H chepe camera skip korte chaile. */
    public static void skip(Minecraft mc) {
        skipped = true;
        stop(mc);
    }

    public static void tick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null || mc.level == null || cam == null) { stop(mc); return; }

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
                camT = body.add(h.scale(lerp(u, 9.5, 8.5))).add(0, 0.1, 0);
                lookT = body.add(0, 0.1, 0);
                smooth = 0.08;
                shake = phase == 1 ? 0.03 + 0.03 * u : 0.05 + 0.03 * u;
            }
            case 3 -> {                                           // MERGE: orb duita majhkhane mile jay
                u = Math.min(1.0, phaseTick / 40.0);
                V3 center = eye.add(aim.scale(3.0));
                camT = body.add(h.scale(lerp(u, 8.5, 6.0))).add(0, 0.2, 0);
                lookT = center;
                smooth = 0.12;
                shake = 0.06 + 0.10 * u;
            }
            case 4 -> {                                           // PURPLE: mukh/hat close-up, tarpor pase theke
                V3 hand = feet.add(0, 1.35, 0).add(side.scale(0.4)).add(aim.scale(0.9));
                V3 orb = eye.add(aim.scale(3.0));
                if (phaseTick < 12) {
                    camT = feet.add(0, 1.55, 0).add(h.scale(3.2)).add(side.scale(0.4));
                    lookT = feet.add(0, 1.45, 0).add(aim.scale(0.6));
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
                double dist = Math.min(35 + wave * 0.5, 95);
                double up = Math.min(22 + wave * 0.55, 100);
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
        if (!first) {                                             // 360 er lafh theke bachao
            float diff = ((yaw - lastYaw) % 360f + 540f) % 360f - 180f;
            yaw = lastYaw + diff;
        }
        lastYaw = yaw;

        if (first) {
            cam.setPos(p.x, p.y, p.z);
            cam.setYRot(yaw);
            cam.setXRot(pitch);
        }
        // smooth frame interpolation er jonno agher position "old" e rakhi
        cam.xo = cam.getX();
        cam.yo = cam.getY();
        cam.zo = cam.getZ();
        cam.yRotO = cam.getYRot();
        cam.xRotO = cam.getXRot();
        cam.setPos(p.x, p.y, p.z);
        cam.setYRot(yaw);
        cam.setXRot(pitch);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }
}
