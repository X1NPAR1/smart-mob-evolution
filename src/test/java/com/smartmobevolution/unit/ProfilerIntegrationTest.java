package com.smartmobevolution.unit;

import com.smartmobevolution.debug.ProfilerIntegration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfilerIntegrationTest {

    @Test
    void measuresAndReportsSections() {
        ProfilerIntegration profiler = new ProfilerIntegration();
        profiler.measure("work", () -> {
            long sum = 0;
            for (int i = 0; i < 10_000; i++) {
                sum += i;
            }
            if (sum < 0) {
                throw new IllegalStateException();
            }
        });
        assertTrue(profiler.averageMicros("work") >= 0.0);
        assertTrue(profiler.report().contains("work"));
    }

    @Test
    void unmeasuredSectionIsZero() {
        ProfilerIntegration profiler = new ProfilerIntegration();
        assertEquals(0.0, profiler.averageMicros("never"), 1e-9);
        assertEquals("no sections measured", profiler.report());
    }

    @Test
    void resetClearsSections() {
        ProfilerIntegration profiler = new ProfilerIntegration();
        profiler.measure("a", () -> { });
        profiler.reset();
        assertEquals("no sections measured", profiler.report());
    }
}
