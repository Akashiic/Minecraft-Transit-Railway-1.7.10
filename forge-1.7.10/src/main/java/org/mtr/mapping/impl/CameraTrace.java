package org.mtr.mapping.impl;

/**
 * Set while the client looks for the block that is in the way of the third person camera.
 */
public final class CameraTrace {

	private static Thread thread;

	private CameraTrace() {
	}

	public static void setActive(boolean active) {
		thread = active ? Thread.currentThread() : null;
	}

	public static boolean isActive() {
		return thread == Thread.currentThread();
	}
}
