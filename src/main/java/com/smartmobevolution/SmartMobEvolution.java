package com.smartmobevolution;

import com.smartmobevolution.ai.SMEGoalInjector;
import com.smartmobevolution.debug.SMEDebugCommand;
import com.smartmobevolution.mixin.MobEntityAccessor;
import com.smartmobevolution.observer.CombatObserver;
import com.smartmobevolution.observer.SleepObserver;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.mob.MobEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Primary {@link ModInitializer}. Registers all server-side Fabric event hooks and delegates
 * every observation to {@link SMEServices}. Contains no game logic of its own — it is purely
 * the wiring between Fabric callbacks and the engine (architecture rule for the entrypoint).
 */
public final class SmartMobEvolution implements ModInitializer {

    public static final String MOD_ID = "smartmobevolution";
    public static final Logger LOGGER = LoggerFactory.getLogger("SME");

    /** In-game ticks per Minecraft day, used to schedule decay. */
    private static final long TICKS_PER_DAY = 24_000L;

    @Override
    public void onInitialize() {
        com.smartmobevolution.network.SMEPackets.registerPayloads();
        registerLifecycle();
        registerObservers();
        registerGoalInjection();
        registerTick();
        registerCommands();
        LOGGER.info("Smart Mob Evolution initialised.");
    }

    private void registerLifecycle() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            SMEServices.start(server, net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
            SMEServices services = SMEServices.get();
            if (services != null) {
                com.smartmobevolution.persistence.EvolutionPersistentState.load(server, services.evolutionService());
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            SMEServices services = SMEServices.get();
            if (services != null) {
                com.smartmobevolution.persistence.EvolutionPersistentState.markDirty(server, services.evolutionService());
            }
            SMEServices.stop();
        });
    }

    private void registerObservers() {
        // Event-driven observers register their Fabric callbacks once and resolve the engine
        // lazily. Sampled observers (movement, inventory, base, co-op) are ticked instead.
        CombatObserver.register();
        SleepObserver.register();
    }

    private void registerGoalInjection() {
        // Inject evolved goals once per mob instance as it loads. Using ENTITY_LOAD rather than
        // a mixin on initGoals() guarantees coverage of every mob subclass uniformly.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof MobEntity mob && entity instanceof MobEntityAccessor accessor) {
                SMEGoalInjector.inject(mob, accessor.sme$getGoalSelector());
            }
        });
    }

    private void registerTick() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            SMEServices services = SMEServices.get();
            if (services != null) {
                services.tickBudgetManager().onTickStart();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SMEServices services = SMEServices.get();
            if (services == null) {
                return;
            }
            long time = server.getOverworld().getTime();

            // Sampled observers and spatial index (each self-gates on its own cadence).
            services.movementObserver().tick(server, time);
            services.inventoryObserver().tick(server, time);
            services.baseStructureObserver().tick(server, time);
            services.coopObserver().tick(server, time);
            services.spatialCache().tick(server, time);

            // Evaluate mob coordination groups on a staggered cadence (every 5 ticks).
            if (time % 5L == 0) {
                services.coordinationService().tick(time);
            }

            // Broadcast the debug overlay to opted-in players (self-gates to 1 Hz).
            services.debugOverlayService().broadcast(server, services, time);

            // Apply decay once per in-game day boundary (cheap modulo check).
            if (time % TICKS_PER_DAY == 0 && time > 0) {
                services.evolutionService().applyDailyDecay(1.0);
            }
            services.tickBudgetManager().onTickEnd();
        });
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SMEDebugCommand.register(dispatcher));
    }
}
