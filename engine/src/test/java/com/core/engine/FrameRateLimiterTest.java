package com.core.engine;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FrameRateLimiterTest {
    private static final long ONE_SECOND = 1_000_000_000L;

    @Test
    public void capsAverageRateAt35AcrossDisplayRefreshRates() {
        for (long refreshHz : new long[]{60L, 120L, 144L}) {
            FrameRateLimiter limiter = new FrameRateLimiter();
            long vsyncPeriodNs = ONE_SECOND / refreshHz;
            int rendered = 0;
            for (long t = 0; t < 30L * ONE_SECOND; t += vsyncPeriodNs) {
                if (limiter.shouldRender(t)) rendered++;
            }
            assertEquals("frames in 30s at " + refreshHz + "Hz", 30 * FrameRateLimiter.TARGET_FPS, rendered, 2);
        }
    }

    @Test
    public void resetAllowsTheNextFrameImmediately() {
        FrameRateLimiter limiter = new FrameRateLimiter();
        assertTrue(limiter.shouldRender(0L));
        assertFalse(limiter.shouldRender(ONE_SECOND / 100L));

        limiter.reset();
        assertTrue(limiter.shouldRender(ONE_SECOND / 100L));
    }

    @Test
    public void longGapDoesNotCauseBurstCatchUp() {
        FrameRateLimiter limiter = new FrameRateLimiter();
        assertTrue(limiter.shouldRender(0L));
        long afterGap = 3L * ONE_SECOND;
        assertTrue(limiter.shouldRender(afterGap));
        // The next vsync is below the newly scheduled deadline.
        assertFalse(limiter.shouldRender(afterGap + 8_000_000L));
    }
}
