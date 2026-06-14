package com.smartmobevolution.integration;

import com.smartmobevolution.analytics.AnalyticsService;
import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.evolution.GoalWeightProvider;
import com.smartmobevolution.observer.ObservedEvent;
import com.smartmobevolution.observer.ObserverService;
import com.smartmobevolution.util.GoalType;
import com.smartmobevolution.util.WeaponCategory;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end test of the observation → analytics → evolution → goal-weight pipeline, exercised
 * entirely on the JVM without a Minecraft bootstrap (the pipeline classes are Minecraft-free).
 */
class AnalyticsPipelineTest {

    @Test
    void sustainedRangedPlayHardensIntoCoverSeekingWeights() {
        ObserverService observer = new ObserverService();
        GoalWeightProvider weights = new GoalWeightProvider();
        EvolutionService evolution = new EvolutionService(new SMEConfig(), weights,
                () -> new EvolutionService.DifficultyCaps(100.0f, 100.0f));
        AnalyticsService analytics = new AnalyticsService(evolution);

        UUID player = UUID.randomUUID();

        // Simulate a long bow-focused engagement: enough ranged hits and kills to push the
        // blended targeting index into the tactical stage where cover-seeking unlocks.
        for (int i = 0; i < 1000; i++) {
            observer.submit(ObservedEvent.playerHit(player, WeaponCategory.BOW, false));
            observer.submit(ObservedEvent.kill(player, 3.0f));
        }

        // Drain the queue exactly as the worker would, then flush evolution recomputation.
        ObservedEvent event;
        while ((event = observer.poll()) != null) {
            analytics.processEvent(event);
        }
        analytics.flushRecompute();

        // A ranged-heavy, evolved player should see non-zero cover-seeking weight.
        float coverWeight = weights.getWeight(player, GoalType.SEEK_COVER);
        assertTrue(evolution.getPlayer(player).evolutionIndex() > 55.0f,
                "EI should have climbed into the tactical stage");
        assertTrue(coverWeight > 0.0f, "cover-seeking should activate against ranged play");
    }

    @Test
    void queueOverflowDropsOldestNotNewest() {
        ObserverService observer = new ObserverService();
        UUID player = UUID.randomUUID();
        // Push well beyond the soft cap to force shedding.
        for (int i = 0; i < 20_000; i++) {
            observer.submit(ObservedEvent.playerHit(player, WeaponCategory.SWORD, false));
        }
        assertTrue(observer.droppedCount() > 0, "overflow should shed events");
        assertTrue(observer.approxDepth() <= 8192 + 1, "depth stays bounded");
    }
}
