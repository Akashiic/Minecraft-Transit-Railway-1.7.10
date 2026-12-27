package org.mtr.mapping.impl;

import me.eigenraven.lwjgl3ify.api.InputEvents;
import org.lwjgl.input.Keyboard;

/**
 * Characters that are typed with several keys, such as letters with accents or Chinese characters, are only sent by lwjgl3ify while text input is turned on. It adds all typed text to the keyboard events, without a key. The characters that belong to keys have to be ignored then because they would be typed twice.
 */
public final class TextInput {

	private static boolean isActive;
	private static final boolean IS_AVAILABLE = isAvailable();

	private TextInput() {
	}

	/**
	 * lwjgl3ify counts how often text input is turned on, so this only calls it when something changes.
	 */
	public static void setActive(boolean active) {
		if (IS_AVAILABLE && active != isActive) {
			isActive = active;
			if (active) {
				InputEvents.beginTextInput();
			} else {
				InputEvents.endTextInput();
			}
		}
	}

	/**
	 * @param keyCode one of the keys in {@link Keyboard}
	 * @return whether the character of a keyboard event is the text that was typed
	 */
	public static boolean isTypedText(int keyCode) {
		return !isActive || keyCode == Keyboard.KEY_NONE;
	}

	/**
	 * Old versions of lwjgl3ify do not have this feature.
	 */
	private static boolean isAvailable() {
		try {
			InputEvents.class.getMethod("beginTextInput");
			return true;
		} catch (ReflectiveOperationException | LinkageError e) {
			return false;
		}
	}
}
