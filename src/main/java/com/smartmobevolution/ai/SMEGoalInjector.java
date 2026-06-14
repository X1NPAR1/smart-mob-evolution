package com.smartmobevolution.ai;

import com.smartmobevolution.ai.goals.CoordinatedAttackGoal;
import com.smartmobevolution.ai.goals.EvolvingMeleeGoal;
import com.smartmobevolution.ai.goals.FlankTargetGoal;
import com.smartmobevolution.ai.goals.SeekCoverGoal;
import com.smartmobevolution.ai.goals.SleepDisruptionGoal;
import com.smartmobevolution.ai.goals.WallTargetingGoal;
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

    // Priority slots for evolved goals — above wander (typically 7-8), below core attack/panic
    // (0-2). Lower number = higher priority. Each goal is independently weight-gated, so only
    // one will realistically run at a time for a given evolution state.
    private static final int FLANK_PRIORITY = 4;
    private static final int COVER_PRIORITY = 4;
    private static final int SIEGE_PRIORITY = 5;
    private static final int SLEEP_PRIORITY = 5;
    private static final int COORDINATED_PRIORITY = 3;
    private static final int MELEE_PRIORITY = 6;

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
        goalSelector.add(COVER_PRIORITY, new SeekCoverGoal(mob));
        goalSelector.add(SIEGE_PRIORITY, new WallTargetingGoal(mob));
        goalSelector.add(SLEEP_PRIORITY, new SleepDisruptionGoal(mob));
        goalSelector.add(COORDINATED_PRIORITY, new CoordinatedAttackGoal(mob));
        goalSelector.add(MELEE_PRIORITY, new EvolvingMeleeGoal(mob));
    }
}
