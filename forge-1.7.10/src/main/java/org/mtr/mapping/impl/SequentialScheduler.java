package org.mtr.mapping.impl;

import org.mtr.mapping.tool.PacketBufferSender;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * Runs tasks one after the other, even if a task schedules the next one.
 * <br>
 * {@link PacketBufferSender} schedules every part of a packet from inside the previous one. Schedulers that run a task immediately on the main thread would nest these calls, which overflows the stack for a packet with thousands of parts.
 */
public final class SequentialScheduler implements Consumer<Runnable> {

	private boolean running;
	private final Consumer<Runnable> scheduler;
	private final Queue<Runnable> tasks = new ArrayDeque<>();

	/**
	 * @param scheduler has to run everything on the same thread
	 */
	public SequentialScheduler(Consumer<Runnable> scheduler) {
		this.scheduler = scheduler;
	}

	@Override
	public void accept(Runnable task) {
		tasks.add(task);
		if (!running) {
			running = true;
			scheduler.accept(this::runTasks);
		}
	}

	private void runTasks() {
		try {
			Runnable task = tasks.poll();
			while (task != null) {
				task.run();
				task = tasks.poll();
			}
		} finally {
			running = false;
		}
	}
}
