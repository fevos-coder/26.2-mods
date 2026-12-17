package com.hollowpower;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

final class AbilityManager {
    private static final Map<UUID, Ability> ACTIVE = new HashMap<>();

    private AbilityManager() {}

    static void start(ServerPlayer p) {
        if (ACTIVE.containsKey(p.getUUID()) || !p.isAlive() || p.isSpectator()) return;
        ACTIVE.put(p.getUUID(), new Ability(p));
    }

    static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Ability> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            if (it.next().tick(server)) it.remove();
        }
    }

    static void onDisconnect(ServerPlayer p) {
        Ability a = ACTIVE.get(p.getUUID());
        if (a == null) return;
        a.release(p);                       // NoGravity player data te save hoye na thake
        a.clearPose();
        if (a.phase != Ability.IMPACT) ACTIVE.remove(p.getUUID());
    }
}
