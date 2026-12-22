package org.mtr.mapping.holder;

import net.minecraft.client.settings.GameSettings;
import org.mtr.mapping.tool.HolderBase;

public final class GameOptions extends HolderBase<GameSettings> {

	public GameOptions(GameSettings data) {
		super(data);
	}

	public KeyBinding getKeySneakMapped() {
		return new KeyBinding(data.keyBindSneak);
	}

	public KeyBinding getKeyUseMapped() {
		return new KeyBinding(data.keyBindUseItem);
	}
}
