package com.smartmobevolution.data.codec;

import com.smartmobevolution.data.model.BaseProfile;
import com.smartmobevolution.data.model.CombatProfile;
import com.smartmobevolution.data.model.GlobalEvolutionData;
import com.smartmobevolution.data.model.PatternLock;
import com.smartmobevolution.data.migration.SchemaMigrator;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.util.ArmorTier;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.UUID;

/**
 * Serialises and deserialises the evolution data model to/from NBT. Centralising the schema
 * here keeps the model classes free of persistence concerns (single responsibility) and gives
 * the migration layer one place to reason about.
 */
public final class EvolutionNbtCodec {

    /** Current on-disk schema version. Bump when the layout changes and add a migrator. */
    public static final int SCHEMA_VERSION = 2;

    private EvolutionNbtCodec() {
    }

    public static void write(NbtCompound root, EvolutionService service) {
        root.putInt("schema_version", SCHEMA_VERSION);
        root.put("global", writeGlobal(service.global()));

        NbtList players = new NbtList();
        for (PlayerEvolutionData player : service.allPlayers().values()) {
            players.add(writePlayer(player));
        }
        root.put("players", players);
    }

    public static void read(NbtCompound root, EvolutionService service) {
        NbtCompound migrated = SchemaMigrator.migrate(root);
        if (migrated.contains("global")) {
            readGlobal(migrated.getCompound("global"), service.global());
        }
        NbtList players = migrated.getList("players", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < players.size(); i++) {
            PlayerEvolutionData player = readPlayer(players.getCompound(i));
            if (player != null) {
                service.putPlayer(player);
            }
        }
    }

    private static NbtCompound writeGlobal(GlobalEvolutionData global) {
        NbtCompound nbt = new NbtCompound();
        nbt.putFloat("global_evolution_index", global.globalEvolutionIndex());
        nbt.putLong("total_encounters", global.totalEncounters());
        nbt.putLong("active_days", global.activeDays());
        return nbt;
    }

    private static void readGlobal(NbtCompound nbt, GlobalEvolutionData global) {
        global.setGlobalEvolutionIndex(nbt.getFloat("global_evolution_index"));
        global.setTotalEncounters(nbt.getLong("total_encounters"));
        global.setActiveDays(nbt.getLong("active_days"));
    }

    private static NbtCompound writePlayer(PlayerEvolutionData player) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("player_uuid", player.playerId().toString());
        nbt.putFloat("player_evolution_index", player.evolutionIndex());
        nbt.putLong("last_online", player.lastOnlineMillis());
        nbt.putInt("encounters", player.totalTrackedEncounters());
        nbt.put("combat_profile", writeCombat(player.combatProfile()));
        nbt.put("base_profile", writeBase(player.baseProfile()));

        NbtList locks = new NbtList();
        for (PatternLock lock : player.patternLocks()) {
            locks.add(writeLock(lock));
        }
        nbt.put("pattern_locks", locks);
        return nbt;
    }

    private static PlayerEvolutionData readPlayer(NbtCompound nbt) {
        UUID id;
        try {
            id = UUID.fromString(nbt.getString("player_uuid"));
        } catch (IllegalArgumentException e) {
            return null; // Skip corrupt entries rather than aborting the whole load.
        }
        PlayerEvolutionData player = new PlayerEvolutionData(id);
        player.setEvolutionIndex(nbt.getFloat("player_evolution_index"));
        player.setLastOnlineMillis(nbt.getLong("last_online"));
        player.setTotalTrackedEncounters(nbt.getInt("encounters"));
        readCombat(nbt.getCompound("combat_profile"), player.combatProfile());
        readBase(nbt.getCompound("base_profile"), player.baseProfile());

        NbtList locks = nbt.getList("pattern_locks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < locks.size(); i++) {
            player.patternLocks().add(readLock(locks.getCompound(i)));
        }
        return player;
    }

    private static NbtCompound writeCombat(CombatProfile combat) {
        NbtCompound nbt = new NbtCompound();
        float[] shares = combat.rawWeaponShares();
        for (int i = 0; i < shares.length; i++) {
            nbt.putFloat("w" + i, shares[i]);
        }
        nbt.putFloat("shield_usage_rate", combat.shieldUsageRate());
        nbt.putFloat("critical_hit_rate", combat.criticalHitRate());
        nbt.putFloat("retreat_frequency", combat.retreatFrequency());
        nbt.putFloat("average_combat_duration", combat.averageCombatDuration());
        nbt.putFloat("kite_distance", combat.kiteDistance());
        nbt.putString("armor_tier", combat.armorTier().name());
        return nbt;
    }

    private static void readCombat(NbtCompound nbt, CombatProfile combat) {
        float[] shares = combat.rawWeaponShares();
        for (int i = 0; i < shares.length; i++) {
            shares[i] = nbt.getFloat("w" + i);
        }
        combat.setScalarState(
                nbt.getFloat("shield_usage_rate"),
                nbt.getFloat("critical_hit_rate"),
                nbt.getFloat("retreat_frequency"),
                nbt.getFloat("average_combat_duration"),
                nbt.getFloat("kite_distance"));
        combat.setArmorTier(parseArmorTier(nbt.getString("armor_tier")));
    }

    private static NbtCompound writeBase(BaseProfile base) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("perimeter_style", base.perimeterStyle().name());
        nbt.putInt("entrance_count", base.entranceCount());
        nbt.putFloat("lighting_coverage", base.lightingCoverage());
        nbt.putBoolean("height_advantage", base.heightAdvantageUsage());
        nbt.putBoolean("dormant_bed", base.dormantBedPresence());
        return nbt;
    }

    private static void readBase(NbtCompound nbt, BaseProfile base) {
        base.setPerimeterStyle(parsePerimeter(nbt.getString("perimeter_style")));
        base.setEntranceCount(nbt.getInt("entrance_count"));
        base.setLightingCoverage(nbt.getFloat("lighting_coverage"));
        base.setHeightAdvantageUsage(nbt.getBoolean("height_advantage"));
        base.setDormantBedPresence(nbt.getBoolean("dormant_bed"));
    }

    private static NbtCompound writeLock(PatternLock lock) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("type", lock.type());
        nbt.putFloat("confidence", lock.confidence());
        nbt.putInt("observations", lock.observations());
        nbt.putLong("locked_at", lock.lockedAtMillis());
        nbt.putLong("expires_at", lock.expiresAtMillis());
        return nbt;
    }

    private static PatternLock readLock(NbtCompound nbt) {
        return new PatternLock(
                nbt.getString("type"),
                nbt.getFloat("confidence"),
                nbt.getInt("observations"),
                nbt.getLong("locked_at"),
                nbt.getLong("expires_at"));
    }

    private static ArmorTier parseArmorTier(String name) {
        try {
            return ArmorTier.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ArmorTier.NONE;
        }
    }

    private static BaseProfile.PerimeterStyle parsePerimeter(String name) {
        try {
            return BaseProfile.PerimeterStyle.valueOf(name);
        } catch (IllegalArgumentException e) {
            return BaseProfile.PerimeterStyle.NONE;
        }
    }
}
