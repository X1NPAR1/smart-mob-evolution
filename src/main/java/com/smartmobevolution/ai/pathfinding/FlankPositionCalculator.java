package com.smartmobevolution.ai.pathfinding;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Spatial helper that computes flanking positions around a target. Pure geometry plus a
 * small bounded walkability search — no pathfinding, no allocation beyond a couple of
 * {@link Vec3d}s — so it comfortably fits the per-invocation tick budget.
 */
public final class FlankPositionCalculator {

    /** Maximum vertical search (in blocks) when snapping a flank point to solid footing. */
    private static final int MAX_Y_SEARCH = 2;

    private FlankPositionCalculator() {
    }

    /**
     * Returns a single flank position offset perpendicular to the attacker→target axis. The
     * {@code side} parameter (+1 / -1) selects which flank.
     */
    public static Vec3d flankPosition(Entity attacker, LivingEntity target, float radius, int side) {
        Vec3d toTarget = target.getPos().subtract(attacker.getPos());
        if (toTarget.lengthSquared() < 1.0E-4) {
            return target.getPos();
        }
        Vec3d dir = toTarget.normalize();
        Vec3d perpendicular = new Vec3d(-dir.z, 0.0, dir.x).multiply(side);
        Vec3d raw = target.getPos().add(perpendicular.multiply(radius));
        return snapToWalkable(target.getWorld(), raw);
    }

    /** Pair of opposing flank positions for a coordinated two-mob split. */
    public static Vec3d[] flankPair(Entity attacker, LivingEntity target, float radius) {
        return new Vec3d[]{
                flankPosition(attacker, target, radius, 1),
                flankPosition(attacker, target, radius, -1)
        };
    }

    /** Snaps a position to nearby solid footing, searching ±{@value #MAX_Y_SEARCH} blocks in Y. */
    private static Vec3d snapToWalkable(World world, Vec3d pos) {
        BlockPos base = BlockPos.ofFloored(pos);
        for (int dy = 0; dy <= MAX_Y_SEARCH; dy++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos candidate = base.up(dy * sign);
                if (isWalkable(world, candidate)) {
                    return new Vec3d(pos.x, candidate.getY(), pos.z);
                }
            }
        }
        return pos; // Fall back to the raw point; the goal validates reachability separately.
    }

    private static boolean isWalkable(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                && world.getBlockState(pos).isAir()
                && world.getBlockState(pos.up()).isAir();
    }
}
