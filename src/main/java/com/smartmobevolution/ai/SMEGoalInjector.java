package com.smartmobevolution.ai;

import com.smartmobevolution.ai.goals.FlankTargetGoal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;

/**
 * Adds SME goals to a mob's existing {@link GoalSelector} without removing or replacing any
 * vanilla goal (the critical invariant from the spec). Evolved goals sit at lower priority
 * numbers than wander but higher than vanilla attack, and are individually weight-gated so
 * they stay dormant until the engine activates them.
 */
public final class SMEGoalInjector {

    /** Priority slot for evolved movement goals — above wander, below core attack/panic. */
    private static final int FLANK_PRIORITY = 4;

    private SMEGoalInjector() {
    }

    /**
     * Called once per mob, immediately after its vanilla {@code initGoals()} completes. The
     * {@link GoalSelector} is supplied by the mixin since the field is protected on
     * {@link MobEntity}.
     */
    public static void inject(MobEntity mob, GoalSelector goalSelector) {
        // Only mobs that can navigate and that are hostile are candidates.
        if (!(mob instanceof PathAwareEntity) || !(mob instanceof HostileEntity)) {
            return;
        }
        goalSelector.add(FLANK_PRIORITY, new FlankTargetGoal(mob));
        // Additional goals (cover-seeking, coordinated attack, wall targeting) register here
        // as they are enabled; each is independently weight-gated.
    }
}
