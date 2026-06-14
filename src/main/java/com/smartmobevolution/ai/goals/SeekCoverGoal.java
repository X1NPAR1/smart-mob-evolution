package com.smartmobevolution.ai.goals;

import com.smartmobevolution.ai.pathfinding.CoverPositionCalculator;
import com.smartmobevolution.ai.pathfinding.EvolvedPathfinder;
import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * Counter to ranged-heavy players: when the mob is at distance and exposed, it moves to a
 * position that puts a solid block between itself and the target, breaking line of sight so
 * arrows cannot connect. Once close, it yields to the vanilla attack goal.
 *
 * <p>Counter: close the distance or flush the mob out of cover.
 */
public final class SeekCoverGoal extends SMEGoal {

    private static final int RECOMPUTE_INTERVAL = 20;
    private static final double MIN_RANGE_SQ = 25.0;  // only seek cover when 5+ blocks away
    private static final double MAX_RANGE_SQ = 400.0; // and within 20 blocks

    private int recomputeCooldown;
    private Vec3d coverTarget;

    public SeekCoverGoal(MobEntity mob) {
        super(mob, GoalType.SEEK_COVER);
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    protected boolean checkSpecificConditions() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return false;
        }
        double distSq = mob.squaredDistanceTo(target);
        if (distSq < MIN_RANGE_SQ || distSq > MAX_RANGE_SQ) {
            return false;
        }
        // Only worth seeking cover if the target can currently see us.
        return mob.canSee(target);
    }

    @Override
    public void start() {
        recomputeCooldown = 0;
    }

    @Override
    public void stop() {
        coverTarget = null;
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
        if (--recomputeCooldown <= 0) {
            recomputeCooldown = RECOMPUTE_INTERVAL;
            coverTarget = CoverPositionCalculator.findCover(mob, target);
        }
        if (coverTarget != null) {
            // Move to cover if pathable; otherwise hold position rather than charging into fire.
            EvolvedPathfinder.navigate(mob, coverTarget, 1.1);
        }
    }
}
