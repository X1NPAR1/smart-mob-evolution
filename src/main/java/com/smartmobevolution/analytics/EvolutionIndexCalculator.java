package com.smartmobevolution.analytics;

import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.data.model.GlobalEvolutionData;
import com.smartmobevolution.data.model.PlayerEvolutionData;

/**
 * Pure functions that turn accumulated observation counts into a bounded Evolution Index,
 * and that apply time-based decay. Stateless and Minecraft-free so it can be unit tested
 * exhaustively (target coverage 95%).
 */
public final class EvolutionIndexCalculator {

    public static final float MIN_EI = 0.0f;
    public static final float MAX_EI = 100.0f;

    private EvolutionIndexCalculator() {
    }

    /**
     * Computes the final AI weighting index for a mob targeting {@code player}, blending the
     * world floor with the player's personal adaptation per the 0.4 / 0.6 split.
     */
    public static float resolveTargetingIndex(GlobalEvolutionData global, PlayerEvolutionData player) {
        float globalEi = global.globalEvolutionIndex();
        float playerEi = player != null ? player.evolutionIndex() : 0.0f;
        return clamp(globalEi * SMEConfig.GLOBAL_WEIGHT + playerEi * SMEConfig.PLAYER_WEIGHT);
    }

    /** Applies a per-day decay, clamped to the valid range. {@code days} may be fractional. */
    public static float applyDecay(float currentEi, float decayPerDay, double days) {
        if (days <= 0.0) {
            return clamp(currentEi);
        }
        return clamp(currentEi - (float) (decayPerDay * days));
    }

    /**
     * Increments an index by an accumulation delta scaled by a config rate multiplier and a
     * hard cap. Never exceeds the cap regardless of input (fairness/hardcap guarantee).
     */
    public static float accumulate(float currentEi, float rawDelta, float rateMultiplier, float hardCap) {
        float capped = Math.min(hardCap, MAX_EI);
        float next = currentEi + rawDelta * rateMultiplier;
        if (next > capped) {
            return capped;
        }
        return Math.max(MIN_EI, next);
    }

    public static float clamp(float ei) {
        if (ei < MIN_EI) return MIN_EI;
        return Math.min(ei, MAX_EI);
    }
}
