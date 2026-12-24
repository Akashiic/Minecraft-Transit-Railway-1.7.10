package org.mtr.mapping.holder;

import org.mtr.mapping.tool.DummyClass;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;
import java.util.Locale;

public enum OperatingSystem {
	LINUX("xdg-open"), SOLARIS("xdg-open"), WINDOWS("rundll32", "url.dll,FileProtocolHandler"), OSX("open"), UNKNOWN("xdg-open");

	public final OperatingSystem data = this;
	private final String[] command;

	OperatingSystem(String... command) {
		this.command = command;
	}

	static OperatingSystem getCurrent() {
		final String name = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
		if (name.contains("win")) {
			return WINDOWS;
		} else if (name.contains("mac")) {
			return OSX;
		} else if (name.contains("solaris") || name.contains("sunos")) {
			return SOLARIS;
		} else if (name.contains("linux") || name.contains("unix")) {
			return LINUX;
		} else {
			return UNKNOWN;
		}
	}

	public void open(String url) {
		openUri(URI.create(url));
	}

	public void open(File file) {
		openUri(file.toURI());
	}

	private void openUri(URI uri) {
		final String[] fullCommand = new String[command.length + 1];
		System.arraycopy(command, 0, fullCommand, 0, command.length);
		fullCommand[command.length] = this == LINUX && "file".equals(uri.getScheme()) ? new File(uri).getPath() : uri.toString();
		try {
			new ProcessBuilder(fullCommand).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
		} catch (Exception e) {
			try {
				Desktop.getDesktop().browse(uri);
			} catch (Exception e2) {
				DummyClass.logException(e2);
			}
		}
	}
}
