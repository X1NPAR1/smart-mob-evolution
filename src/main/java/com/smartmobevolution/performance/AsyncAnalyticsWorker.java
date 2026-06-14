package com.smartmobevolution.performance;

import com.smartmobevolution.analytics.AnalyticsService;
import com.smartmobevolution.observer.ObservedEvent;
import com.smartmobevolution.observer.ObserverService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The off-tick analytics thread. Drains the observer queue in bounded batches, applies events
 * via {@link AnalyticsService}, and periodically flushes evolution recomputation. Designed so
 * that a crash here can never take down the server thread; the supervisor restarts it.
 */
public final class AsyncAnalyticsWorker implements Runnable {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Analytics");

    /** Cycle period in milliseconds (~20 cycles/second). */
    private static final long CYCLE_MILLIS = 50L;
    /** Max events drained per cycle, bounding catch-up work after a burst. */
    private static final int MAX_DRAIN_PER_CYCLE = 200;
    /** Flush recomputation roughly once per second (every 20 cycles). */
    private static final int CYCLES_PER_FLUSH = 20;

    private final ObserverService observerService;
    private final AnalyticsService analyticsService;
    private volatile boolean running = true;
    private int cyclesSinceFlush;

    public AsyncAnalyticsWorker(ObserverService observerService, AnalyticsService analyticsService) {
        this.observerService = observerService;
        this.analyticsService = analyticsService;
    }

    @Override
    public void run() {
        LOGGER.info("Analytics worker started.");
        while (running) {
            try {
                runCycle();
                Thread.sleep(CYCLE_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (RuntimeException e) {
                // Never let a single bad event kill the loop; log and continue.
                LOGGER.error("Analytics cycle failed", e);
            }
        }
        LOGGER.info("Analytics worker stopped.");
    }

    private void runCycle() {
        int processed = 0;
        ObservedEvent event;
        while (processed < MAX_DRAIN_PER_CYCLE && (event = observerService.poll()) != null) {
            analyticsService.processEvent(event);
            processed++;
        }

        if (++cyclesSinceFlush >= CYCLES_PER_FLUSH) {
            analyticsService.flushRecompute();
            cyclesSinceFlush = 0;
        }
    }

    public void stop() {
        running = false;
    }

    /** Builds and starts a daemon thread for this worker with the standard SME configuration. */
    public Thread startThread() {
        Thread thread = new Thread(this, "SME-Analytics-Thread");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY + 1);
        thread.start();
        return thread;
    }
}
