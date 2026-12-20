package com.hollowpower;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Ekta player er "H" use er puro timeline (Gojo er Hollow Purple video dekhe):
 * LIFT (uthe jay) -> BLUE (bam pase blue) -> RED (pichone theke red, dan pase ashe)
 * -> MERGE (dui hat chest e, duita mile purple) -> PURPLE (hat tola, hat e jholok)
 * -> FLIGHT -> IMPACT (200 block destroy)
 */
final class Ability {
    static final int LIFT = 0, BLUE = 1, RED = 2, MERGE = 3, PURPLE = 4, FLIGHT = 5, IMPACT = 6;

    private static final double ORB_SIDE = 2.8;      // body theke orb er doorotto (pase)
    private static final double EYE = 1.62;          // chokh er uchchota

    private final UUID owner;
    private final ServerLevel world;
    private final V3 aim;     // H chapar somoy je dike takiye chile
    private final V3 fwd;     // horizontal samne
    private final V3 right;   // horizontal dan
    private final V3 up2;     // aim er lombo
    private final RandomSource rng;

    int phase = LIFT;
    private int phaseTick = 0;
    private int pose = 0;
    private V3 proj = V3.ZERO;
    private V3 impact = V3.ZERO;
    private double traveled = 0;
    private Shockwave wave;
    private boolean released = false;

