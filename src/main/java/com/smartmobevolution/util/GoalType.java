package com.smartmobevolution.util;

/**
 * The set of behavioural adaptations the evolution engine can dial up or down per player.
 *
 * <p>Each goal type carries the {@link #minimumStage minimum evolution stage} at which it
 * becomes eligible. A goal whose weight is below its activation threshold simply never
 * starts, leaving vanilla behaviour untouched — this is the core fairness guarantee.
 */
public enum GoalType {
    /** Approach the target from its flanks rather than head-on. */
    FLANK(1),
    /** Break line of sight against ranged players using cover. */
    SEEK_COVER(3),
    /** Coordinate roles (distract / strike) within a mob group. */
    COORDINATED_ATTACK(2),
    /** Pressure base perimeters and prefer gap-creating block targets. */
    WALL_TARGETING(2),
    /** Apply spawn/noise pressure around a player's bed at their habitual sleep time. */
    SLEEP_DISRUPTION(2),
    /** Generic timing/spacing improvements layered over the vanilla melee goal. */
    EVOLVING_MELEE(1);

    private final int minimumStage;

    GoalType(int minimumStage) {
        this.minimumStage = minimumStage;
    }

    public int minimumStage() {
        return minimumStage;
    }
}
