package com.smartmobevolution.performance;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;

/**
 * Samples JVM garbage-collection activity and heap usage so the mod can report whether it is
 * staying within its GC-pressure budget. Pure {@code java.lang.management} — no Minecraft — and
 * therefore unit-testable. Sampling is cheap and done on a low cadence.
 */
public final class GCPressureMonitor {

    private long lastGcCount;
    private long lastGcTimeMs;
    private long recentGcCount;
    private long recentGcTimeMs;

    /** Takes a sample, updating the "recent" deltas since the previous sample. */
    public void sample() {
        long totalCount = 0;
        long totalTime = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            long c = bean.getCollectionCount();
            long t = bean.getCollectionTime();
            if (c > 0) {
                totalCount += c;
            }
            if (t > 0) {
                totalTime += t;
            }
        }
        recentGcCount = Math.max(0, totalCount - lastGcCount);
        recentGcTimeMs = Math.max(0, totalTime - lastGcTimeMs);
        lastGcCount = totalCount;
        lastGcTimeMs = totalTime;
    }

    /** GC collections observed since the previous sample. */
    public long recentGcCount() {
        return recentGcCount;
    }

    /** Milliseconds spent in GC since the previous sample. */
    public long recentGcTimeMs() {
        return recentGcTimeMs;
    }

    public long heapUsedMb() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
    }

    /** Test seam: count of GC beans the JVM exposes (always ≥ 0). */
    static int gcBeanCount() {
        List<GarbageCollectorMXBean> beans = ManagementFactory.getGarbageCollectorMXBeans();
        return beans.size();
    }
}
