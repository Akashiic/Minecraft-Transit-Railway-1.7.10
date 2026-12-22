package org.mtr.mapping.holder;

import net.minecraft.world.WorldSettings;

import javax.annotation.Nullable;

public enum GameMode {
	NOT_SET(WorldSettings.GameType.NOT_SET), SURVIVAL(WorldSettings.GameType.SURVIVAL), CREATIVE(WorldSettings.GameType.CREATIVE), ADVENTURE(WorldSettings.GameType.ADVENTURE);

	public final WorldSettings.GameType data;

	GameMode(WorldSettings.GameType data) {
		this.data = data;
	}

	public static GameMode convert(@Nullable WorldSettings.GameType gameType) {
		for (final GameMode gameMode : values()) {
			if (gameMode.data == gameType) {
				return gameMode;
			}
		}
		return NOT_SET;
	}

	public static GameMode getSurvivalMapped() {
		return SURVIVAL;
	}

	public static GameMode getCreativeMapped() {
		return CREATIVE;
	}

	public static GameMode getAdventureMapped() {
		return ADVENTURE;
	}
}
