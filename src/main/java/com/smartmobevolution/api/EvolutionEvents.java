package com.smartmobevolution.api;

import com.smartmobevolution.util.EvolutionStage;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

import java.util.UUID;

/**
 * Public Fabric events other mods can subscribe to. Currently exposes evolution stage
 * transitions for a player.
 *
 * <p><b>Threading:</b> these events are fired from the analytics thread, not the server thread.
 * Listeners that need to touch world or entity state must marshal back onto the server thread
 * (e.g. via {@code server.execute(...)}).
 */
public final class EvolutionEvents {

    private EvolutionEvents() {
    }

    /** Fired when a player's resolved evolution stage changes (either up or down). */
    @FunctionalInterface
    public interface StageChanged {
        void onStageChanged(UUID playerId, EvolutionStage from, EvolutionStage to);
    }

    public static final Event<StageChanged> STAGE_CHANGED = EventFactory.createArrayBacked(
            StageChanged.class,
            listeners -> (playerId, from, to) -> {
                for (StageChanged listener : listeners) {
                    listener.onStageChanged(playerId, from, to);
                }
            });
}
