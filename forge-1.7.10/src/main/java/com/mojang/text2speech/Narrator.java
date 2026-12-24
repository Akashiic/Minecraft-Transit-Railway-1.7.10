package com.mojang.text2speech;

import org.mtr.mapping.holder.ClientPlayerEntity;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.Init;

import java.io.IOException;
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
	/**
	 * Increases whenever everything that has not been said yet should be skipped.
	 */
	private int generation;
	private boolean isAvailable = true;
	/**
	 * All programs to try, in order.
	 */
	private final String[][] commands;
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
			commands = new String[][]{{"powershell", "-NoProfile", "-NonInteractive", "-Command", "[Console]::InputEncoding=[Text.Encoding]::UTF8;Add-Type -AssemblyName System.Speech;(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak([Console]::In.ReadToEnd())"}};
		} else if (operatingSystem.contains("mac")) {
			commands = new String[][]{{"say"}};
		} else {
			commands = new String[][]{{"spd-say", "--wait", "--pipe-mode"}, {"espeak-ng", "--stdin"}, {"espeak", "--stdin"}};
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
	public synchronized void say(String text, boolean interrupt) {
		if (interrupt) {
			clear();
		}
		final int textGeneration = generation;
		executorService.execute(() -> speak(text, textGeneration));
	}

	public synchronized void clear() {
		generation++;
		if (currentProcess != null) {
			currentProcess.destroy();
		}
	}

	public synchronized boolean active() {
		return isAvailable;
	}

	public void destroy() {
		clear();
		executorService.shutdownNow();
	}

	private void speak(String text, int textGeneration) {
		Exception lastException = null;
		for (final String[] command : commands) {
			try {
				if (speak(command, text, textGeneration)) {
					setAvailable(null);
					return;
				}
			} catch (InterruptedException ignored) {
				Thread.currentThread().interrupt();
				return;
			} catch (Exception e) {
				lastException = e;
			}
		}
		setAvailable(lastException == null ? new IOException("The speech program failed") : lastException);
	}

	/**
	 * @return whether the text has been said or does not have to be said anymore
	 */
	private boolean speak(String[] command, String text, int textGeneration) throws IOException, InterruptedException {
		final Process process;
		synchronized (this) {
			if (textGeneration != generation) {
				return true;
			}
			process = new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
			currentProcess = process;
		}

		IOException exception = null;
		try (final OutputStream outputStream = process.getOutputStream()) {
			outputStream.write(text.getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			// The program has already been stopped
			exception = e;
		}
		final boolean isSuccessful = process.waitFor() == 0 && exception == null;

		synchronized (this) {
			currentProcess = null;
			return isSuccessful || textGeneration != generation;
		}
	}

	/**
	 * The programs are tried again for the next text, but the player is only told about it once.
	 *
	 * @param exception the reason why no program works or {@code null} if one does
	 */
	private void setAvailable(Exception exception) {
		final boolean wasAvailable;
		synchronized (this) {
			wasAvailable = isAvailable;
			isAvailable = exception == null;
		}
		if (wasAvailable && exception != null) {
			Init.LOGGER.warn("Text to speech is not available", exception);
			MinecraftClient.getInstance().execute(() -> {
				final ClientPlayerEntity clientPlayerEntity = MinecraftClient.getInstance().getPlayerMapped();
				if (clientPlayerEntity != null) {
					clientPlayerEntity.sendMessage(new Text(TextHelper.translatable("gui.mtr.text_to_speech_unavailable").data), false);
				}
			});
		}
	}
}
