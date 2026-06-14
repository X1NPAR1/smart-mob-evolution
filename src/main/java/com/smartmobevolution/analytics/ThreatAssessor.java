package com.smartmobevolution.analytics;

import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.observer.CoopObserver;
import com.smartmobevolution.util.ArmorClassifier;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Computes a per-player threat score for a mob, used to distribute mob attention fairly across
 * a player group (avoiding pile-ons on a single, already-pressured player). The numeric core is
 * a pure function so it can be unit-tested exhaustively; the Minecraft-facing method only
 * gathers inputs.
 *
 * <p>Threat scoring intentionally does <em>not</em> override vanilla target selection — that
 * would risk unfairness. It informs pressure balancing and is surfaced for debugging.
 */
public final class ThreatAssessor {

    private static final double MAX_RELEVANT_DISTANCE = 32.0;

    private final EvolutionService evolutionService;
    private final CoopObserver coopObserver;

    public ThreatAssessor(EvolutionService evolutionService, CoopObserver coopObserver) {
        this.evolutionService = evolutionService;
        this.coopObserver = coopObserver;
    }

    public float calculateThreat(MobEntity mob, PlayerEntity player) {
        float armorWeight = ArmorClassifier.classify(player).threatWeight();
        double distance = Math.sqrt(mob.squaredDistanceTo(player));
        float distanceThreat = (float) Math.max(0.0, 1.0 - distance / MAX_RELEVANT_DISTANCE);
        float healthFraction = player.getMaxHealth() > 0 ? player.getHealth() / player.getMaxHealth() : 1.0f;

        PlayerEvolutionData data = evolutionService.getPlayer(player.getUuid());
        float playerEi = data != null ? data.evolutionIndex() : 0.0f;

        boolean isolated = coopObserver.isIsolated(player.getUuid());
        float pressure = coopObserver.pressure(player.getUuid());

        return ThreatScore.score(armorWeight, distanceThreat, healthFraction, playerEi, isolated, pressure);
    }
}
