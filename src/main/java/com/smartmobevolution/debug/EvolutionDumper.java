package com.smartmobevolution.debug;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.smartmobevolution.data.model.PatternLock;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes a human-readable JSON snapshot of the full evolution state to disk, for the
 * {@code /sme dump} command. Runs on the server thread; failures are logged, never thrown to the
 * caller.
 */
public final class EvolutionDumper {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Dump");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private EvolutionDumper() {
    }

    /** Dumps state to {@code dir}; returns the written file path, or {@code null} on failure. */
    public static Path dump(EvolutionService evo, Path dir) {
        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> global = new LinkedHashMap<>();
        global.put("global_evolution_index", evo.global().globalEvolutionIndex());
        global.put("total_encounters", evo.global().totalEncounters());
        global.put("active_days", evo.global().activeDays());
        global.put("base_archetypes", new ArrayList<>(evo.global().baseArchetypesDetected()));
        root.put("global", global);

        List<Map<String, Object>> players = new ArrayList<>();
        for (PlayerEvolutionData data : evo.allPlayers().values()) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("uuid", data.playerId().toString());
            p.put("evolution_index", data.evolutionIndex());
            p.put("encounters", data.totalTrackedEncounters());
            p.put("shield_usage_rate", data.combatProfile().shieldUsageRate());
            p.put("ranged_share", data.combatProfile().rangedShare());
            p.put("retreat_frequency", data.combatProfile().retreatFrequency());
            p.put("armor_tier", data.combatProfile().armorTier().name());
            p.put("perimeter_style", data.baseProfile().perimeterStyle().name());
            List<String> patterns = new ArrayList<>();
            for (PatternLock lock : data.patternLocks()) {
                patterns.add(lock.type() + "(" + String.format("%.2f", lock.confidence()) + ")");
            }
            p.put("patterns", patterns);
            players.add(p);
        }
        root.put("players", players);

        try {
            Files.createDirectories(dir);
            Path file = dir.resolve("sme-dump-" + LocalDateTime.now().format(STAMP) + ".json");
            Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
            LOGGER.info("Evolution state dumped to {}", file);
            return file;
        } catch (IOException e) {
            LOGGER.error("Failed to dump evolution state", e);
            return null;
        }
    }
}
