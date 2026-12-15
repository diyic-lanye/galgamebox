package com.core.engine;

/**
 * Rate-limits host-driven frame callbacks to approximately 35 frames per second.
 *
 * <p>Several Java hosts are driven by a Choreographer callback that normally runs at the
 * display refresh rate. The limiter keeps those hosts from submitting more than the target
 * number of frames on average while leaving the exact callback timing to the display. It is
 * intentionally a small, self-contained helper so each host's lifecycle decides when to
 * reset it (pause/resume, surface replacement, engine recreation).
 */
public final class FrameRateLimiter {
    public static final int TARGET_FPS = 35;
    private static final long FRAME_PERIOD_NS = 1_000_000_000L / TARGET_FPS;

    private boolean initialized;
    private long nextDeadlineNs;

    /**
     * Returns true when the host should advance and present a frame for this vsync.
     * False means the callback may return after posting the next frame callback.
     */
    public boolean shouldRender(long frameTimeNs) {
        if (!initialized) {
            initialized = true;
            nextDeadlineNs = frameTimeNs + FRAME_PERIOD_NS;
            return true;
        }
        if (frameTimeNs < nextDeadlineNs) {
            return false;
        }
        if (frameTimeNs - nextDeadlineNs > FRAME_PERIOD_NS) {
            // The loop was suspended or otherwise missed several periods. Do not burst to
            // catch up; start a fresh window from the current frame.
            nextDeadlineNs = frameTimeNs + FRAME_PERIOD_NS;
        } else {
            // Advance from the scheduled deadline rather than the actual frame time so
            // the long-term average remains the target on vsync-quantized displays.
            nextDeadlineNs += FRAME_PERIOD_NS;
        }
        return true;
    }

    public void reset() {
        initialized = false;
        nextDeadlineNs = 0L;
    }
}
