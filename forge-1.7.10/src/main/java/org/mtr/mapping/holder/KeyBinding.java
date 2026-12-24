package org.mtr.mapping.holder;

import net.minecraft.client.settings.GameSettings;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.HolderBase;

public final class KeyBinding extends HolderBase<net.minecraft.client.settings.KeyBinding> {

	public KeyBinding(net.minecraft.client.settings.KeyBinding data) {
		super(data);
	}

	public Text getBoundKeyLocalizedText() {
		return new Text(TextData.literal(GameSettings.getKeyDisplayString(data.getKeyCode())));
	}

	/**
	 * @return whether the key is held down
	 */
	public boolean isPressed() {
		return data.getIsKeyPressed();
	}
}
