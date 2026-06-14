package com.smartmobevolution.observer;

import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Infers retreat / kiting behaviour by sampling, for each player in combat, the distance to the
 * nearest hostile mob and comparing it to the previous sample. A consistently increasing
 * distance while mobs are nearby is recorded as a retreat with the current engagement distance.
 *
 * <p>Sampled at 1 Hz with a bounded nearby-entity query, so the cost is negligible.
 */
public final class MovementObserver {

    private static final long SAMPLE_INTERVAL = 20L;
    private static final double SCAN_RADIUS = 16.0;
    private static final double RETREAT_DELTA = 1.0;

    private final ObserverService observerService;
    private final Map<UUID, Float> lastNearestDistance = new HashMap<>();

    public MovementObserver(ObserverService observerService) {
        this.observerService = observerService;
    }

    public void tick(MinecraftServer server, long time) {
        if (time % SAMPLE_INTERVAL != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            Box box = player.getBoundingBox().expand(SCAN_RADIUS);
            List<HostileEntity> mobs = player.getWorld().getEntitiesByClass(HostileEntity.class, box, e -> e.isAlive());
            if (mobs.isEmpty()) {
                lastNearestDistance.remove(id);
                continue;
            }

            float nearest = Float.MAX_VALUE;
            for (HostileEntity mob : mobs) {
                nearest = Math.min(nearest, (float) Math.sqrt(player.squaredDistanceTo(mob)));
            }

            Float previous = lastNearestDistance.get(id);
            boolean retreated = previous != null && nearest > previous + RETREAT_DELTA;
            observerService.submit(ObservedEvent.retreat(id, retreated, nearest));
            lastNearestDistance.put(id, nearest);
        }
    }
}
