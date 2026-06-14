package com.smartmobevolution.config;

/**
 * Root configuration POJO. All tunable thresholds live here so that no business logic
 * hardcodes a magic number (see architecture rule 18.2.8). Field names are the JSON keys.
 *
 * <p>Instances are immutable in practice once loaded: {@link ConfigManager} replaces the
 * whole object on reload rather than mutating fields, so readers never see a torn state.
 */
public final class SMEConfig {

    public Evolution evolution = new Evolution();
    public Balancing balancing = new Balancing();
    public Performance performance = new Performance();
    public Debug debug = new Debug();

    public static final class Evolution {
        public float globalEvolutionRate = 1.0f;
        public float playerEvolutionRate = 1.0f;
        public float globalDecayRate = 0.01f;
        public float playerDecayRate = 0.05f;
        public int patternLockThreshold = 5;
        public int patternLockDurationDays = 7;
    }

    public static final class Balancing {
        public float maxGlobalEiNormal = 70.0f;
        public float maxGlobalEiHard = 100.0f;
        public float maxPlayerEiNormal = 80.0f;
        public float maxPlayerEiHard = 100.0f;
        public float maxGlobalEiEasy = 20.0f;
        public float maxPlayerEiEasy = 30.0f;

        public boolean enableCombatAdaptation = true;
        public boolean enableStructuralAdaptation = true;
        public boolean enableSleepDisruption = false;
        public boolean enableCoopIsolationTactics = true;
        public boolean enableRangedCountering = true;
        public boolean enableFlanking = true;
    }

    public static final class Performance {
        public float tickBudgetHardCeilingMs = 8.0f;
        public float tickBudgetSoftTargetMs = 2.0f;
        public int maxEventsPerTick = 100;
        public int maxCoordinationGroups = 20;
        public int maxGroupSize = 4;
        public boolean asyncAnalyticsEnabled = true;
    }

    public static final class Debug {
        public boolean debugOverlayDefault = false;
        public String logLevel = "INFO";
        public boolean performanceLogging = false;
    }

    /** The weighting between global and per-player evolution when a mob targets a player. */
    public static final float GLOBAL_WEIGHT = 0.4f;
    public static final float PLAYER_WEIGHT = 0.6f;
}
