package com.smartmobevolution.unit;

import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.evolution.FairnessValidator;
import com.smartmobevolution.util.GoalType;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FairnessValidatorTest {

    @Test
    void disabledCategoriesAreRemoved() {
        SMEConfig config = new SMEConfig();
        config.balancing.enableFlanking = false;
        FairnessValidator validator = new FairnessValidator(config);

        Map<GoalType, Float> raw = new EnumMap<>(GoalType.class);
        raw.put(GoalType.FLANK, 0.9f);
        raw.put(GoalType.EVOLVING_MELEE, 0.5f);

        Map<GoalType, Float> safe = validator.sanitize(raw);
        assertFalse(safe.containsKey(GoalType.FLANK));
        assertTrue(safe.containsKey(GoalType.EVOLVING_MELEE));
    }

    @Test
    void weightsAreClampedToUnitRange() {
        FairnessValidator validator = new FairnessValidator(new SMEConfig());
        Map<GoalType, Float> raw = new EnumMap<>(GoalType.class);
        raw.put(GoalType.EVOLVING_MELEE, 5.0f);
        raw.put(GoalType.COORDINATED_ATTACK, -2.0f);

        Map<GoalType, Float> safe = validator.sanitize(raw);
        assertTrue(safe.get(GoalType.EVOLVING_MELEE) <= 1.0f);
        assertTrue(safe.get(GoalType.COORDINATED_ATTACK) >= 0.0f);
    }

    @Test
    void everyGoalTypeDeclaresACounter() {
        // Fairness Doctrine: every adaptation must have a player-discoverable counter.
        for (GoalType goal : GoalType.values()) {
            String counter = FairnessValidator.counterStrategyFor(goal);
            assertNotNull(counter);
            assertFalse(counter.isBlank(), "Missing counter for " + goal);
        }
    }
}
