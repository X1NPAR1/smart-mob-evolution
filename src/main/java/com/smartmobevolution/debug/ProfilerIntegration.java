package com.smartmobevolution.debug;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A lightweight self-profiler for SME's own server-thread sections. Rather than coupling to a
 * specific Minecraft profiler API version, the mod measures its own named sections and exposes a
 * compact report (average microseconds per call) for the {@code /sme perf} command.
 *
 * <p>Measurement is opt-in and near-zero cost when a section is not measured; accumulation uses
 * atomics so it is safe to read from the command thread while the server thread writes.
 */
public final class ProfilerIntegration {

    private record Accumulator(AtomicLong totalNanos, AtomicLong count) {
        Accumulator() {
            this(new AtomicLong(), new AtomicLong());
        }
    }

    private final Map<String, Accumulator> sections = new ConcurrentHashMap<>();

    /** Times {@code body}, attributing the elapsed nanos to {@code section}. */
    public void measure(String section, Runnable body) {
        long start = System.nanoTime();
        try {
            body.run();
        } finally {
            record(section, System.nanoTime() - start);
        }
    }

    void record(String section, long nanos) {
        Accumulator acc = sections.computeIfAbsent(section, k -> new Accumulator());
        acc.totalNanos().addAndGet(nanos);
        acc.count().incrementAndGet();
    }

    /** Average microseconds per call for a section, or 0 if never measured. */
    public double averageMicros(String section) {
        Accumulator acc = sections.get(section);
        if (acc == null || acc.count().get() == 0) {
            return 0.0;
        }
        return acc.totalNanos().get() / 1000.0 / acc.count().get();
    }

    public String report() {
        if (sections.isEmpty()) {
            return "no sections measured";
        }
        StringBuilder sb = new StringBuilder();
        sections.forEach((name, acc) -> {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(name).append('=').append(String.format("%.1fus", averageMicros(name)));
        });
        return sb.toString();
    }

    public void reset() {
        sections.clear();
    }
}
