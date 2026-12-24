package org.mtr.mapping.impl;

/**
 * An immutable integer position. Used as the backing data of both {@link org.mtr.mapping.holder.BlockPos} and {@link org.mtr.mapping.holder.Vector3i}, because Minecraft 1.7.10 only has loose coordinates.
 */
public record IntPosition(int x, int y, int z) {

	public IntPosition add(int offsetX, int offsetY, int offsetZ) {
		return offsetX == 0 && offsetY == 0 && offsetZ == 0 ? this : new IntPosition(x + offsetX, y + offsetY, z + offsetZ);
	}
}
