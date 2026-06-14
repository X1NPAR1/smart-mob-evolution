package com.smartmobevolution.observer;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.util.WeaponCategory;
import com.smartmobevolution.util.WeaponClassifier;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;

/**
 * Captures combat signals: which weapon a player swings at hostile mobs (and whether the swing
 * is a critical hit), and when a player kills a hostile mob. Submits the corresponding
 * {@link ObservedEvent}s to the queue without ever blocking the server thread.
 *
 * <p>The Fabric callbacks are registered once at mod init and resolve the active engine lazily,
 * so they are inert until a world (and therefore {@link SMEServices}) is running.
 */
public final class CombatObserver {

    private CombatObserver() {
    }

    public static void register() {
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

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
            if (entity instanceof ServerPlayerEntity player && killed instanceof HostileEntity) {
                SMEServices services = SMEServices.get();
                if (services != null) {
                    services.observerService().submit(ObservedEvent.kill(player.getUuid(), estimateCombatSeconds(killed)));
                }
            }
        });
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
        return Math.min(30.0f, killed.age / 20.0f);
    }
}
