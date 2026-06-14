package com.smartmobevolution.persistence;

import com.smartmobevolution.data.codec.EvolutionNbtCodec;
import com.smartmobevolution.evolution.EvolutionService;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Persists global and per-player evolution state to the overworld's {@link PersistentState}
 * store, surviving entity death, chunk unloads and server restarts. The actual NBT shaping
 * lives in {@link EvolutionNbtCodec}; this class only owns the save/load lifecycle and the
 * dirty flag.
 */
public final class EvolutionPersistentState extends PersistentState {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Persistence");
    private static final String STATE_ID = "smart_mob_evolution";

    private final EvolutionService evolutionService;

    private EvolutionPersistentState(EvolutionService evolutionService) {
        this.evolutionService = evolutionService;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        EvolutionNbtCodec.write(nbt, evolutionService);
        return nbt;
    }

    /** Loads state into {@code service} (or initialises empty state) for the running server. */
    public static void load(MinecraftServer server, EvolutionService service) {
        try {
            ServerWorld overworld = server.getOverworld();
            PersistentStateManager manager = overworld.getPersistentStateManager();
            PersistentState.Type<EvolutionPersistentState> type = new PersistentState.Type<>(
                    () -> new EvolutionPersistentState(service),
                    (nbt, registries) -> fromNbt(nbt, service),
                    null);
            manager.getOrCreate(type, STATE_ID);
            LOGGER.info("Evolution state loaded.");
        } catch (RuntimeException e) {
            LOGGER.error("Failed to load evolution state; starting fresh.", e);
        }
    }

    private static EvolutionPersistentState fromNbt(NbtCompound nbt, EvolutionService service) {
        EvolutionNbtCodec.read(nbt, service);
        return new EvolutionPersistentState(service);
    }

    /** Marks the overworld state dirty so Minecraft flushes it on the next world save. */
    public static void markDirty(MinecraftServer server, EvolutionService service) {
        try {
            ServerWorld overworld = server.getOverworld();
            PersistentStateManager manager = overworld.getPersistentStateManager();
            PersistentState.Type<EvolutionPersistentState> type = new PersistentState.Type<>(
                    () -> new EvolutionPersistentState(service),
                    (nbt, registries) -> fromNbt(nbt, service),
                    null);
            manager.getOrCreate(type, STATE_ID).markDirty();
        } catch (RuntimeException e) {
            LOGGER.error("Failed to mark evolution state dirty.", e);
        }
    }
}
