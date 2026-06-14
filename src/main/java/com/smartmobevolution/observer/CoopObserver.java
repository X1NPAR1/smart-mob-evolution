package com.smartmobevolution.observer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks multi-player dynamics for fair pressure distribution: how large each player's nearby
 * group is, whether a player is isolated, and how much recent mob pressure each player has
 * absorbed. The {@link com.smartmobevolution.analytics.ThreatAssessor} consults this to avoid
 * single-player pile-ons.
 *
 * <p>Group computation runs on the server thread; pressure is recorded from the damage mixin
 * (also server thread) so a plain map suffices, but a concurrent map is used defensively.
 */
public final class CoopObserver {

    /** Players within this distance form a group for AI purposes. */
    private static final double GROUP_RADIUS_SQ = 1024.0; // 32 blocks
    private static final long SAMPLE_INTERVAL = 20L;
    /** Per-sample multiplicative decay applied to accumulated pressure. */
    private static final float PRESSURE_DECAY = 0.9f;

    private final Map<UUID, Integer> groupSize = new ConcurrentHashMap<>();
    private final Map<UUID, Float> pressure = new ConcurrentHashMap<>();
    private volatile int onlinePlayers;

    public void tick(MinecraftServer server, long time) {
        if (time % SAMPLE_INTERVAL != 0) {
            return;
        }
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        onlinePlayers = players.size();

        Map<UUID, Integer> sizes = new HashMap<>();
        for (ServerPlayerEntity a : players) {
            int count = 1;
            for (ServerPlayerEntity b : players) {
                if (a != b && a.getWorld() == b.getWorld() && a.squaredDistanceTo(b) <= GROUP_RADIUS_SQ) {
                    count++;
                }
            }
            sizes.put(a.getUuid(), count);
        }
        groupSize.clear();
        groupSize.putAll(sizes);

        // Decay pressure so it reflects only recent attention.
        pressure.replaceAll((id, value) -> value * PRESSURE_DECAY);
    }

    /** Records that a player just absorbed mob pressure (a mob hit them). */
    public void recordPressure(UUID playerId) {
        pressure.merge(playerId, 1.0f, Float::sum);
    }

    public int groupSize(UUID playerId) {
        return groupSize.getOrDefault(playerId, 1);
    }

    public boolean isIsolated(UUID playerId) {
        return onlinePlayers > 1 && groupSize(playerId) <= 1;
    }

    public float pressure(UUID playerId) {
        return pressure.getOrDefault(playerId, 0.0f);
    }

    public int onlinePlayers() {
        return onlinePlayers;
    }
}
