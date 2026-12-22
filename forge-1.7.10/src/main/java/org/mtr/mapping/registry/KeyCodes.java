package org.mtr.mapping.registry;

import org.lwjgl.input.Keyboard;

import java.util.HashMap;
import java.util.Map;

/**
 * Newer versions use the key codes of GLFW.
 */
final class KeyCodes {

	private static final Map<Integer, Integer> KEYS = new HashMap<>();
	private static final int FIRST_LETTER = 65;
	private static final int FIRST_KEYPAD_NUMBER = 320;

	static {
		for (char letter = 'A'; letter <= 'Z'; letter++) {
			KEYS.put(FIRST_LETTER + letter - 'A', Keyboard.getKeyIndex(String.valueOf(letter)));
		}
		for (int i = 0; i <= 9; i++) {
			KEYS.put(FIRST_KEYPAD_NUMBER + i, Keyboard.getKeyIndex("NUMPAD" + i));
		}
		KEYS.put(262, Keyboard.KEY_RIGHT);
		KEYS.put(263, Keyboard.KEY_LEFT);
		KEYS.put(264, Keyboard.KEY_DOWN);
		KEYS.put(265, Keyboard.KEY_UP);
		KEYS.put(333, Keyboard.KEY_SUBTRACT);
		KEYS.put(334, Keyboard.KEY_ADD);
	}

	private KeyCodes() {
	}

	static int fromGlfw(int key) {
		return KEYS.getOrDefault(key, Keyboard.KEY_NONE);
	}
}
