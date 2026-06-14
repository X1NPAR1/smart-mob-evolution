package com.smartmobevolution.observer;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The single entry point through which all server-thread observations are submitted. It
 * enqueues events onto a lock-free queue drained by the analytics thread and is guaranteed
 * never to block the server tick (architecture rule 18.2: server thread never waits).
 *
 * <p>The queue is bounded by a soft cap; under overflow the oldest events are dropped, which
 * is acceptable — analytics is statistical and tolerant of partial data loss.
 */
public final class ObserverService {

    /** Soft cap on queued, undrained events before we start shedding load. */
    private static final int MAX_QUEUE_DEPTH = 8192;

    private final Queue<ObservedEvent> queue = new ConcurrentLinkedQueue<>();
    private final AtomicLong queued = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();

    /** Server-thread submit. Lock-free, O(1), never blocks. */
    public void submit(ObservedEvent event) {
        if (event == null) {
            return;
        }
        if (queued.get() >= MAX_QUEUE_DEPTH) {
            // Shed the oldest to bound memory; statistical accuracy is unaffected at scale.
            if (queue.poll() != null) {
                queued.decrementAndGet();
                dropped.incrementAndGet();
            }
        }
        queue.add(event);
        queued.incrementAndGet();
    }

    /** Analytics-thread poll. Returns {@code null} when the queue is empty. */
    public ObservedEvent poll() {
        ObservedEvent e = queue.poll();
        if (e != null) {
            queued.decrementAndGet();
        }
        return e;
    }

    public long droppedCount() {
        return dropped.get();
    }

    public int approxDepth() {
        return (int) queued.get();
    }
}
