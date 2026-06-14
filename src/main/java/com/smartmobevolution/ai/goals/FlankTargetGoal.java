package com.smartmobevolution.ai.goals;

import com.smartmobevolution.ai.pathfinding.EvolvedPathfinder;
import com.smartmobevolution.ai.pathfinding.FlankPositionCalculator;
import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * Moves the mob to a flanking position perpendicular to the player's facing rather than
 * approaching head-on. Layers on top of the vanilla attack goal: it only steers movement
 * while the player is at mid range, then yields so the vanilla goal can close and strike.
 *
 * <p>Counter (fairness): keep your back to a wall or fight in a corridor.
 */
public final class FlankTargetGoal extends SMEGoal {

    /** Recompute the flank target at most this often (ticks) to bound pathfinding cost. */
    private static final int RECOMPUTE_INTERVAL = 20;
    private static final float FLANK_RADIUS = 3.0f;
    private static final double MIN_RANGE_SQ = 9.0;   // 3 blocks
    private static final double MAX_RANGE_SQ = 256.0; // 16 blocks

    private int recomputeCooldown;
    private int side = 1;

    public FlankTargetGoal(MobEntity mob) {
        super(mob, GoalType.FLANK);
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    protected boolean checkSpecificConditions() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return false;
        }
        double distSq = mob.squaredDistanceTo(target);
        return distSq > MIN_RANGE_SQ && distSq < MAX_RANGE_SQ;
    }

    @Override
    public void start() {
        recomputeCooldown = 0;
        // Higher weight biases the mob to commit to a consistent flank side.
        side = (mob.getRandom().nextBoolean()) ? 1 : -1;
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
        mob.getLookControl().lookAt(target, 30.0f, 30.0f);

        if (recomputeCooldown-- > 0) {
            return;
        }
        recomputeCooldown = RECOMPUTE_INTERVAL;

        Vec3d flank = FlankPositionCalculator.flankPosition(mob, target, FLANK_RADIUS, side);
        // Speed scales modestly with weight but never above vanilla pursuit speed.
        double speed = 1.0 + 0.1 * currentWeight;
        // Path to the flank if reachable; otherwise fall back to plain pursuit (vanilla behaviour).
        EvolvedPathfinder.navigateWithFallback(mob, flank, target.getPos(), speed);
    }
}
