package org.mtr.mapping.holder;

public final class LightmapTextureManager {

	private LightmapTextureManager() {
	}

	public static int pack(int block, int sky) {
		return block << 4 | sky << 20;
	}

	public static int getBlockLightCoordinates(int light) {
		return light >> 4 & 0xF;
	}

	public static int getSkyLightCoordinates(int light) {
		return light >> 20 & 0xF;
	}
}
