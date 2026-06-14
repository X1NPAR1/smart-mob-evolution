package com.smartmobevolution.evolution;

import com.smartmobevolution.util.GoalType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Read-heavy, single-writer store of per-player goal weights.
 *
 * <p>The analytics thread writes complete, immutable weight maps; the server thread reads
 * individual weights during mob goal evaluation. Each player's weight map is replaced
 * wholesale (copy-on-write) so a reader never observes a partially-updated map, and reads
 * are lock-free.
 */
public final class GoalWeightProvider {

    private static final Map<GoalType, Float> EMPTY = Collections.emptyMap();

    private final ConcurrentHashMap<UUID, Map<GoalType, Float>> weights = new ConcurrentHashMap<>();

    /** Analytics-thread writer: atomically swaps in a new immutable weight map for a player. */
    public void setWeights(UUID playerId, Map<GoalType, Float> newWeights) {
        weights.put(playerId, Map.copyOf(newWeights));
    }

    /** Server-thread reader: weight for a single goal, or 0.0 if unknown. Lock-free. */
    public float getWeight(UUID playerId, GoalType goal) {
        Map<GoalType, Float> map = weights.getOrDefault(playerId, EMPTY);
        Float w = map.get(goal);
        return w != null ? w : 0.0f;
    }

    public Map<GoalType, Float> snapshot(UUID playerId) {
        return new EnumMap<>(weights.getOrDefault(playerId, EMPTY));
    }

    public void clear(UUID playerId) {
        weights.remove(playerId);
    }

    public void clearAll() {
        weights.clear();
    }
}
