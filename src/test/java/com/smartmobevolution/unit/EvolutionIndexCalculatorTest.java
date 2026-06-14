package com.smartmobevolution.unit;

import com.smartmobevolution.analytics.EvolutionIndexCalculator;
import com.smartmobevolution.data.model.GlobalEvolutionData;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvolutionIndexCalculatorTest {

    @Test
    void targetingIndexBlendsGlobalAndPlayer() {
        GlobalEvolutionData global = new GlobalEvolutionData();
        global.setGlobalEvolutionIndex(50.0f);
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        player.setEvolutionIndex(100.0f);

        // 50*0.4 + 100*0.6 = 80
        assertEquals(80.0f, EvolutionIndexCalculator.resolveTargetingIndex(global, player), 1e-4);
    }

    @Test
    void accumulateNeverExceedsHardCap() {
        float ei = 69.0f;
        for (int i = 0; i < 1000; i++) {
            ei = EvolutionIndexCalculator.accumulate(ei, 0.5f, 2.0f, 70.0f);
        }
        assertEquals(70.0f, ei, 1e-4);
    }

    @Test
    void decayClampsAtZero() {
        float decayed = EvolutionIndexCalculator.applyDecay(0.005f, 0.05f, 10.0);
        assertEquals(0.0f, decayed, 1e-4);
    }

    @Test
    void clampBoundsRange() {
        assertEquals(0.0f, EvolutionIndexCalculator.clamp(-5.0f));
        assertEquals(100.0f, EvolutionIndexCalculator.clamp(150.0f));
        assertTrue(EvolutionIndexCalculator.clamp(42.0f) == 42.0f);
    }
}
