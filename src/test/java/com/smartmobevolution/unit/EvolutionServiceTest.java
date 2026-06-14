package com.smartmobevolution.unit;

import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.evolution.GoalWeightProvider;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvolutionServiceTest {

    private EvolutionService newService() {
        return new EvolutionService(new SMEConfig(), new GoalWeightProvider(),
                () -> new EvolutionService.DifficultyCaps(100.0f, 100.0f));
    }

    @Test
    void shieldMilestoneAwardsEiEveryTenBlocks() {
        EvolutionService service = newService();
        UUID id = UUID.randomUUID();
        for (int i = 0; i < 9; i++) {
            service.onShieldBlock(id, true);
        }
        assertEquals(0.0f, service.getOrCreatePlayer(id).evolutionIndex(), 1e-4);
        service.onShieldBlock(id, true); // tenth block
        assertEquals(0.5f, service.getOrCreatePlayer(id).evolutionIndex(), 1e-4);
    }

    @Test
    void baseArchetypeAwardsGlobalEiOncePerType() {
        EvolutionService service = newService();
        service.onBaseArchetype("WALL");
        service.onBaseArchetype("WALL"); // duplicate ignored
        assertEquals(1.0f, service.global().globalEvolutionIndex(), 1e-4);
        service.onBaseArchetype("TOWER");
        assertEquals(2.0f, service.global().globalEvolutionIndex(), 1e-4);
        service.onBaseArchetype("NONE"); // never counts
        assertEquals(2.0f, service.global().globalEvolutionIndex(), 1e-4);
    }

    @Test
    void inactivityDecaySkipsOnlinePlayers() {
        EvolutionService service = newService();
        UUID online = UUID.randomUUID();
        UUID offline = UUID.randomUUID();
        service.getOrCreatePlayer(online).setEvolutionIndex(50.0f);
        service.getOrCreatePlayer(offline).setEvolutionIndex(50.0f);

        service.applyDailyDecay(10.0, Set.of(online));

        assertEquals(50.0f, service.getPlayer(online).evolutionIndex(), 1e-4);
        assertTrue(service.getPlayer(offline).evolutionIndex() < 50.0f);
    }
}
