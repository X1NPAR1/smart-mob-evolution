package com.smartmobevolution.observer;

import com.smartmobevolution.util.ArmorClassifier;
import com.smartmobevolution.util.ArmorTier;
import com.smartmobevolution.util.WeaponCategory;
import com.smartmobevolution.util.WeaponClassifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Periodically snapshots each online player's held weapon and armour tier. Sampled rather than
 * event-driven (equipment changes are frequent and cheap to poll), at a 1 Hz cadence.
 */
public final class InventoryObserver {

    private static final long SAMPLE_INTERVAL = 20L;

    private final ObserverService observerService;

    public InventoryObserver(ObserverService observerService) {
        this.observerService = observerService;
    }

    public void tick(MinecraftServer server, long time) {
        if (time % SAMPLE_INTERVAL != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            WeaponCategory weapon = WeaponClassifier.classify(player.getMainHandStack());
            ArmorTier armor = ArmorClassifier.classify(player);
            observerService.submit(ObservedEvent.equipment(player.getUuid(), weapon, armor.ordinal()));
        }
    }
}
