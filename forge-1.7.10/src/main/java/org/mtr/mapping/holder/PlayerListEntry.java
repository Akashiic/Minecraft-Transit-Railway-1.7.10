package org.mtr.mapping.holder;

import net.minecraft.world.WorldSettings;
import org.mtr.mapping.tool.HolderBase;

public final class PlayerListEntry extends HolderBase<WorldSettings.GameType> {

	public PlayerListEntry(WorldSettings.GameType data) {
		super(data);
	}

	public GameMode getGameMode() {
		return GameMode.convert(data);
	}
}
