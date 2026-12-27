package org.mtr.mapping.impl;

import org.mtr.mapping.tool.DummyClass;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Lets other threads run code on the server thread. The client already has {@link net.minecraft.client.Minecraft#func_152344_a}.
 */
public final class MainThreadQueue {

	private static volatile Thread serverThread;
	private static final LinkedBlockingQueue<Runnable> TASKS = new LinkedBlockingQueue<>();

	private MainThreadQueue() {
	}

	/**
	 * Runs immediately if called from the server thread. Exceptions are only logged, as in newer versions.
	 */
	public static void executeOnServer(Runnable runnable) {
		if (Thread.currentThread() == serverThread) {
			run(runnable);
		} else {
			TASKS.add(runnable);
		}
	}

	/**
	 * Runs at the start of the next server tick.
	 */
	public static void executeNextTick(Runnable runnable) {
		TASKS.add(runnable);
	}

	/**
	 * Called from the server thread.
	 */
	public static void runServerTasks() {
		serverThread = Thread.currentThread();
		// Tasks that are added in the meantime have to wait for the next tick
		for (int i = TASKS.size(); i > 0; i--) {
			final Runnable runnable = TASKS.poll();
			if (runnable == null) {
				return;
			}
			run(runnable);
		}
	}

	/**
	 * Replaces the time that the server thread sleeps between two ticks.
	 */
	public static void waitAndRunServerTasks(long millis) throws InterruptedException {
		final long endNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis);
		long remainingNanos = endNanos - System.nanoTime();
		while (remainingNanos > 0) {
			final Runnable runnable = TASKS.poll(remainingNanos, TimeUnit.NANOSECONDS);
			if (runnable != null) {
				run(runnable);
			}
			remainingNanos = endNanos - System.nanoTime();
		}
	}

	private static void run(Runnable runnable) {
		try {
			runnable.run();
		} catch (Exception e) {
			DummyClass.logException(e);
		}
	}

	public static void reset() {
		TASKS.clear();
		serverThread = null;
	}
}
