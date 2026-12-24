package org.mtr.mapping.holder;

import net.minecraft.world.EnumSkyBlock;

public enum LightType {
	SKY(EnumSkyBlock.Sky), BLOCK(EnumSkyBlock.Block);

	public final EnumSkyBlock data;

	LightType(EnumSkyBlock data) {
		this.data = data;
	}

	public static LightType getSkyMapped() {
		return SKY;
	}

	public static LightType getBlockMapped() {
		return BLOCK;
	}
}
