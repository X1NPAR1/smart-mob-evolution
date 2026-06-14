package com.smartmobevolution.ai;

/**
 * Lightweight per-mob state machine state, stored off-class via a Fabric data attachment (never
 * by adding fields to Minecraft classes). Drives nothing on its own — it is a readable summary
 * of what an evolved mob is currently doing, used by debug tooling and the public API.
 *
 * <pre>
 * IDLE ─▶ OBSERVING ─▶ ENGAGED ─▶ ADAPTING
 *                         └────▶ COORDINATING
 * </pre>
 */
public enum MobState {
    /** Vanilla AI only — evolution below threshold or no player target. */
    IDLE,
    /** Has a player target; gathering positional context, no evolved goal active yet. */
    OBSERVING,
    /** An evolved combat goal is actively running. */
    ENGAGED,
    /** Transitioning between evolved strategies. */
    ADAPTING,
    /** Acting within a coordination group under an assigned role. */
    COORDINATING
}
