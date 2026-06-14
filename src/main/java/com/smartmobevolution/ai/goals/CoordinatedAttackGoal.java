package com.smartmobevolution.ai.goals;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.ai.coordination.CoordinationRole;
import com.smartmobevolution.ai.coordination.MobCoordinationService;
import com.smartmobevolution.ai.pathfinding.FlankPositionCalculator;
import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * Group combat behaviour. The mob joins a {@link com.smartmobevolution.ai.coordination.CoordinationGroup}
 * for its target and acts according to its assigned {@link CoordinationRole}: the striker
 * commits, the distractor holds the front to bait blocks, the flanker takes an angle, and the
 * reserve hangs back. The result reads as a coordinated unit rather than a uniform swarm.
 *
 * <p>Counter: switch to an axe/offhand or fight the mobs one at a time.
 */
public final class CoordinatedAttackGoal extends SMEGoal {

    private static final int RECOMPUTE_INTERVAL = 15;
    private static final double DISTRACT_RANGE = 4.0;
    private static final double RESERVE_RANGE = 8.0;
    private static final float FLANK_RADIUS = 3.0f;

    private int recomputeCooldown;
    private int flankSide = 1;

    public CoordinatedAttackGoal(MobEntity mob) {
        super(mob, GoalType.COORDINATED_ATTACK);
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    protected com.smartmobevolution.ai.MobState activeState() {
        return com.smartmobevolution.ai.MobState.COORDINATING;
    }

    @Override
    protected boolean checkSpecificConditions() {
        MobCoordinationService coordination = coordinationService();
        if (coordination == null) {
            return false;
        }
        // Joining requires a live player target; only commit if a real group forms.
        long now = mob.getWorld().getTime();
        coordination.join(mob, now);
        return mob.getTarget() != null;
    }

    @Override
    public void start() {
        recomputeCooldown = 0;
        flankSide = mob.getRandom().nextBoolean() ? 1 : -1;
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
        MobCoordinationService coordination = coordinationService();
        if (target == null || coordination == null) {
            return;
        }
        mob.getLookControl().lookAt(target, 30.0f, 30.0f);

        if (--recomputeCooldown > 0) {
            return;
        }
        recomputeCooldown = RECOMPUTE_INTERVAL;

        CoordinationRole role = coordination.join(mob, mob.getWorld().getTime());
        switch (role) {
            case STRIKER -> moveTo(target.getBlockPos(), 1.1);
            case DISTRACTOR -> holdAt(target, DISTRACT_RANGE);
            case FLANKER -> {
                Vec3d flank = FlankPositionCalculator.flankPosition(mob, target, FLANK_RADIUS, flankSide);
                mob.getNavigation().startMovingTo(flank.x, flank.y, flank.z, 1.0);
            }
            case RESERVE -> holdAt(target, RESERVE_RANGE);
        }
    }

    /** Approaches the target but stops at {@code range}, holding a position rather than charging. */
    private void holdAt(LivingEntity target, double range) {
        double distance = mob.distanceTo(target);
        if (distance > range + 1.0) {
            moveTo(target.getBlockPos(), 1.0);
        } else {
            mob.getNavigation().stop();
        }
    }

    private void moveTo(BlockPos pos, double speed) {
        mob.getNavigation().startMovingTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, speed);
    }

    private MobCoordinationService coordinationService() {
        SMEServices services = SMEServices.get();
        return services != null ? services.coordinationService() : null;
    }
}
