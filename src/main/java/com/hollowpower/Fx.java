package com.hollowpower;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Particle + sound helper. Particle ar sound registry id (string) diye khoja hoy, tai kono naam na mille crash na kore, shudhu skip hoy.
 */
final class Fx {
    // dust colours: 0xRRGGBB
    static final ParticleOptions BLUE       = dust(0x2680FF, 1.7f);
    static final ParticleOptions BLUE_BIG   = dust(0x2680FF, 3.2f);
    static final ParticleOptions RED        = dust(0xFF0A0F, 1.7f);
    static final ParticleOptions RED_BIG    = dust(0xFF0A0F, 3.2f);
    static final ParticleOptions PURPLE     = dust(0x9E1AFF, 1.7f);
    static final ParticleOptions PURPLE_BIG = dust(0x9E1AFF, 3.2f);
    static final ParticleOptions VOID       = dust(0x140024, 3.5f);

    private static final Map<String, ParticleOptions> SIMPLE = new HashMap<>();
    private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();
    private static ParticleOptions debris;

    private Fx() {}

    private static ParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(rgb, size);
    }

    /** vanilla simple particle (jemon "poof", "end_rod") registry id diye. */
    static ParticleOptions simple(String id) {
        return SIMPLE.computeIfAbsent(id, k -> {
            Object t = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", k));
            return t instanceof ParticleOptions o ? o : null;
        });
    }

    /** Pathor er tukro (stone) debris particle. */
    @SuppressWarnings("unchecked")
    static ParticleOptions debris() {
        if (debris == null) {
            Object t = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", "block"));
            if (t instanceof ParticleType<?> pt) {
                debris = new BlockParticleOption((ParticleType<BlockParticleOption>) pt, Blocks.STONE.defaultBlockState());
            }
        }
        return debris;
    }

    static void spawn(ServerLevel w, ParticleOptions p, double x, double y, double z,
                      int count, double dx, double dy, double dz, double speed) {
        if (p == null) return;
        ClientboundLevelParticlesPacket pkt = new ClientboundLevelParticlesPacket(
                p, true, true, x, y, z, (float) dx, (float) dy, (float) dz, (float) speed, count);
        for (ServerPlayer pl : w.getServer().getPlayerList().getPlayers()) {
            if (pl.level() == w && pl.distanceToSqr(x, y, z) < 350.0 * 350.0) {
                pl.connection.send(pkt);
            }
        }
    }

    static void spawn(ServerLevel w, ParticleOptions p, V3 c, int count, double spread, double speed) {
        spawn(w, p, c.x, c.y, c.z, count, spread, spread, spread, speed);
    }

    static void spawn(ServerLevel w, String id, double x, double y, double z,
                      int count, double dx, double dy, double dz, double speed) {
        spawn(w, simple(id), x, y, z, count, dx, dy, dz, speed);
    }

    static void spawn(ServerLevel w, String id, V3 c, int count, double spread, double speed) {
        spawn(w, simple(id), c, count, spread, speed);
    }

    /** Ekta "orb" (gol power ball) = duita dust cloud. */
    static void orb(ServerLevel w, V3 c, double r, ParticleOptions small, ParticleOptions big) {
        spawn(w, big, c, 4 + (int) (r * 8), r * 0.25, 0);
        spawn(w, small, c, 8 + (int) (r * 22), r * 0.5, 0);
    }

    /** Sound registry id diye, jemon "entity.generic.explode". */
    static void sound(ServerLevel w, V3 c, String id, float volume, float pitch) {
        SoundEvent s = SOUNDS.computeIfAbsent(id,
                k -> BuiltInRegistries.SOUND_EVENT.getValue(Identifier.fromNamespaceAndPath("minecraft", k)));
        if (s != null) {
            w.playSound(null, c.x, c.y, c.z, s, SoundSource.PLAYERS, volume, pitch);
        }
    }
}
