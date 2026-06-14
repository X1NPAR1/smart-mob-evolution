package com.smartmobevolution.observer;

import com.smartmobevolution.SMEServices;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Captures when a player begins sleeping, feeding the temporal-pressure (sleep disruption)
 * adaptation. The callback is registered once at init and resolves the engine lazily.
 */
public final class SleepObserver {

    private SleepObserver() {
    }

    public static void register() {
        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof PlayerEntity player && !player.getWorld().isClient()) {
                SMEServices services = SMEServices.get();
                if (services != null) {
                    services.observerService().submit(ObservedEvent.sleep(player.getUuid()));
                }
            }
        });
    }
}
