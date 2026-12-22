package com.mojang.text2speech;

import org.mtr.mod.Init;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Minecraft 1.7.10 does not have the narrator library of newer versions. This class has the same interface and uses the speech program of the operating system instead.
 */
public final class Narrator {

	private Process currentProcess;
	private boolean isAvailable = true;
	private final String[] command;
	private final ExecutorService executorService = Executors.newSingleThreadExecutor(runnable -> {
		final Thread thread = new Thread(runnable, "MTR Narrator");
		thread.setDaemon(true);
		return thread;
	});

	private static Narrator instance;

	private Narrator() {
		final String operatingSystem = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
		// The text is always sent as the input of the program, never as a part of the command
		if (operatingSystem.contains("win")) {
			command = new String[]{"powershell", "-NoProfile", "-NonInteractive", "-Command", "[Console]::InputEncoding=[Text.Encoding]::UTF8;Add-Type -AssemblyName System.Speech;(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak([Console]::In.ReadToEnd())"};
		} else if (operatingSystem.contains("mac")) {
			command = new String[]{"say"};
		} else {
			command = new String[]{"spd-say", "--wait", "--pipe-mode"};
		}
	}

	public static synchronized Narrator getNarrator() {
		if (instance == null) {
			instance = new Narrator();
		}
		return instance;
	}

	/**
	 * @param interrupt whether to stop everything that is being said or waiting to be said
	 */
	public void say(String text, boolean interrupt) {
		if (interrupt) {
			clear();
		}
		if (isAvailable) {
			executorService.execute(() -> speak(text));
		}
	}

	public synchronized void clear() {
		if (currentProcess != null) {
			currentProcess.destroy();
		}
	}

	public boolean active() {
		return isAvailable;
	}

	public void destroy() {
		clear();
		executorService.shutdownNow();
	}

	private void speak(String text) {
		try {
			final Process process = new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
			synchronized (this) {
				currentProcess = process;
			}
			try (final OutputStream outputStream = process.getOutputStream()) {
				outputStream.write(text.getBytes(StandardCharsets.UTF_8));
			}
			process.waitFor();
		} catch (InterruptedException ignored) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			isAvailable = false;
			Init.LOGGER.warn("Text to speech is not available", e);
		}
	}
}
