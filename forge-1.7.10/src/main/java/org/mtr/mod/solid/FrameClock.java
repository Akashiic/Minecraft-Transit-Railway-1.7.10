package org.mtr.mod.solid;

import org.mtr.mapping.render.FrameTimer;
import org.mtr.mod.InitClient;

/**
 * Vehicles can only be simulated in whole milliseconds. The rest is kept for the next frame, otherwise vehicles would move unevenly and fall behind the server.
 */
public final class FrameClock {

	private static long lastGameMillis;
	private static long millisElapsed;
	private static double remainingMillis;
	private static int frame;

	private static final int MILLIS_PER_TICK = 50;

	private FrameClock() {
	}

	/**
	 * Same rules as in {@link org.mtr.mod.render.MainRenderer} upstream: the time of the frame, unless the game was not rendered for a while.
	 */
	static void nextFrame() {
		final long gameMillis = InitClient.getGameMillis();
		final long gameMillisElapsed = gameMillis - lastGameMillis;
		lastGameMillis = gameMillis;
		final double frameMillis = FrameTimer.getLastFrameDuration() * MILLIS_PER_TICK;
		final double exactMillis = Math.abs(frameMillis - gameMillisElapsed) < MILLIS_PER_TICK ? frameMillis + remainingMillis : gameMillisElapsed;
		// The game time starts again when joining a world
		millisElapsed = Math.max(0, (long) Math.floor(exactMillis));
		remainingMillis = Math.max(0, exactMillis - millisElapsed);
		frame++;
	}

	public static long getMillisElapsed() {
		return millisElapsed;
	}

	/**
	 * @return the part of a millisecond that has not been simulated yet
	 */
	public static double getRemainingMillis() {
		return remainingMillis;
	}

	public static int getFrame() {
		return frame;
	}
}
