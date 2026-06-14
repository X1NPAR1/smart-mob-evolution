package com.smartmobevolution.data.model;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicLong;

/**
 * World-level evolution state shared by all players: the "intelligence floor" every mob
 * samples regardless of which player it is targeting.
 *
 * <p>Threading: written only by the analytics thread, read by the server thread. The
 * Evolution Index is {@code volatile}; collections are copy-on-write.
 */
public final class GlobalEvolutionData {

    private volatile float globalEvolutionIndex;
    private final AtomicLong totalEncounters = new AtomicLong();
    private volatile long activeDays;
    private final Set<String> baseArchetypesDetected = new CopyOnWriteArraySet<>();
    private final List<PatternLock> worldPatternLocks = new CopyOnWriteArrayList<>();

    public float globalEvolutionIndex() {
        return globalEvolutionIndex;
    }

    public void setGlobalEvolutionIndex(float globalEvolutionIndex) {
        this.globalEvolutionIndex = globalEvolutionIndex;
    }

    public long totalEncounters() {
        return totalEncounters.get();
    }

    public void incrementEncounters() {
        totalEncounters.incrementAndGet();
    }

    public void setTotalEncounters(long value) {
        totalEncounters.set(value);
    }

    public long activeDays() {
        return activeDays;
    }

    public void setActiveDays(long activeDays) {
        this.activeDays = activeDays;
    }

    public Set<String> baseArchetypesDetected() {
        return baseArchetypesDetected;
    }

    public List<PatternLock> worldPatternLocks() {
        return worldPatternLocks;
    }
}
