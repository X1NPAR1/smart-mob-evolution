package com.smartmobevolution.ai.goals;

import com.smartmobevolution.ai.pathfinding.FlankPositionCalculator;
import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * Generic melee refinement layered over the vanilla attack goal. Rather than always charging
 * straight in, an evolved mob strafes laterally at close range — making its approach less
 * predictable and harder to pre-aim — then yields control so the vanilla goal lands the hit.
 *
 * <p>This never changes attack damage, reach or cooldown; it only varies movement, and only
 * while the mob is already in engagement range. Counter: vary your own attack timing.
 */
public final class EvolvingMeleeGoal extends SMEGoal {

    private static final double ENGAGE_RANGE_SQ = 36.0; // 6 blocks
    private static final double STRAFE_RADIUS = 2.5;
    private static final int STRAFE_SWITCH_TICKS = 15;

    private int strafeTimer;
    private int side = 1;

    public EvolvingMeleeGoal(MobEntity mob) {
        super(mob, GoalType.EVOLVING_MELEE);
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    protected boolean checkSpecificConditions() {
        LivingEntity target = mob.getTarget();
        return target != null && mob.squaredDistanceTo(target) <= ENGAGE_RANGE_SQ;
    }

    @Override
    public void start() {
        strafeTimer = 0;
        side = mob.getRandom().nextBoolean() ? 1 : -1;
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

        // Periodically flip strafe direction so the movement reads as deliberate, not jittery.
        if (--strafeTimer <= 0) {
            strafeTimer = STRAFE_SWITCH_TICKS;
            side = -side;
            Vec3d strafe = FlankPositionCalculator.flankPosition(mob, target, (float) STRAFE_RADIUS, side);
            // Strafe speed never exceeds vanilla pursuit speed.
            mob.getNavigation().startMovingTo(strafe.x, strafe.y, strafe.z, 1.0);
        }
    }
}
