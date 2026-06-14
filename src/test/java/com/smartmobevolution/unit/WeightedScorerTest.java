package com.smartmobevolution.unit;

import com.smartmobevolution.analytics.WeightedScorer;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.util.GoalType;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedScorerTest {

    @Test
    void vanillaStageProducesNoWeights() {
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        Map<GoalType, Float> weights = WeightedScorer.score(player, 5.0f); // below stage 1
        for (Float w : weights.values()) {
            assertEquals(0.0f, w, 1e-6);
        }
    }

    @Test
    void higherIndexRaisesFlankWeight() {
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        // Player stands ground and fights close → flanking should be favoured.
        player.combatProfile().recordRetreat(false);
        player.combatProfile().recordKiteDistance(2.0f);

        float lowWeight = WeightedScorer.score(player, 20.0f).get(GoalType.FLANK);
        float highWeight = WeightedScorer.score(player, 90.0f).get(GoalType.FLANK);
        assertTrue(highWeight >= lowWeight);
        assertTrue(highWeight > 0.0f);
    }

    @Test
    void weightsNeverExceedOne() {
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        Map<GoalType, Float> weights = WeightedScorer.score(player, 100.0f);
        for (Float w : weights.values()) {
            assertTrue(w <= 1.0f);
        }
    }
}
