package org.mtr.mapping.holder;

/**
 * The overlay for entities that take damage. This is not a texture in this version.
 */
public final class OverlayTexture {

	private static final int DEFAULT_UV = 10 << 16;

	private OverlayTexture() {
	}

	public static int getDefaultUvMapped() {
		return DEFAULT_UV;
	}
}
