package com.smartmobevolution.data.model;

/**
 * A confirmed behavioural pattern: a player trait observed often enough to be treated as
 * stable. Pattern locks gate the stronger, more targeted adaptations and expire if the
 * pattern stops being observed.
 *
 * @param type           identifier of the pattern (e.g. {@code "SWORD_SHIELD"})
 * @param confidence     0.0–1.0 confidence the pattern is real
 * @param observations   number of supporting observations accumulated
 * @param lockedAtMillis wall-clock time the lock was first established
 * @param expiresAtMillis wall-clock time the lock lapses without re-observation
 */
public record PatternLock(String type, float confidence, int observations,
                          long lockedAtMillis, long expiresAtMillis) {

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    public PatternLock reinforce(long nowMillis, long durationMillis) {
        float newConfidence = Math.min(1.0f, confidence + 0.05f);
        return new PatternLock(type, newConfidence, observations + 1, lockedAtMillis,
                nowMillis + durationMillis);
    }
}
