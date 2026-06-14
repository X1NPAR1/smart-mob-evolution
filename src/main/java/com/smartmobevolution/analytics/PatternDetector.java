package com.smartmobevolution.analytics;

import com.smartmobevolution.config.SMEConfig;
import com.smartmobevolution.data.model.CombatProfile;
import com.smartmobevolution.data.model.PatternLock;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.util.WeaponCategory;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Detects, reinforces and expires behavioural pattern locks for a player. A pattern becomes
 * "locked" once its supporting trait crosses a threshold for enough consecutive evaluations;
 * locks then decay if the trait stops being observed.
 *
 * <p>Runs exclusively on the analytics thread, mutating the player's pattern-lock list.
 */
public final class PatternDetector {

    public static final String PATTERN_SWORD_SHIELD = "SWORD_SHIELD";
    public static final String PATTERN_RANGED = "RANGED";
    public static final String PATTERN_RETREAT_LOW = "RETREAT_LOW";

    private final SMEConfig config;

    public PatternDetector(SMEConfig config) {
        this.config = config;
    }

    /** Evaluates the player's current profile and updates their pattern locks in place. */
    public void evaluate(PlayerEvolutionData player) {
        long now = System.currentTimeMillis();
        long durationMillis = TimeUnit.DAYS.toMillis(config.evolution.patternLockDurationDays);
        CombatProfile combat = player.combatProfile();

        // Expire stale locks first.
        List<PatternLock> locks = player.patternLocks();
        locks.removeIf(lock -> lock.isExpired(now));

        considerPattern(player, PATTERN_SWORD_SHIELD,
                combat.shieldUsageRate() > 0.6f && combat.weaponShare(WeaponCategory.SWORD) > 0.5f,
                now, durationMillis);
        considerPattern(player, PATTERN_RANGED,
                combat.rangedShare() > 0.6f,
                now, durationMillis);
        considerPattern(player, PATTERN_RETREAT_LOW,
                combat.retreatFrequency() < 0.2f && combat.kiteDistance() < 3.0f,
                now, durationMillis);
    }

    private void considerPattern(PlayerEvolutionData player, String type, boolean conditionMet,
                                 long now, long durationMillis) {
        List<PatternLock> locks = player.patternLocks();
        PatternLock existing = null;
        for (PatternLock lock : locks) {
            if (lock.type().equals(type)) {
                existing = lock;
                break;
            }
        }

        if (!conditionMet) {
            return; // Let natural expiry handle removal; we never forcibly drop a fresh lock.
        }

        if (existing == null) {
            // Seed a provisional lock; confidence grows toward 1.0 as it is reinforced.
            float seedConfidence = Math.min(1.0f, 1.0f / config.evolution.patternLockThreshold);
            locks.add(new PatternLock(type, seedConfidence, 1, now, now + durationMillis));
        } else {
            locks.remove(existing);
            locks.add(existing.reinforce(now, durationMillis));
        }
    }
}
