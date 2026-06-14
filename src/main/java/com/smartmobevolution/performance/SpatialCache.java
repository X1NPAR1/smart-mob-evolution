package com.smartmobevolution.performance;

import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunk-resolution spatial index of where players are and how many hostile mobs share their
 * chunks. Rebuilt incrementally on a staggered cadence rather than per-tick, giving other
 * systems a cheap O(1) lookup of local hostile density without repeated world scans.
 */
public final class SpatialCache {

    private static final long REFRESH_INTERVAL = 5L;

    /** Per-chunk hostile mob counts in chunks that currently contain at least one player. */
    private final Map<ChunkPos, Integer> hostilePerChunk = new ConcurrentHashMap<>();

    public void tick(MinecraftServer server, long time) {
        if (time % REFRESH_INTERVAL != 0) {
            return;
        }
        Map<ChunkPos, Integer> snapshot = new HashMap<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ChunkPos chunk = player.getChunkPos();
            if (snapshot.containsKey(chunk)) {
                continue; // Already counted this populated chunk.
            }
            ServerWorld world = (ServerWorld) player.getWorld();
            int hostiles = world.getEntitiesByClass(HostileEntity.class,
                    player.getBoundingBox().expand(16.0), e -> e.isAlive()).size();
            snapshot.put(chunk, hostiles);
        }
        hostilePerChunk.clear();
        hostilePerChunk.putAll(snapshot);
    }

    /** Approximate count of hostile mobs near the given chunk; 0 if not tracked. */
    public int hostileCount(ChunkPos chunk) {
        return hostilePerChunk.getOrDefault(chunk, 0);
    }

    public int trackedChunks() {
        return hostilePerChunk.size();
    }
}
