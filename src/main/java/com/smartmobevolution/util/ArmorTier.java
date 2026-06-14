package com.smartmobevolution.util;

/**
 * Coarse armour classification, ordered from weakest to strongest. The {@code threatWeight}
 * feeds the {@link com.smartmobevolution.analytics analytics} threat model: better-armoured
 * players present a higher base threat and are weighted accordingly.
 */
public enum ArmorTier {
    NONE(0.0f),
    LEATHER(0.2f),
    GOLD(0.3f),
    IRON(0.5f),
    DIAMOND(0.8f),
    NETHERITE(1.0f);

    private final float threatWeight;

    ArmorTier(float threatWeight) {
        this.threatWeight = threatWeight;
    }

    public float threatWeight() {
        return threatWeight;
    }
}
