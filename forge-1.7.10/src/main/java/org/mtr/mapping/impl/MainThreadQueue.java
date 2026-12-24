package org.mtr.mapping.impl;

import org.mtr.mapping.tool.DummyClass;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Lets other threads run code on the server thread. The client already has {@link net.minecraft.client.Minecraft#func_152344_a}.
 */
public final class MainThreadQueue {

	private static volatile Thread serverThread;
	private static final ConcurrentLinkedQueue<Runnable> TASKS = new ConcurrentLinkedQueue<>();

	private MainThreadQueue() {
	}

	/**
	 * Runs immediately if called from the server thread.
	 */
	public static void executeOnServer(Runnable runnable) {
		if (Thread.currentThread() == serverThread) {
			runnable.run();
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
			try {
				runnable.run();
			} catch (Exception e) {
				DummyClass.logException(e);
			}
		}
	}

	public static void reset() {
		TASKS.clear();
		serverThread = null;
	}
}
