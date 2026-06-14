package com.smartmobevolution.data.model;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Per-player evolution record: the player's Evolution Index plus the behavioural profiles
 * the index is derived from.
 *
 * <p>Threading: the analytics thread is the sole writer; the server thread reads the
 * Evolution Index (a {@code volatile} field) and pattern locks (a copy-on-write list).
 * Profile objects are mutated only on the analytics thread.
 */
public final class PlayerEvolutionData {

    private final UUID playerId;
    private final CombatProfile combatProfile = new CombatProfile();
    private final BaseProfile baseProfile = new BaseProfile();
    private final List<PatternLock> patternLocks = new CopyOnWriteArrayList<>();

    private volatile float evolutionIndex;
    private volatile long lastOnlineMillis;
    private int totalTrackedEncounters;

    public PlayerEvolutionData(UUID playerId) {
        this.playerId = playerId;
        this.lastOnlineMillis = System.currentTimeMillis();
    }

    public UUID playerId() {
        return playerId;
    }

    public CombatProfile combatProfile() {
        return combatProfile;
    }

    public BaseProfile baseProfile() {
        return baseProfile;
    }

    public float evolutionIndex() {
        return evolutionIndex;
    }

    public void setEvolutionIndex(float evolutionIndex) {
        this.evolutionIndex = evolutionIndex;
    }

    public long lastOnlineMillis() {
        return lastOnlineMillis;
    }

    public void setLastOnlineMillis(long lastOnlineMillis) {
        this.lastOnlineMillis = lastOnlineMillis;
    }

    public int totalTrackedEncounters() {
        return totalTrackedEncounters;
    }

    public void incrementEncounters() {
        totalTrackedEncounters++;
    }

    public void setTotalTrackedEncounters(int totalTrackedEncounters) {
        this.totalTrackedEncounters = totalTrackedEncounters;
    }

    /** Live, thread-safe view of the player's pattern locks. */
    public List<PatternLock> patternLocks() {
        return patternLocks;
    }

    public boolean hasPattern(String type) {
        for (PatternLock lock : patternLocks) {
            if (lock.type().equals(type)) {
                return true;
            }
        }
        return false;
    }
}
