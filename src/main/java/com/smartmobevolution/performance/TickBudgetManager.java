package com.smartmobevolution.performance;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Monitors the wall-clock cost of SME work each server tick and trips an emergency-throttle
 * flag if a hard ceiling is breached, letting the rest of the mod degrade to cheap,
 * vanilla-safe behaviour. Recovers automatically once costs fall back below the soft target.
 */
public final class TickBudgetManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Perf");

    private final long hardCeilingNs;
    private final long softCeilingNs;
    private final long[] recent = new long[20];
    private int recentIndex;
    private long tickStartNs;
    private final AtomicBoolean emergencyThrottle = new AtomicBoolean(false);
    private long lastWarnNs;

    public TickBudgetManager(float hardCeilingMs, float softTargetMs) {
        this.hardCeilingNs = (long) (hardCeilingMs * 1_000_000.0f);
        this.softCeilingNs = (long) (softTargetMs * 1_000_000.0f);
    }

    public void onTickStart() {
        tickStartNs = System.nanoTime();
    }

    public void onTickEnd() {
        long cost = System.nanoTime() - tickStartNs;
        recent[recentIndex] = cost;
        recentIndex = (recentIndex + 1) % recent.length;

        if (cost > hardCeilingNs) {
            if (emergencyThrottle.compareAndSet(false, true)) {
                LOGGER.warn("SME exceeded hard tick ceiling ({} ms); entering emergency throttle.",
                        cost / 1_000_000.0);
            }
        } else if (cost > softCeilingNs) {
            long now = System.nanoTime();
            if (now - lastWarnNs > 10_000_000_000L) { // rate-limit to once per 10s
                lastWarnNs = now;
                LOGGER.info("SME tick cost above soft target: {} ms (avg {} ms)",
                        cost / 1_000_000.0, averageMs());
            }
        }

        if (emergencyThrottle.get() && averageNs() < softCeilingNs / 2) {
            if (emergencyThrottle.compareAndSet(true, false)) {
                LOGGER.info("SME recovered from emergency throttle.");
            }
        }
    }

    public boolean isEmergencyThrottle() {
        return emergencyThrottle.get();
    }

    public double averageMs() {
        return averageNs() / 1_000_000.0;
    }

    private long averageNs() {
        long sum = 0;
        for (long c : recent) {
            sum += c;
        }
        return sum / recent.length;
    }
}
