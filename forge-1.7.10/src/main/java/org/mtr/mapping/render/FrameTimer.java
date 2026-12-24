package org.mtr.mapping.render;

/**
 * Minecraft 1.7.10 only has the position between two ticks, not the time between two frames.
 */
public final class FrameTimer {

	private static long lastNanoseconds;
	private static float lastFrameDuration;

	private static final float NANOSECONDS_PER_TICK = 50_000_000;
	/**
	 * Same as the maximum number of ticks that Minecraft catches up with in one frame
	 */
	private static final float MAX_DURATION = 10;

	private FrameTimer() {
	}

	public static float getLastFrameDuration() {
		return lastFrameDuration;
	}

	public static void onFrame() {
		final long nanoseconds = System.nanoTime();
		lastFrameDuration = lastNanoseconds == 0 ? 0 : Math.min(MAX_DURATION, (nanoseconds - lastNanoseconds) / NANOSECONDS_PER_TICK);
		lastNanoseconds = nanoseconds;
	}
}
