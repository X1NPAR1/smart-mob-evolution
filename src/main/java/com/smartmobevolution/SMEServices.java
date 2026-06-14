package com.smartmobevolution;

import com.smartmobevolution.ai.coordination.MobCoordinationService;
import com.smartmobevolution.analytics.AnalyticsService;
import com.smartmobevolution.analytics.ThreatAssessor;
import com.smartmobevolution.config.ConfigManager;
import com.smartmobevolution.debug.DebugOverlayService;
import com.smartmobevolution.debug.ProfilerIntegration;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.evolution.GoalWeightProvider;
import com.smartmobevolution.observer.BaseStructureObserver;
import com.smartmobevolution.observer.CoopObserver;
import com.smartmobevolution.observer.InventoryObserver;
import com.smartmobevolution.observer.MovementObserver;
import com.smartmobevolution.observer.ObserverService;
import com.smartmobevolution.performance.AsyncAnalyticsWorker;
import com.smartmobevolution.performance.GCPressureMonitor;
import com.smartmobevolution.performance.SpatialCache;
import com.smartmobevolution.performance.TickBudgetManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Composition root and service registry. Wires the services together in dependency order and
 * exposes them through a single {@code volatile} singleton set during server start and cleared
 * on stop. All server-thread code reaches the engine through {@link #get()}.
 *
 * <p>This is the only place that holds mutable static state, per architecture rule 18.2.5.
 */
public final class SMEServices {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME");

    private static volatile SMEServices instance;

    private final ConfigManager configManager;
    private final ObserverService observerService;
    private final GoalWeightProvider goalWeightProvider;
    private final EvolutionService evolutionService;
    private final AnalyticsService analyticsService;
    private final AsyncAnalyticsWorker analyticsWorker;
    private final TickBudgetManager tickBudgetManager;
    private final MobCoordinationService coordinationService;
    private final SpatialCache spatialCache;
    private final CoopObserver coopObserver;
    private final ThreatAssessor threatAssessor;
    private final MovementObserver movementObserver;
    private final InventoryObserver inventoryObserver;
    private final BaseStructureObserver baseStructureObserver;
    private final DebugOverlayService debugOverlayService;
    private final GCPressureMonitor gcPressureMonitor;
    private final ProfilerIntegration profiler;

    private volatile Thread analyticsThread;
    private volatile MinecraftServer server;

    private SMEServices(Path configDir) {
        // 1. Configuration first — everything reads thresholds from it.
        this.configManager = new ConfigManager(configDir);
        this.configManager.load();

        // 2. Lock-free observation queue.
        this.observerService = new ObserverService();

        // 3. Read-heavy weight store consumed by mob AI.
        this.goalWeightProvider = new GoalWeightProvider();

        // 4. Evolution coordinator. Difficulty caps are resolved live from the running server.
        this.evolutionService = new EvolutionService(
                configManager.get(), goalWeightProvider, this::resolveCaps);

        // 5. Analytics processing + its off-tick worker.
        this.analyticsService = new AnalyticsService(evolutionService);
        this.analyticsWorker = new AsyncAnalyticsWorker(observerService, analyticsService);

        // 6. Performance guard.
        this.tickBudgetManager = new TickBudgetManager(
                configManager.get().performance.tickBudgetHardCeilingMs,
                configManager.get().performance.tickBudgetSoftTargetMs);

        // 7. Server-thread mob coordination.
        this.coordinationService = new MobCoordinationService(
                configManager.get().performance.maxGroupSize,
                configManager.get().performance.maxCoordinationGroups);

        // 8. Spatial index, co-op tracking, threat assessment and sampled observers.
        this.spatialCache = new SpatialCache();
        this.coopObserver = new CoopObserver();
        this.threatAssessor = new ThreatAssessor(evolutionService, coopObserver);
        this.movementObserver = new MovementObserver(observerService);
        this.inventoryObserver = new InventoryObserver(observerService);
        this.baseStructureObserver = new BaseStructureObserver(observerService);

        // 9. Opt-in debug overlay broadcaster.
        this.debugOverlayService = new DebugOverlayService();

        // 10. Profiling / GC-pressure instrumentation.
        this.gcPressureMonitor = new GCPressureMonitor();
        this.profiler = new ProfilerIntegration();
    }

    public static void start(MinecraftServer server, Path configDir) {
        SMEServices services = new SMEServices(configDir);
        services.server = server;
        if (services.configManager.get().performance.asyncAnalyticsEnabled) {
            services.analyticsThread = services.startAnalyticsWithSupervision();
        }
        instance = services;
        LOGGER.info("Smart Mob Evolution services started.");
    }

    public static void stop() {
        SMEServices services = instance;
        if (services == null) {
            return;
        }
        services.analyticsWorker.stop();
        services.configManager.save();
        instance = null;
        LOGGER.info("Smart Mob Evolution services stopped.");
    }

    /** May be {@code null} when no world/server is active (e.g. main menu). */
    public static SMEServices get() {
        return instance;
    }

    private Thread startAnalyticsWithSupervision() {
        Thread thread = analyticsWorker.startThread();
        thread.setUncaughtExceptionHandler((t, e) -> {
            LOGGER.error("Analytics thread crashed; restarting.", e);
            analyticsThread = analyticsWorker.startThread();
        });
        return thread;
    }

    private EvolutionService.DifficultyCaps resolveCaps() {
        MinecraftServer s = this.server;
        Difficulty difficulty = s != null ? s.getOverworld().getDifficulty() : Difficulty.NORMAL;
        var balancing = configManager.get().balancing;
        return switch (difficulty) {
            case PEACEFUL -> EvolutionService.DifficultyCaps.PEACEFUL;
            case EASY -> new EvolutionService.DifficultyCaps(balancing.maxGlobalEiEasy, balancing.maxPlayerEiEasy);
            case NORMAL -> new EvolutionService.DifficultyCaps(balancing.maxGlobalEiNormal, balancing.maxPlayerEiNormal);
            case HARD -> new EvolutionService.DifficultyCaps(balancing.maxGlobalEiHard, balancing.maxPlayerEiHard);
        };
    }

    public ConfigManager configManager() {
        return configManager;
    }

    public ObserverService observerService() {
        return observerService;
    }

    public GoalWeightProvider goalWeightProvider() {
        return goalWeightProvider;
    }

    public EvolutionService evolutionService() {
        return evolutionService;
    }

    public TickBudgetManager tickBudgetManager() {
        return tickBudgetManager;
    }

    public MobCoordinationService coordinationService() {
        return coordinationService;
    }

    public SpatialCache spatialCache() {
        return spatialCache;
    }

    public CoopObserver coopObserver() {
        return coopObserver;
    }

    public ThreatAssessor threatAssessor() {
        return threatAssessor;
    }

    public MovementObserver movementObserver() {
        return movementObserver;
    }

    public InventoryObserver inventoryObserver() {
        return inventoryObserver;
    }

    public BaseStructureObserver baseStructureObserver() {
        return baseStructureObserver;
    }

    public DebugOverlayService debugOverlayService() {
        return debugOverlayService;
    }

    public GCPressureMonitor gcPressureMonitor() {
        return gcPressureMonitor;
    }

    public ProfilerIntegration profiler() {
        return profiler;
    }

    public MinecraftServer server() {
        return server;
    }
}
