package com.smartmobevolution.analytics;

/**
 * The pure, Minecraft-free core of threat scoring. Kept separate from {@link ThreatAssessor}
 * (which gathers live entity state) so the scoring rules can be unit tested without bootstrapping
 * Minecraft.
 */
public final class ThreatScore {

    private ThreatScore() {
    }

    /**
     * Higher armour, proximity and player adaptation raise threat; low health and recent
     * pressure lower it; isolated players are slightly de-prioritised so mobs prefer grouped
     * targets (fair pressure distribution). Never returns a negative value.
     */
    public static float score(float armorWeight, float distanceThreat, float healthFraction,
                              float playerEi, boolean isolated, float pressure) {
        float base = armorWeight + distanceThreat + (playerEi / 100.0f) * 0.5f;
        base *= 0.5f + 0.5f * clampUnit(healthFraction);
        base -= pressure * 0.3f;
        if (isolated) {
            base *= 0.8f;
        }
        return Math.max(0.0f, base);
    }

    private static float clampUnit(float v) {
        if (v < 0.0f) return 0.0f;
        return Math.min(v, 1.0f);
    }
}
