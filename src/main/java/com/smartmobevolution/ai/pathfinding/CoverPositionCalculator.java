package com.smartmobevolution.ai.pathfinding;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

/**
 * Finds a nearby standing position that places a solid block between the mob and its target,
 * breaking the target's line of sight. Used by the ranged-counter cover-seeking behaviour.
 *
 * <p>The search is a bounded ring sample around the mob (no pathfinding, no recursion) so it
 * stays comfortably inside the per-invocation tick budget.
 */
public final class CoverPositionCalculator {

    /** Candidate directions sampled around the mob (8-way), in radians. */
    private static final int SAMPLES = 8;
    /** How far from the mob to consider standing for cover. */
    private static final double SAMPLE_RADIUS = 4.0;

    private CoverPositionCalculator() {
    }

    /**
     * Returns the best cover position, or {@code null} if none breaks line of sight. A position
     * qualifies when a solid block sits on the segment between that position and the target at
     * roughly eye height.
     */
    @Nullable
    public static Vec3d findCover(MobEntity mob, LivingEntity target) {
        World world = mob.getWorld();
        Vec3d targetEye = target.getEyePos();
        Vec3d best = null;
        double bestScore = Double.MAX_VALUE;

        for (int i = 0; i < SAMPLES; i++) {
            double angle = (Math.PI * 2.0 / SAMPLES) * i;
            double x = mob.getX() + Math.cos(angle) * SAMPLE_RADIUS;
            double z = mob.getZ() + Math.sin(angle) * SAMPLE_RADIUS;
            BlockPos foot = findFooting(world, x, mob.getY(), z);
            if (foot == null) {
                continue;
            }
            Vec3d standEye = new Vec3d(foot.getX() + 0.5, foot.getY() + mob.getStandingEyeHeight(), foot.getZ() + 0.5);
            if (!lineOfSightClear(world, standEye, targetEye)) {
                // Cover candidate: prefer the closest qualifying spot to minimise travel.
                double score = standEye.squaredDistanceTo(mob.getPos());
                if (score < bestScore) {
                    bestScore = score;
                    best = new Vec3d(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5);
                }
            }
        }
        return best;
    }

    @Nullable
    private static BlockPos findFooting(World world, double x, double y, double z) {
        BlockPos base = BlockPos.ofFloored(x, y, z);
        for (int dy = 0; dy <= 2; dy++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos candidate = base.up(dy * sign);
                if (world.getBlockState(candidate.down()).isSolidBlock(world, candidate.down())
                        && world.getBlockState(candidate).isAir()
                        && world.getBlockState(candidate.up()).isAir()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    /** Coarse line-of-sight check by stepping along the segment and testing for solid blocks. */
    private static boolean lineOfSightClear(World world, Vec3d from, Vec3d to) {
        Vec3d delta = to.subtract(from);
        double distance = delta.length();
        int steps = (int) Math.ceil(distance);
        if (steps == 0) {
            return true;
        }
        Vec3d step = delta.multiply(1.0 / steps);
        Vec3d cursor = from;
        for (int i = 0; i < steps; i++) {
            cursor = cursor.add(step);
            BlockPos pos = BlockPos.ofFloored(cursor);
            if (world.getBlockState(pos).isSolidBlock(world, pos)) {
                return false;
            }
        }
        return true;
    }
}
