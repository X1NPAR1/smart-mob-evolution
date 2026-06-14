package com.smartmobevolution.ai.goals;

import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;

import java.util.EnumSet;

/**
 * Temporal pressure around a player's habitual rest. When the goal is active (the engine only
 * raises its weight for players who sleep regularly, and only if the feature is enabled) and it
 * is night, the mob maintains steady approach pressure toward the player's location rather than
 * dispersing — creating natural "they always come right as I try to sleep" tension.
 *
 * <p>This never prevents sleeping and respects vanilla difficulty rules. Counter: vary your
 * sleep schedule or clear nearby spawns before resting.
 */
public final class SleepDisruptionGoal extends SMEGoal {

    /** Minecraft night window (ticks of day): dusk through to just before dawn. */
    private static final long NIGHT_START = 13_000L;
    private static final long NIGHT_END = 23_000L;
    private static final int RECOMPUTE_INTERVAL = 40;
    private static final double PRESSURE_RANGE_SQ = 2304.0; // within 48 blocks

    private int recomputeCooldown;

    public SleepDisruptionGoal(MobEntity mob) {
        super(mob, GoalType.SLEEP_DISRUPTION);
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    protected boolean checkSpecificConditions() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return false;
        }
        long timeOfDay = mob.getWorld().getTimeOfDay() % 24_000L;
        boolean night = timeOfDay >= NIGHT_START && timeOfDay <= NIGHT_END;
        return night && mob.squaredDistanceTo(target) <= PRESSURE_RANGE_SQ;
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
        BlockPos targetPos = target.getBlockPos();
        mob.getNavigation().startMovingTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 1.0);
    }
}
