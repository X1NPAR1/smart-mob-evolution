package com.smartmobevolution.api;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.data.model.PatternLock;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.util.EvolutionStage;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Stable, read-only facade over the evolution engine for external mods and add-ons. All methods
 * are null-safe and return sensible defaults when no world is loaded, so callers never need to
 * guard against the engine being inactive.
 *
 * <p>Pair with {@link EvolutionEvents} to react to stage transitions.
 */
public final class EvolutionAPI {

    private EvolutionAPI() {
    }

    /** Whether the engine is currently running (a world is loaded). */
    public static boolean isActive() {
        return SMEServices.get() != null;
    }

    /** Current world Evolution Index, or 0 when inactive. */
    public static float getGlobalEvolutionIndex() {
        SMEServices services = SMEServices.get();
        return services != null ? services.evolutionService().global().globalEvolutionIndex() : 0.0f;
    }

    /** A player's personal Evolution Index, or 0 when unknown/inactive. */
    public static float getPlayerEvolutionIndex(UUID playerId) {
        EvolutionService evo = service();
        if (evo == null) {
            return 0.0f;
        }
        PlayerEvolutionData data = evo.getPlayer(playerId);
        return data != null ? data.evolutionIndex() : 0.0f;
    }

    /** The resolved blended stage a mob would use against this player. */
    public static EvolutionStage getStage(UUID playerId) {
        EvolutionService evo = service();
        return evo != null ? evo.stageFor(playerId) : EvolutionStage.VANILLA;
    }

    /** A full immutable snapshot for a player, or {@code null} when the engine is inactive. */
    @Nullable
    public static EvolutionState getSnapshot(UUID playerId) {
        SMEServices services = SMEServices.get();
        if (services == null) {
            return null;
        }
        EvolutionService evo = services.evolutionService();
        PlayerEvolutionData data = evo.getPlayer(playerId);
        float playerEi = data != null ? data.evolutionIndex() : 0.0f;

        Set<String> patterns = new HashSet<>();
        if (data != null) {
            for (PatternLock lock : data.patternLocks()) {
                patterns.add(lock.type());
            }
        }

        return new EvolutionState(
                playerId,
                evo.global().globalEvolutionIndex(),
                playerEi,
                evo.stageFor(playerId),
                patterns,
                services.goalWeightProvider().snapshot(playerId));
    }

    @Nullable
    private static EvolutionService service() {
        SMEServices services = SMEServices.get();
        return services != null ? services.evolutionService() : null;
    }
}
