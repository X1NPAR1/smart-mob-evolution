package com.smartmobevolution.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads, validates and persists the mod configuration. Fail-safe: any parse or IO error
 * falls back to defaults rather than crashing the server (edge case 16.2 "config corrupted").
 *
 * <p>The active config is held in a {@code volatile} reference and swapped atomically on
 * reload, so concurrent readers always observe a fully-constructed object.
 */
public final class ConfigManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "smart-mob-evolution.json";

    private final Path configPath;
    private volatile SMEConfig config;

    public ConfigManager(Path configDir) {
        this.configPath = configDir.resolve(FILE_NAME);
        this.config = new SMEConfig();
    }

    /** Loads from disk, writing a default file if none exists. Never throws. */
    public void load() {
        try {
            if (Files.notExists(configPath)) {
                this.config = new SMEConfig();
                save();
                LOGGER.info("Wrote default config to {}", configPath);
                return;
            }
            String json = Files.readString(configPath, StandardCharsets.UTF_8);
            SMEConfig parsed = GSON.fromJson(json, SMEConfig.class);
            this.config = validate(parsed != null ? parsed : new SMEConfig());
            LOGGER.info("Loaded config from {}", configPath);
        } catch (IOException | JsonSyntaxException e) {
            LOGGER.error("Failed to load config, using defaults", e);
            this.config = new SMEConfig();
        }
    }

    public void save() {
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }

    public SMEConfig get() {
        return config;
    }

    /** Clamps obviously invalid values into safe ranges. Visible for testing. */
    static SMEConfig validate(SMEConfig c) {
        c.evolution.globalEvolutionRate = clampNonNegative(c.evolution.globalEvolutionRate);
        c.evolution.playerEvolutionRate = clampNonNegative(c.evolution.playerEvolutionRate);
        c.evolution.globalDecayRate = clampNonNegative(c.evolution.globalDecayRate);
        c.evolution.playerDecayRate = clampNonNegative(c.evolution.playerDecayRate);
        c.evolution.patternLockThreshold = Math.max(1, c.evolution.patternLockThreshold);
        c.evolution.patternLockDurationDays = Math.max(1, c.evolution.patternLockDurationDays);
        c.performance.tickBudgetHardCeilingMs = Math.max(1.0f, c.performance.tickBudgetHardCeilingMs);
        c.performance.tickBudgetSoftTargetMs = Math.max(0.1f, c.performance.tickBudgetSoftTargetMs);
        c.performance.maxEventsPerTick = Math.max(1, c.performance.maxEventsPerTick);
        c.performance.maxGroupSize = Math.max(2, c.performance.maxGroupSize);
        c.performance.maxCoordinationGroups = Math.max(1, c.performance.maxCoordinationGroups);
        return c;
    }

    private static float clampNonNegative(float v) {
        return v < 0.0f ? 0.0f : v;
    }
}
