package com.smartmobevolution.data.migration;

import net.minecraft.nbt.NbtCompound;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Upgrades persisted NBT from older schema versions to the current one. Each step is small,
 * pure and idempotent. Unknown/newer versions are passed through untouched with a warning so a
 * downgrade never crashes the load (edge case 16.2).
 */
public final class SchemaMigrator {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Migration");

    private SchemaMigrator() {
    }

    public static NbtCompound migrate(NbtCompound data) {
        int version = data.contains("schema_version") ? data.getInt("schema_version") : 1;
        if (version < 2) {
            data = migrateV1ToV2(data);
        }
        if (version > com.smartmobevolution.data.codec.EvolutionNbtCodec.SCHEMA_VERSION) {
            LOGGER.warn("Evolution data schema {} is newer than supported {}; loading best-effort.",
                    version, com.smartmobevolution.data.codec.EvolutionNbtCodec.SCHEMA_VERSION);
        }
        return data;
    }

    /**
     * V1 → V2: the pre-versioned format stored the world index under {@code evolution_score}
     * at the root; V2 nests it under a {@code global} compound as {@code global_evolution_index}.
     */
    private static NbtCompound migrateV1ToV2(NbtCompound data) {
        if (data.contains("evolution_score") && !data.contains("global")) {
            NbtCompound global = new NbtCompound();
            global.putFloat("global_evolution_index", data.getFloat("evolution_score"));
            data.put("global", global);
            data.remove("evolution_score");
            LOGGER.info("Migrated evolution data from schema v1 to v2.");
        }
        data.putInt("schema_version", 2);
        return data;
    }
}
