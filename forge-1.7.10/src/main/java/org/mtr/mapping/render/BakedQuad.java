package org.mtr.mapping.render;

import net.minecraft.util.IIcon;
import org.mtr.mapping.holder.Direction;

import javax.annotation.Nullable;

/**
 * @param positions the four corners, relative to the block, counterclockwise when seen from outside
 * @param uvs       texture coordinates from 0 to 16
 * @param direction the side that is closest to the direction of the quad
 * @param cullFace  the side of the block that hides the quad if there is another block
 * @param tintIndex negative for no tint
 * @param isOnSide  whether the quad is exactly on the surface of the block
 */
public record BakedQuad(float[][] positions, float[][] uvs, IIcon icon, Direction direction, @Nullable Direction cullFace, int tintIndex, boolean shade, boolean isOnSide) {

	private static final float SHADE_UP = 1;
	private static final float SHADE_DOWN = 0.5F;
	private static final float SHADE_Z = 0.8F;
	private static final float SHADE_X = 0.6F;

	public float getShade() {
		if (!shade) {
			return 1;
		}
		return switch (direction) {
			case UP -> SHADE_UP;
			case DOWN -> SHADE_DOWN;
			case NORTH, SOUTH -> SHADE_Z;
			case WEST, EAST -> SHADE_X;
		};
	}
}