    Ability(ServerPlayer p) {
        this.owner = p.getUUID();
        this.world = (ServerLevel) p.level();
        this.rng = world.getRandom();
        double yr = Math.toRadians(p.getYRot());
        double pr = Math.toRadians(p.getXRot());
        this.aim = new V3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr)).normalized();
        this.fwd = new V3(-Math.sin(yr), 0, Math.cos(yr));
        this.right = new V3(-Math.cos(yr), 0, -Math.sin(yr));
        this.up2 = aim.cross(right).normalized();

        p.setNoGravity(true);
        p.sendSystemMessage(Component.literal("\u00a7dHollow Power"), true);
        Fx.sound(world, feet(p), "block.beacon.activate", 4f, 0.6f);
        Fx.spawn(world, "poof", p.getX(), p.getY() + 0.1, p.getZ(), 80, 1.2, 0.1, 1.2, 0.15);
    }

    /** @return true hole ability shesh, manager remove korbe */
    boolean tick(MinecraftServer server) {
        ServerPlayer p = server.getPlayerList().getPlayer(owner);
        boolean valid = p != null && p.isAlive() && p.level() == world;

        if (phase != IMPACT && !valid) {          // morlo / dimension change / disconnect
            release(p);
            clearPose();
            if (p != null) sendState(p, false);
            return true;
        }
        switch (phase) {
            case LIFT -> lift(p);
            case BLUE -> blue(p);
            case RED -> red(p);
            case MERGE -> merge(p);
            case PURPLE -> purple(p);
            case FLIGHT -> flight(p);
            default -> {
                return impactStep(valid ? p : null);
            }
        }
        sendState(p, true);
        return false;
    }

    // ------------------------------------------------------------------ 0 LIFT
    private void lift(ServerPlayer p) {
        int t = phaseTick++;
        setPose(4);                                            // dui hat dui pase khola (Gojo pose)
        hold(p, t < 22 ? 0.12 : 0.0);                          // haoa te uthe jay, tarpor hover
        V3 body = body(p);
        if (t < 22) Fx.spawn(world, "poof", p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.9, 0.05, 0.9, 0.05);
        Fx.spawn(world, "end_rod", body, 3, 0.9, 0.02);
        Fx.spawn(world, "electric_spark", body, 3, 1.1, 0.3);
        if (t % 10 == 0) Fx.sound(world, body, "block.beacon.ambient", 3f, 0.6f + t * 0.01f);
        if (t >= HollowConfig.LIFT_TICKS) next(BLUE);
    }

    // ------------------------------------------------------------------ 1 BLUE
    private void blue(ServerPlayer p) {
        int t = phaseTick++;
        setPose(1);
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) HollowConfig.BLUE_TICKS);
        V3 b = bluePos(body(p));
        double r = 0.2 + 1.0 * u;
        Fx.orb(world, b, r, Fx.BLUE, Fx.BLUE_BIG);
        Fx.spawn(world, "soul_fire_flame", b, 4, 1.4, 0.05);
        Fx.spawn(world, "portal", b, 8, 1.8, 0.7);                       // charo dik theke tane
        spiral(b, 1.0 + 0.6 * (1 - u), t, Fx.BLUE, Fx.BLUE_BIG);
        if (t == 0) Fx.sound(world, b, "block.beacon.power_select", 4f, 1.4f);
        if (t % 8 == 0) Fx.sound(world, b, "block.beacon.ambient", 3f, 1.2f);
        if (t >= HollowConfig.BLUE_TICKS) next(RED);
    }

    // ------------------------------------------------------------------ 2 RED
    private void red(ServerPlayer p) {
        int t = phaseTick++;
        setPose(1);
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) HollowConfig.RED_TICKS);
        double e = u * u * (3 - 2 * u);
        V3 body = body(p);
        V3 b = bluePos(body);
        V3 rd = redPos(body, e);                                 // pichone theke ghure pase
        Fx.orb(world, b, 1.2, Fx.BLUE, Fx.BLUE_BIG);
        Fx.spawn(world, "soul_fire_flame", b, 3, 1.2, 0.05);

        double r = 0.2 + 1.0 * u;
        Fx.orb(world, rd, r, Fx.RED, Fx.RED_BIG);
        Fx.spawn(world, Fx.RED_BIG, rd.sub(fwd.scale(0.3)), 6, 0.6, 0);   // ghurar somoy lej
        Fx.spawn(world, "portal", rd, 8, 1.8, 0.7);
        spiral(rd, 1.0 + 0.6 * (1 - u), t, Fx.RED, Fx.RED_BIG);
        if (t == 0) {
            Fx.sound(world, rd, "entity.enderman.teleport", 4f, 0.5f);
            Fx.spawn(world, "electric_spark", rd, 24, 1.0, 0.5);
        }
        if (t % 8 == 0) Fx.sound(world, rd, "block.beacon.ambient", 3f, 0.7f);
        if (t >= HollowConfig.RED_TICKS) next(MERGE);
    }

    // ------------------------------------------------------------------ 3 MERGE
    private void merge(ServerPlayer p) {
        int t = phaseTick++;
        setPose(1);                                              // dui hat chest e jora (Gojo pose)
        hold(p, 0.0);
        int T = HollowConfig.MERGE_TICKS;
        double u = Math.min(1.0, t / (double) T);
        double e = u * u * (3 - 2 * u);

        V3 body = body(p);
        V3 center = eye(p).add(aim.scale(3.0));
        V3 bp = bluePos(body).lerp(center, e);
        V3 rp = redPos(body, 1.0).lerp(center, e);
        double r = 1.2;
        Fx.orb(world, bp, r, Fx.BLUE, Fx.BLUE_BIG);
        Fx.orb(world, rp, r, Fx.RED, Fx.RED_BIG);
        Fx.spawn(world, "soul_fire_flame", bp, 3, 1.0, 0.05);
        if (u > 0.8) {                                           // mishe purple hoye jay
            Fx.orb(world, center, 0.8 + 1.0 * u, Fx.PURPLE, Fx.PURPLE_BIG);
        }
        spiral(center, 2.4 - 1.6 * u, t, Fx.BLUE, Fx.RED);
        Fx.spawn(world, "electric_spark", center, 6, 1.2, 0.3);
        if (t % 6 == 0) Fx.sound(world, center, "entity.warden.sonic_charge", 2f, 0.8f + 0.5f * (float) u);

        if (t >= T) {
            Fx.sound(world, center, "block.beacon.activate", 5f, 1.6f);
            Fx.spawn(world, "flash", center, 2, 0.3, 0);
            next(PURPLE);
        }
    }

    // ------------------------------------------------------------------ 4 PURPLE
    private void purple(ServerPlayer p) {
        int t = phaseTick++;
        int T = HollowConfig.PURPLE_TICKS;
        boolean glint = t >= T - 12;
        setPose(glint ? 3 : 2);                                  // age hat mukher kache tola, tarpor samne extend
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) T);

        V3 center = eye(p).add(aim.scale(3.0));
        double r = 1.0 + 0.9 * u;
        Fx.orb(world, center, r, Fx.PURPLE, Fx.PURPLE_BIG);
        Fx.orb(world, center, r * 0.6, Fx.VOID, Fx.VOID);
        spiral(center, r + 0.8, t, Fx.RED, Fx.BLUE);             // lal + neel ghurche
        Fx.spawn(world, "electric_spark", center, 8, r, 0.3);
        if (t % 5 == 0) Fx.sound(world, center, "block.beacon.ambient", 4f, 0.5f + (float) u);

        if (glint) {                                             // hat er samne alor jholok + bijli
            V3 tip = handTip(p);
            V3 shoulder = feet(p).add(0, 1.4, 0).add(right.scale(0.35));
            int k = t - (T - 12);
            Fx.spawn(world, "end_rod", tip, 4 + k, 0.25, 0.06);
            Fx.spawn(world, Fx.PURPLE_BIG, tip, 6, 0.2, 0);
            Fx.spawn(world, "electric_spark", tip, 10, 0.3, 0.6);
            for (int i = 0; i < 8; i++) {                        // hat theke sharir porjonto bijli
                V3 pt = shoulder.lerp(tip, rng.nextDouble()).add(
                        (rng.nextDouble() - 0.5) * 0.5, (rng.nextDouble() - 0.5) * 0.5, (rng.nextDouble() - 0.5) * 0.5);
                Fx.spawn(world, "electric_spark", pt, 1, 0.05, 0.1);
            }
            if (k == 6 || k == 11) Fx.spawn(world, "flash", tip.add(aim.scale(0.4)), 1, 0, 0);
            if (k == 6) Fx.sound(world, tip, "entity.firework_rocket.twinkle", 5f, 1.5f);
        }
        if (t >= T) launch(center);
    }

    private void launch(V3 center) {
        phase = FLIGHT;
        phaseTick = 0;
        proj = center;
        Fx.sound(world, center, "entity.warden.sonic_boom", 8f, 0.7f);
        Fx.sound(world, center, "entity.generic.explode", 6f, 0.6f);
        Fx.spawn(world, "flash", center, 3, 0.3, 0);
        Fx.spawn(world, "explosion_emitter", center, 1, 0, 0);
    }

    // ------------------------------------------------------------------ 5 FLIGHT
    private void flight(ServerPlayer p) {
        phaseTick++;
        setPose(3);
        hold(p, 0.0);
        V3 from = proj;
        V3 to = from.add(aim.scale(HollowConfig.PROJECTILE_SPEED));

        // nijer ray-march: 0.5 block por por dekhi kono block ache kina
        int steps = (int) Math.ceil(HollowConfig.PROJECTILE_SPEED / 0.5);
        boolean blocked = false;
        V3 end = to;
        for (int i = 1; i <= steps; i++) {
            V3 s = from.lerp(to, i / (double) steps);
            BlockPos bp = BlockPos.containing(s.x, s.y, s.z);
            if (!Shockwave.loaded(world, bp.getX(), bp.getZ())) {
                blocked = true;
                end = from.lerp(to, (i - 1) / (double) steps);
                break;
            }
            BlockState st = world.getBlockState(bp);
            if (!st.isAir()) {
                blocked = true;
                end = from.lerp(to, (i - 1) / (double) steps);
                break;
            }
        }

        for (int i = 0; i < 4; i++) {                            // lej (trail)
            V3 c = from.lerp(end, i / 4.0);
            boolean red = (i & 1) == 0;
            Fx.orb(world, c, 1.2, red ? Fx.RED : Fx.BLUE, red ? Fx.RED_BIG : Fx.BLUE_BIG);
        }
        Fx.orb(world, end, 1.9, Fx.PURPLE, Fx.PURPLE_BIG);
        Fx.orb(world, end, 1.2, Fx.VOID, Fx.VOID);               // kalo core
        Fx.spawn(world, "electric_spark", end, 14, 1.4, 0.3);
        Fx.spawn(world, "end_rod", end, 4, 1.0, 0.1);
        if (phaseTick % 4 == 0) Fx.sound(world, end, "block.beacon.ambient", 6f, 0.5f);

        if (end.dist(feet(p)) > 8) Shockwave.carve(world, BlockPos.containing(end.x, end.y, end.z), 3);

        traveled += from.dist(end);
        proj = end;
        if (blocked || traveled >= HollowConfig.MAX_RANGE) explode(p);
    }

    // ------------------------------------------------------------------ 6 IMPACT
    private void explode(ServerPlayer p) {
        phase = IMPACT;
        phaseTick = 0;
        impact = proj;
        wave = new Shockwave(world, BlockPos.containing(impact.x, impact.y, impact.z));
        release(p);

        Fx.sound(world, impact, "entity.lightning_bolt.thunder", 40f, 0.5f);
        Fx.sound(world, impact, "entity.generic.explode", 40f, 0.4f);
        Fx.sound(world, impact, "entity.wither.death", 20f, 0.5f);
        for (int i = 0; i < 8; i++) {
            V3 o = impact.add((rng.nextDouble() - 0.5) * 10, rng.nextDouble() * 4, (rng.nextDouble() - 0.5) * 10);
            Fx.spawn(world, "explosion_emitter", o, 1, 0, 0);
        }
        Fx.spawn(world, "flash", impact, 12, 5, 0);
        Fx.spawn(world, "sonic_boom", impact, 1, 0, 0);
        Fx.spawn(world, Fx.VOID, impact, 500, 6, 0);
        Fx.spawn(world, Fx.PURPLE_BIG, impact, 300, 7, 0);
        Fx.spawn(world, Fx.RED_BIG, impact, 200, 7, 0);
        Fx.spawn(world, Fx.BLUE_BIG, impact, 200, 7, 0);
        Fx.spawn(world, "explosion", impact, 300, 10, 0);
    }

    private boolean impactStep(ServerPlayer p) {
        int t = phaseTick++;
        if (p != null) p.fallDistance = 0;                       // caster er fall damage nai
        wave.step();
        double r = wave.radius();
        boolean done = wave.done();

        for (int i = 0; i < 10; i++) {                           // wave er samner ring
            double a = rng.nextDouble() * Math.PI * 2;
            double px = impact.x + Math.cos(a) * r;
            double pz = impact.z + Math.sin(a) * r;
            double py = impact.y + rng.nextDouble() * 8 - 2;
            var fx = i % 3 == 0 ? Fx.RED_BIG : (i % 3 == 1 ? Fx.PURPLE_BIG : Fx.VOID);
            Fx.spawn(world, fx, px, py, pz, 10, 2.5, 3.0, 2.5, 0);
            if (i % 2 == 0) Fx.spawn(world, "explosion", px, py, pz, 1, 0.5, 0.5, 0.5, 0);
            if (i % 3 == 0) Fx.spawn(world, Fx.debris(), px, py, pz, 14, 1.5, 1.0, 1.5, 0.9);
            if (i % 4 == 0) Fx.spawn(world, "electric_spark", px, py, pz, 8, 2, 3, 2, 0.4);
        }
        for (int k = 0; k < 5; k++) {                            // majhkhane akashe uthe jawa pillar
            double y = impact.y + rng.nextDouble() * 90;
            Fx.spawn(world, k % 2 == 0 ? Fx.PURPLE_BIG : Fx.RED_BIG, impact.x, y, impact.z, 8, 2.5, 4.0, 2.5, 0);
        }
        if (t % 8 == 0) {
            double a = rng.nextDouble() * Math.PI * 2;
            V3 at = new V3(impact.x + Math.cos(a) * r, impact.y, impact.z + Math.sin(a) * r);
            Fx.sound(world, at, "entity.generic.explode", 8f, 0.5f);
        }
        if (t % 3 == 0) purge(r);
        if (t == 40 || done) clearPose();
        if (done) purge(HollowConfig.RADIUS);

        if (p != null) sendState(p, t < HollowConfig.CAMERA_IMPACT_TICKS && !done);
        return done;
    }

    /** Wave jotodur gese tar bhitore thaka sob entity (caster bade) mere fele. */
    private void purge(double r) {
        double R = HollowConfig.RADIUS;
        AABB box = new AABB(impact.x - r, world.getMinY(), impact.z - r, impact.x + r, world.getMaxY(), impact.z + r);
        List<Entity> list = world.getEntities((Entity) null, box);
        for (Entity e : list) {
            if (e.getUUID().equals(owner)) continue;
            double dx = e.getX() - impact.x, dz = e.getZ() - impact.z;
            if (dx * dx + dz * dz > r * r) continue;
            if (e.distanceToSqr(impact.x, impact.y, impact.z) > R * R) continue;
            if (e instanceof Player pl) {
                if (pl.isSpectator() || pl.isCreative()) continue;
                pl.hurtServer(world, world.damageSources().generic(), 1.0E8f);
            } else if (e instanceof LivingEntity le) {
                le.hurtServer(world, world.damageSources().generic(), 1.0E8f);
            } else {
                e.discard();
            }
        }
    }

    // ------------------------------------------------------------------ helpers
    private void next(int newPhase) {
        phase = newPhase;
        phaseTick = 0;
    }

    private static V3 feet(ServerPlayer p) {
        return new V3(p.getX(), p.getY(), p.getZ());
    }

    private V3 body(ServerPlayer p) {
        return feet(p).add(0, 1.4, 0);
    }

    private V3 eye(ServerPlayer p) {
        return feet(p).add(0, EYE, 0);
    }

    /** Blue orb: character er bam pase. */
    private V3 bluePos(V3 body) {
        return body.add(right.scale(-ORB_SIDE)).add(fwd.scale(0.8));
    }

    /** Red orb: u=0 e pichone, u=1 e dan pase. Majhe ghure ashe. */
    private V3 redPos(V3 body, double u) {
        double a = Math.PI - (Math.PI / 2) * u;
        V3 dir = fwd.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
        return body.add(dir.scale(ORB_SIDE)).add(fwd.scale(0.8 * u));
    }

    /** Dan hater agha (approximate). */
    private V3 handTip(ServerPlayer p) {
        return feet(p).add(0, 1.35, 0).add(right.scale(0.4)).add(aim.scale(0.9));
    }

    private void spiral(V3 c, double radius, int t, net.minecraft.core.particles.ParticleOptions a,
                        net.minecraft.core.particles.ParticleOptions b) {
        for (int i = 0; i < 8; i++) {
            double ang = t * 0.5 + i * Math.PI / 4;
            V3 pt = c.add(right.scale(Math.cos(ang) * radius)).add(up2.scale(Math.sin(ang) * radius));
            Fx.spawn(world, (i & 1) == 0 ? a : b, pt, 1, 0, 0);
        }
    }

    private void hold(ServerPlayer p, double vy) {
        p.setDeltaMovement(new Vec3(0, vy, 0));
        p.hurtMarked = true;
        p.fallDistance = 0;
    }

    void release(ServerPlayer p) {
        if (released) return;
        released = true;
        if (p == null) return;
        p.setNoGravity(false);
        p.fallDistance = 0;
    }

    /** Character er hat er pose sobar client e pathay (jate onno player rao dekhte pay). */
    private void setPose(int id) {
        if (id == pose) return;
        pose = id;
        for (ServerPlayer pl : world.getServer().getPlayerList().getPlayers()) {
            if (pl.level() != world) continue;
            try {
                ServerPlayNetworking.send(pl, new PosePayload(owner, id));
            } catch (Exception ignored) {
                // player disconnect hocche, ignore
            }
        }
    }

    void clearPose() {
        setPose(0);
    }

    /** Client er camera ke state pathay. */
    private void sendState(ServerPlayer p, boolean cinematic) {
        V3 a = phase == IMPACT ? impact : proj;
        ServerPlayNetworking.send(p, new StatePayload(phase, phaseTick, a.x, a.y, a.z,
                (float) aim.x, (float) aim.y, (float) aim.z,
                wave == null ? 0f : (float) wave.radius(), cinematic));
    }
}
