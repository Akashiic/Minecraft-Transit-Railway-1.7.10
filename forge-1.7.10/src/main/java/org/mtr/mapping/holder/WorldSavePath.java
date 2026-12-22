package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class WorldSavePath extends HolderBase<String> {

	public WorldSavePath(String data) {
		super(data);
	}

	public static WorldSavePath getRootMapped() {
		return new WorldSavePath(".");
	}
}
