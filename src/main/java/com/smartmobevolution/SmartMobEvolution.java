package com.smartmobevolution;

import com.smartmobevolution.ai.SMEGoalInjector;
import com.smartmobevolution.debug.SMEDebugCommand;
import com.smartmobevolution.mixin.MobEntityAccessor;
import com.smartmobevolution.observer.ObservedEvent;
import com.smartmobevolution.util.WeaponCategory;
import com.smartmobevolution.util.WeaponClassifier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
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
        registerLifecycle();
        registerCombatObservers();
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

    private void registerCombatObservers() {
        // Player melee attack against a hostile mob → weapon + crit fingerprint.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && entity instanceof HostileEntity) {
                SMEServices services = SMEServices.get();
                if (services != null) {
                    WeaponCategory weapon = WeaponClassifier.classify(player.getMainHandStack());
                    services.observerService().submit(
                            ObservedEvent.playerHit(player.getUuid(), weapon, isCriticalHit(player)));
                }
            }
            return ActionResult.PASS;
        });

        // Player kills a hostile mob → encounter + (approximate) combat duration.
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
            if (entity instanceof ServerPlayerEntity player && killed instanceof HostileEntity) {
                SMEServices services = SMEServices.get();
                if (services != null) {
                    services.observerService().submit(ObservedEvent.kill(player.getUuid(), estimateCombatSeconds(killed)));
                }
            }
        });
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

            // Evaluate mob coordination groups on a staggered cadence (every 5 ticks).
            if (time % 5L == 0) {
                services.coordinationService().tick(time);
            }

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

    /** Approximates vanilla critical-hit conditions for fingerprinting purposes. */
    private static boolean isCriticalHit(PlayerEntity player) {
        return player.fallDistance > 0.0F
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasVehicle()
                && !player.isSprinting();
    }

    private static float estimateCombatSeconds(LivingEntity killed) {
        // Without per-target combat timers we approximate from the mob's age in ticks, capped.
        return Math.min(30.0f, killed.age / 20.0f);
    }
}
