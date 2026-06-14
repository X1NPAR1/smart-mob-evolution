package com.smartmobevolution.evolution;

import com.smartmobevolution.analytics.EvolutionIndexCalculator;
import com.smartmobevolution.analytics.PatternDetector;
import com.smartmobevolution.analytics.WeightedScorer;
import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.data.model.GlobalEvolutionData;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.util.EvolutionStage;
import com.smartmobevolution.util.GoalType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Central evolution coordinator. Owns the in-memory evolution state, recomputes Evolution
 * Indices from analytics output, enforces hard caps via the active difficulty, runs results
 * through the {@link FairnessValidator}, and publishes per-player goal weights to the
 * {@link GoalWeightProvider}.
 *
 * <p>State-mutating methods are intended to be called from the analytics thread; the read
 * methods used by mob AI are lock-free.
 */
public final class EvolutionService {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Evolution");

    private final SMEConfig config;
    private final GoalWeightProvider weightProvider;
    private final FairnessValidator fairnessValidator;
    private final PatternDetector patternDetector;

    /** Supplies the current world difficulty cap multiplier; injected to stay Minecraft-free. */
    private final Supplier<DifficultyCaps> capsSupplier;

    private final GlobalEvolutionData globalData = new GlobalEvolutionData();
    private final ConcurrentHashMap<UUID, PlayerEvolutionData> players = new ConcurrentHashMap<>();

    public EvolutionService(SMEConfig config, GoalWeightProvider weightProvider,
                            Supplier<DifficultyCaps> capsSupplier) {
        this.config = config;
        this.weightProvider = weightProvider;
        this.fairnessValidator = new FairnessValidator(config);
        this.patternDetector = new PatternDetector(config);
        this.capsSupplier = capsSupplier;
    }

    public GlobalEvolutionData global() {
        return globalData;
    }

    public PlayerEvolutionData getOrCreatePlayer(UUID id) {
        return players.computeIfAbsent(id, PlayerEvolutionData::new);
    }

    public PlayerEvolutionData getPlayer(UUID id) {
        return players.get(id);
    }

    public Map<UUID, PlayerEvolutionData> allPlayers() {
        return players;
    }

    public void putPlayer(PlayerEvolutionData data) {
        players.put(data.playerId(), data);
    }

    /**
     * Recomputes a player's Evolution Index, refreshes their pattern locks, and republishes
     * their goal weights. Disabled entirely on Peaceful (caps of 0).
     */
    public void recompute(UUID playerId) {
        DifficultyCaps caps = capsSupplier.get();
        if (caps.maxPlayerEi() <= 0.0f && caps.maxGlobalEi() <= 0.0f) {
            weightProvider.clear(playerId);
            return;
        }

        PlayerEvolutionData player = getOrCreatePlayer(playerId);
        patternDetector.evaluate(player);

        // Clamp both indices to the active difficulty caps.
        player.setEvolutionIndex(Math.min(player.evolutionIndex(), caps.maxPlayerEi()));
        globalData.setGlobalEvolutionIndex(Math.min(globalData.globalEvolutionIndex(), caps.maxGlobalEi()));

        float targetingIndex = EvolutionIndexCalculator.resolveTargetingIndex(globalData, player);
        Map<GoalType, Float> raw = WeightedScorer.score(player, targetingIndex);
        Map<GoalType, Float> safe = fairnessValidator.sanitize(raw);
        weightProvider.setWeights(playerId, safe);
    }

    /** Accumulates personal EI for a combat encounter and bumps the global counter. */
    public void onCombatEncounter(UUID playerId) {
        DifficultyCaps caps = capsSupplier.get();
        PlayerEvolutionData player = getOrCreatePlayer(playerId);
        player.incrementEncounters();
        globalData.incrementEncounters();

        player.setEvolutionIndex(EvolutionIndexCalculator.accumulate(
                player.evolutionIndex(), 0.1f, config.evolution.playerEvolutionRate, caps.maxPlayerEi()));
        globalData.setGlobalEvolutionIndex(EvolutionIndexCalculator.accumulate(
                globalData.globalEvolutionIndex(), 0.05f, config.evolution.globalEvolutionRate, caps.maxGlobalEi()));
    }

    /** Applies per-day decay to global and per-player indices. */
    public void applyDailyDecay(double days) {
        globalData.setGlobalEvolutionIndex(EvolutionIndexCalculator.applyDecay(
                globalData.globalEvolutionIndex(), config.evolution.globalDecayRate, days));
        for (PlayerEvolutionData player : players.values()) {
            player.setEvolutionIndex(EvolutionIndexCalculator.applyDecay(
                    player.evolutionIndex(), config.evolution.playerDecayRate, days));
        }
    }

    public EvolutionStage stageFor(UUID playerId) {
        PlayerEvolutionData player = getPlayer(playerId);
        return EvolutionStage.fromIndex(EvolutionIndexCalculator.resolveTargetingIndex(globalData, player));
    }

    public void resetPlayer(UUID playerId) {
        players.remove(playerId);
        weightProvider.clear(playerId);
        LOGGER.info("Reset evolution data for player {}", playerId);
    }

    public void resetGlobal() {
        globalData.setGlobalEvolutionIndex(0.0f);
        globalData.setTotalEncounters(0);
        globalData.baseArchetypesDetected().clear();
        globalData.worldPatternLocks().clear();
        LOGGER.warn("Global evolution state has been reset.");
    }

    /** Snapshot of the active difficulty hard caps for global and per-player indices. */
    public record DifficultyCaps(float maxGlobalEi, float maxPlayerEi) {
        public static final DifficultyCaps PEACEFUL = new DifficultyCaps(0.0f, 0.0f);
    }
}
