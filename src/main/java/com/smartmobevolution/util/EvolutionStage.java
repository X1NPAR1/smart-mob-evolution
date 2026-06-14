package com.smartmobevolution.util;

/**
 * Human-readable mapping of the continuous Evolution Index (0.0–100.0) onto five
 * discrete stages. Used only for display and gating; the engine itself always works
 * with the underlying float.
 */
public enum EvolutionStage {
    VANILLA(0, 0.0f, 10.0f, "Vanilla"),
    AWARE(1, 10.0f, 30.0f, "Aware"),
    ADAPTIVE(2, 30.0f, 55.0f, "Adaptive"),
    TACTICAL(3, 55.0f, 80.0f, "Tactical"),
    EVOLVED(4, 80.0f, 100.01f, "Evolved");

    private final int level;
    private final float minInclusive;
    private final float maxExclusive;
    private final String displayName;

    EvolutionStage(int level, float minInclusive, float maxExclusive, String displayName) {
        this.level = level;
        this.minInclusive = minInclusive;
        this.maxExclusive = maxExclusive;
        this.displayName = displayName;
    }

    public int level() {
        return level;
    }

    public String displayName() {
        return displayName;
    }

    /** Resolves an Evolution Index to its stage. Values are clamped to the valid range. */
    public static EvolutionStage fromIndex(float evolutionIndex) {
        for (EvolutionStage stage : values()) {
            if (evolutionIndex >= stage.minInclusive && evolutionIndex < stage.maxExclusive) {
                return stage;
            }
        }
        return evolutionIndex < VANILLA.minInclusive ? VANILLA : EVOLVED;
    }
}
