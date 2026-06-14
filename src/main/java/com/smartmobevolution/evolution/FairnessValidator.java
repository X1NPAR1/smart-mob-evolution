package com.smartmobevolution.evolution;

import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.util.GoalType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Enforces the Fairness Doctrine before any weight set is published:
 *
 * <ol>
 *   <li>Globally disabled adaptation categories are zeroed.</li>
 *   <li>Every adaptation must have a player-discoverable counter (asserted by the catalog).</li>
 *   <li>Weights are clamped to [0, 1] — they can never reduce the player's baseline success.</li>
 * </ol>
 *
 * Pure and deterministic; target coverage is 100%.
 */
public final class FairnessValidator {

    private final SMEConfig config;

    public FairnessValidator(SMEConfig config) {
        this.config = config;
    }

    /** Returns a sanitised copy of {@code raw} with disabled categories removed and clamped. */
    public Map<GoalType, Float> sanitize(Map<GoalType, Float> raw) {
        EnumMap<GoalType, Float> out = new EnumMap<>(GoalType.class);
        SMEConfig.Balancing b = config.balancing;
        for (Map.Entry<GoalType, Float> e : raw.entrySet()) {
            if (!isCategoryEnabled(e.getKey(), b)) {
                continue;
            }
            out.put(e.getKey(), clampUnit(e.getValue()));
        }
        return out;
    }

    private static boolean isCategoryEnabled(GoalType goal, SMEConfig.Balancing b) {
        return switch (goal) {
            case FLANK -> b.enableFlanking && b.enableCombatAdaptation;
            case SEEK_COVER -> b.enableRangedCountering && b.enableCombatAdaptation;
            case COORDINATED_ATTACK, EVOLVING_MELEE -> b.enableCombatAdaptation;
            case WALL_TARGETING -> b.enableStructuralAdaptation;
            case SLEEP_DISRUPTION -> b.enableSleepDisruption;
        };
    }

    /** Every {@link GoalType} must declare a counter for the catalog/test to pass. */
    public static String counterStrategyFor(GoalType goal) {
        return switch (goal) {
            case FLANK -> "Keep your back to a wall or fight in a corridor.";
            case SEEK_COVER -> "Close the distance or flush mobs out of cover.";
            case COORDINATED_ATTACK -> "Switch to an axe/offhand or engage mobs one at a time.";
            case WALL_TARGETING -> "Light and reinforce perimeter gaps; add a second wall line.";
            case SLEEP_DISRUPTION -> "Vary your sleep schedule or clear spawns before resting.";
            case EVOLVING_MELEE -> "Mix up your attack timing and use shield/dodge windows.";
        };
    }

    private static float clampUnit(float v) {
        if (v < 0.0f) return 0.0f;
        return Math.min(v, 1.0f);
    }
}
