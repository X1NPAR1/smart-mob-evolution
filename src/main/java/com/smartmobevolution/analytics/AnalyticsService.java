package com.smartmobevolution.analytics;

import com.smartmobevolution.data.model.BaseProfile;
import com.smartmobevolution.data.model.CombatProfile;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.observer.ObservedEvent;
import com.smartmobevolution.util.ArmorTier;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Applies observed events to player profiles and schedules evolution recomputation. Runs
 * exclusively on the analytics thread and touches only the mod's own data model — never a
 * Minecraft object (architecture rule 18.2.6).
 */
public final class AnalyticsService {

    private final EvolutionService evolutionService;

    /** Players touched since the last recompute flush, batched to rate-limit weight churn. */
    private final Set<UUID> dirtyPlayers = new HashSet<>();
    private int eventsSinceRecompute;

    public AnalyticsService(EvolutionService evolutionService) {
        this.evolutionService = evolutionService;
    }

    /** Processes a single event, mutating the relevant player's profile. */
    public void processEvent(ObservedEvent event) {
        PlayerEvolutionData player = evolutionService.getOrCreatePlayer(event.playerId());
        CombatProfile combat = player.combatProfile();

        switch (event.type()) {
            case PLAYER_HIT -> combat.recordPlayerHit(event.weapon(), event.flag());
            case SHIELD_BLOCK -> {
                combat.recordShieldBlock(event.flag());
                evolutionService.onShieldBlock(event.playerId(), event.flag());
            }
            case RETREAT -> {
                combat.recordRetreat(event.flag());
                if (event.value() > 0.0f) {
                    combat.recordKiteDistance(event.value());
                }
            }
            case COMBAT_KILL -> {
                combat.recordCombatDuration(event.value());
                evolutionService.onCombatEncounter(event.playerId());
            }
            case SLEEP -> player.baseProfile().setDormantBedPresence(true);
            case EQUIPMENT -> combat.setArmorTier(ArmorTier.values()[clampOrdinal(event.value(), ArmorTier.values().length)]);
            case BASE -> {
                BaseProfile.PerimeterStyle style =
                        BaseProfile.PerimeterStyle.values()[clampOrdinal(event.value(), BaseProfile.PerimeterStyle.values().length)];
                player.baseProfile().setPerimeterStyle(style);
                evolutionService.onBaseArchetype(style.name());
            }
        }

        dirtyPlayers.add(event.playerId());
        eventsSinceRecompute++;
    }

    /**
     * Recomputes evolution for all players touched since the last flush. Called by the worker
     * on its scheduled cadence rather than per-event, to bound weight churn.
     */
    public void flushRecompute() {
        if (dirtyPlayers.isEmpty()) {
            return;
        }
        for (UUID id : dirtyPlayers) {
            evolutionService.recompute(id);
        }
        dirtyPlayers.clear();
        eventsSinceRecompute = 0;
    }

    public int pendingDirtyCount() {
        return dirtyPlayers.size();
    }

    private static int clampOrdinal(float value, int length) {
        int ordinal = Math.round(value);
        if (ordinal < 0) return 0;
        return Math.min(ordinal, length - 1);
    }
}
