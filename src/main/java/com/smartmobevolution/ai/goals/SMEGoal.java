package com.smartmobevolution.ai.goals;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.ai.MobState;
import com.smartmobevolution.data.attachments.MobDataAttachment;
import com.smartmobevolution.util.GoalType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Base class for all evolved goals. Encapsulates the universal fairness contract:
 *
 * <ul>
 *   <li>The goal only starts if the engine is running and not emergency-throttled.</li>
 *   <li>The goal only starts if its weight for the current target player exceeds a threshold.</li>
 *   <li>Any unexpected condition aborts to vanilla behaviour rather than throwing.</li>
 * </ul>
 *
 * Subclasses implement only their specific spatial/temporal behaviour.
 */
public abstract class SMEGoal extends net.minecraft.entity.ai.goal.Goal {

    /** Minimum weight before a goal is allowed to start, preventing flicker near zero. */
    protected static final float ACTIVATION_THRESHOLD = 0.25f;

    protected final MobEntity mob;
    protected final GoalType goalType;
    protected float currentWeight;

    protected SMEGoal(MobEntity mob, GoalType goalType) {
        this.mob = mob;
        this.goalType = goalType;
    }

    @Override
    public boolean canStart() {
        try {
            SMEServices services = SMEServices.get();
            if (services == null || services.tickBudgetManager().isEmergencyThrottle()) {
                return false;
            }
            UUID target = targetPlayerUuid();
            if (target == null) {
                return false;
            }
            currentWeight = services.goalWeightProvider().getWeight(target, goalType);
            boolean active = currentWeight >= ACTIVATION_THRESHOLD && checkSpecificConditions();
            // Reflect intent in the mob's state machine: OBSERVING when targeted but inactive,
            // otherwise the goal's active state once it starts.
            MobDataAttachment.setState(mob, active ? activeState() : MobState.OBSERVING);
            return active;
        } catch (RuntimeException e) {
            // Fail-safe: never let evolved goals crash mob AI.
            return false;
        }
    }

    /** The state this goal represents while running; overridable per goal. */
    protected MobState activeState() {
        return MobState.ENGAGED;
    }

    @Override
    public boolean shouldContinue() {
        return mob.isAlive() && mob.getTarget() != null && canStart();
    }

    /** The UUID of the player this mob is currently targeting, or {@code null}. */
    @Nullable
    protected UUID targetPlayerUuid() {
        LivingEntity target = mob.getTarget();
        if (target instanceof ServerPlayerEntity player) {
            return player.getUuid();
        }
        if (target instanceof PlayerEntity player) {
            return player.getUuid();
        }
        return null;
    }

    /** Subclass-specific preconditions beyond weight and target presence. */
    protected abstract boolean checkSpecificConditions();
}
