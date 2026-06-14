package com.smartmobevolution.debug;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.network.DebugOverlayPayload;
import com.smartmobevolution.util.EvolutionStage;
import com.smartmobevolution.util.GoalType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side manager for the opt-in debug overlay. Tracks which players have the overlay
 * enabled and broadcasts a compact {@link DebugOverlayPayload} to them once per second. Players
 * without the client component (or with the overlay off) receive nothing.
 */
public final class DebugOverlayService {

    private static final long BROADCAST_INTERVAL = 20L;
    /** A goal counts as "active" in the overlay mask at or above this weight. */
    private static final float ACTIVE_THRESHOLD = 0.25f;

    private final Set<UUID> enabled = ConcurrentHashMap.newKeySet();

    /** Toggles the overlay for a player; returns the new enabled state. */
    public boolean toggle(UUID playerId) {
        if (enabled.remove(playerId)) {
            return false;
        }
        enabled.add(playerId);
        return true;
    }

    public boolean isEnabled(UUID playerId) {
        return enabled.contains(playerId);
    }

    public void broadcast(MinecraftServer server, SMEServices services, long time) {
        if (time % BROADCAST_INTERVAL != 0 || enabled.isEmpty()) {
            return;
        }
        float globalEi = services.evolutionService().global().globalEvolutionIndex();
        float tickCostMs = (float) services.tickBudgetManager().averageMs();

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            if (!enabled.contains(id)) {
                continue;
            }
            PlayerEvolutionData data = services.evolutionService().getPlayer(id);
            float playerEi = data != null ? data.evolutionIndex() : 0.0f;
            int stage = services.evolutionService().stageFor(id).level();
            int mask = adaptationMask(services, id);

            DebugOverlayPayload payload = new DebugOverlayPayload(
                    globalEi, playerEi, stage, tickCostMs, mask);
            ServerPlayNetworking.send(player, payload);
        }
    }

    private int adaptationMask(SMEServices services, UUID playerId) {
        int mask = 0;
        for (GoalType goal : GoalType.values()) {
            if (services.goalWeightProvider().getWeight(playerId, goal) >= ACTIVE_THRESHOLD) {
                mask |= (1 << goal.ordinal());
            }
        }
        return mask;
    }

    public void clear(UUID playerId) {
        enabled.remove(playerId);
    }

    public static EvolutionStage stageFromOrdinal(int ordinal) {
        EvolutionStage[] values = EvolutionStage.values();
        if (ordinal < 0 || ordinal >= values.length) {
            return EvolutionStage.VANILLA;
        }
        return values[ordinal];
    }
}
