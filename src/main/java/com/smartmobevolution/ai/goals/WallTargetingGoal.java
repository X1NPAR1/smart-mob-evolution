package com.smartmobevolution.ai.goals;

import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;

import java.util.EnumSet;

/**
 * Base-siege pressure. When the mob has a target it cannot directly reach (a wall or barrier
 * between them) it stops wandering away and instead orbits/presses the perimeter, repeatedly
 * pathing to the closest reachable point toward the target. This is the emergent "they're
 * coming for my walls" behaviour without any block-breaking beyond vanilla mob capability.
 *
 * <p>Only ever active when the player has a detected base perimeter (the engine zeroes this
 * goal's weight otherwise). Counter: light and reinforce perimeter gaps; add a second wall.
 */
public final class WallTargetingGoal extends SMEGoal {

    private static final int RECOMPUTE_INTERVAL = 30;
    private static final double SIEGE_RANGE_SQ = 1024.0; // within 32 blocks of the target

    private int recomputeCooldown;

    public WallTargetingGoal(MobEntity mob) {
        super(mob, GoalType.WALL_TARGETING);
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    protected boolean checkSpecificConditions() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return false;
        }
        // Engage siege behaviour only when the target is in range but not directly visible —
        // i.e. there is something (a wall) between the mob and the player.
        double distSq = mob.squaredDistanceTo(target);
        return distSq <= SIEGE_RANGE_SQ && !mob.canSee(target);
    }

    @Override
    public void start() {
        recomputeCooldown = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        if (--recomputeCooldown > 0) {
            return;
        }
        recomputeCooldown = RECOMPUTE_INTERVAL;

        // Persistently press toward the target's footprint; vanilla navigation will route the
        // mob to the nearest reachable perimeter point rather than letting it wander off.
        BlockPos targetPos = target.getBlockPos();
        mob.getNavigation().startMovingTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 1.0);
    }
}
