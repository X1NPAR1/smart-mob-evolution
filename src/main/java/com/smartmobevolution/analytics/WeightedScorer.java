package com.smartmobevolution.analytics;

import com.smartmobevolution.data.model.CombatProfile;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.util.EvolutionStage;
import com.smartmobevolution.util.GoalType;
import com.smartmobevolution.util.WeaponCategory;

import java.util.EnumMap;
import java.util.Map;

/**
 * Translates a player's profile and Evolution Index into concrete per-goal weights in the
 * range 0.0–1.0. This is the heart of the "what should mobs do differently" decision and is
 * deliberately a pure function of its inputs (no Minecraft state, no randomness) so it is
 * deterministic and testable.
 */
public final class WeightedScorer {

    private WeightedScorer() {
    }

    /**
     * Produces the goal-weight map a mob should use when targeting this player at the given
     * targeting index. A weight of 0 means the goal is fully dormant (vanilla behaviour).
     */
    public static Map<GoalType, Float> score(PlayerEvolutionData player, float targetingIndex) {
        EnumMap<GoalType, Float> weights = new EnumMap<>(GoalType.class);
        EvolutionStage stage = EvolutionStage.fromIndex(targetingIndex);
        CombatProfile combat = player.combatProfile();

        // Normalised 0..1 progress within the active stages above VANILLA.
        float intensity = EvolutionIndexCalculator.clamp(targetingIndex) / EvolutionIndexCalculator.MAX_EI;

        for (GoalType goal : GoalType.values()) {
            weights.put(goal, 0.0f);
        }

        if (stage == EvolutionStage.VANILLA) {
            return weights; // No adaptation below the awareness threshold.
        }

        // Flanking: rewarded when the player stands their ground and fights close.
        if (stageAllows(stage, GoalType.FLANK)) {
            float standsGround = 1.0f - combat.retreatFrequency();
            float closeRange = combat.kiteDistance() < 3.0f ? 1.0f : 0.4f;
            weights.put(GoalType.FLANK, gate(intensity * standsGround * closeRange));
        }

        // Evolving melee: generic timing improvement, scales straight with intensity.
        if (stageAllows(stage, GoalType.EVOLVING_MELEE)) {
            weights.put(GoalType.EVOLVING_MELEE, gate(intensity));
        }

        // Coordinated attack: meaningful once shield-and-sword play is detected.
        if (stageAllows(stage, GoalType.COORDINATED_ATTACK)) {
            float shieldSword = combat.shieldUsageRate() * combat.weaponShare(WeaponCategory.SWORD);
            weights.put(GoalType.COORDINATED_ATTACK, gate(intensity * (0.5f + 0.5f * shieldSword)));
        }

        // Seek cover: counter to ranged-heavy players.
        if (stageAllows(stage, GoalType.SEEK_COVER)) {
            weights.put(GoalType.SEEK_COVER, gate(intensity * combat.rangedShare()));
        }

        // Wall targeting and sleep disruption are gated by base/sleep state, handled by the
        // adapters that consult the BaseProfile; here we provide the intensity baseline.
        if (stageAllows(stage, GoalType.WALL_TARGETING)
                && player.baseProfile().perimeterStyle() != com.smartmobevolution.data.model.BaseProfile.PerimeterStyle.NONE) {
            weights.put(GoalType.WALL_TARGETING, gate(intensity));
        }
        if (stageAllows(stage, GoalType.SLEEP_DISRUPTION) && player.baseProfile().dormantBedPresence()) {
            weights.put(GoalType.SLEEP_DISRUPTION, gate(intensity * 0.6f));
        }

        return weights;
    }

    private static boolean stageAllows(EvolutionStage stage, GoalType goal) {
        return stage.level() >= goal.minimumStage();
    }

    /** Clamps a raw score and zeroes out negligible weights so dormant goals never start. */
    private static float gate(float raw) {
        float clamped = Math.max(0.0f, Math.min(1.0f, raw));
        return clamped < 0.05f ? 0.0f : clamped;
    }
}
