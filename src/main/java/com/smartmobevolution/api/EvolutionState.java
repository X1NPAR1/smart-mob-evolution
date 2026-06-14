package com.smartmobevolution.api;

import com.smartmobevolution.util.EvolutionStage;
import com.smartmobevolution.util.GoalType;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable snapshot of the evolution state relevant to one player, returned by
 * {@link EvolutionAPI}. Safe to hold and read from any thread; it is a copy and never reflects
 * later mutations.
 *
 * @param playerId        the player this snapshot describes
 * @param globalEvolutionIndex world-level Evolution Index at snapshot time
 * @param playerEvolutionIndex the player's personal Evolution Index
 * @param stage           the resolved blended stage a mob would use against this player
 * @param activePatterns  identifiers of the player's currently locked behavioural patterns
 * @param goalWeights     per-goal weights currently published for this player (0.0–1.0)
 */
public record EvolutionState(UUID playerId,
                             float globalEvolutionIndex,
                             float playerEvolutionIndex,
                             EvolutionStage stage,
                             Set<String> activePatterns,
                             Map<GoalType, Float> goalWeights) {

    public EvolutionState {
        activePatterns = Set.copyOf(activePatterns);
        goalWeights = Map.copyOf(goalWeights);
    }
}
