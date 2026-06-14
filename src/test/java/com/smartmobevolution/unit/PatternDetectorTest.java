package com.smartmobevolution.unit;

import com.smartmobevolution.analytics.PatternDetector;
import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.data.model.CombatProfile;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.util.WeaponCategory;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatternDetectorTest {

    @Test
    void swordShieldPatternLocksWhenObserved() {
        PatternDetector detector = new PatternDetector(new SMEConfig());
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        CombatProfile combat = player.combatProfile();

        // Drive the profile toward heavy sword + shield play.
        for (int i = 0; i < 100; i++) {
            combat.recordPlayerHit(WeaponCategory.SWORD, false);
            combat.recordShieldBlock(true);
        }
        detector.evaluate(player);

        assertTrue(player.hasPattern(PatternDetector.PATTERN_SWORD_SHIELD));
    }

    @Test
    void noPatternForVanillaProfile() {
        PatternDetector detector = new PatternDetector(new SMEConfig());
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        detector.evaluate(player);

        assertFalse(player.hasPattern(PatternDetector.PATTERN_RANGED));
        assertFalse(player.hasPattern(PatternDetector.PATTERN_SWORD_SHIELD));
    }

    @Test
    void rangedPatternLocksForBowHeavyPlayer() {
        PatternDetector detector = new PatternDetector(new SMEConfig());
        PlayerEvolutionData player = new PlayerEvolutionData(UUID.randomUUID());
        CombatProfile combat = player.combatProfile();

        for (int i = 0; i < 100; i++) {
            combat.recordPlayerHit(WeaponCategory.BOW, false);
        }
        detector.evaluate(player);

        assertTrue(player.hasPattern(PatternDetector.PATTERN_RANGED));
    }
}
