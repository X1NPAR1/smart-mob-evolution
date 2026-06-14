package com.smartmobevolution.ai.pathfinding;

import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Augments vanilla navigation without replacing it. Evolved goals ask for a preferred
 * (flanking / cover) destination; if no valid path to it exists, the mob transparently falls
 * back to a plain path toward the target, exactly as a vanilla mob would. Path augmentation is
 * therefore always additive and never blocks or breaks vanilla movement (spec §7.9).
 */
public final class EvolvedPathfinder {

    private EvolvedPathfinder() {
    }

    /**
     * Attempts to move the mob to {@code preferred}; returns {@code true} if a path was found and
     * started. Does nothing and returns {@code false} when the destination is unreachable.
     */
    public static boolean navigate(MobEntity mob, Vec3d preferred, double speed) {
        EntityNavigation navigation = mob.getNavigation();
        Path path = navigation.findPathTo(preferred.x, preferred.y, preferred.z, 0);
        return path != null && navigation.startMovingAlong(path, speed);
    }

    /**
     * Moves to {@code preferred} if reachable, otherwise to {@code fallback}. The fallback is the
     * vanilla-equivalent destination (typically the target's position), guaranteeing the mob
     * always keeps moving sensibly even when the evolved position cannot be pathed.
     */
    public static void navigateWithFallback(MobEntity mob, Vec3d preferred, Vec3d fallback, double speed) {
        if (!navigate(mob, preferred, speed)) {
            mob.getNavigation().startMovingTo(fallback.x, fallback.y, fallback.z, speed);
        }
    }
}
