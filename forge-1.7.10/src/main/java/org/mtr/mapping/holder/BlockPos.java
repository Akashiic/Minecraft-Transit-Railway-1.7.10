package org.mtr.mapping.holder;

import org.mtr.mapping.impl.IntPosition;
import org.mtr.mapping.tool.HolderBase;

public final class BlockPos extends HolderBase<IntPosition> {

	public BlockPos(IntPosition data) {
		super(data);
	}

	public BlockPos(int x, int y, int z) {
		this(new IntPosition(x, y, z));
	}

	/**
	 * The layout is the same as in newer versions: 26 bits for X, 26 bits for Z and 12 bits for Y.
	 */
	public static BlockPos fromLong(long packedPosition) {
		return new BlockPos((int) (packedPosition >> 38), (int) (packedPosition << 52 >> 52), (int) (packedPosition << 26 >> 38));
	}

	public long asLong() {
		return (getX() & 0x3FFFFFFL) << 38 | (getZ() & 0x3FFFFFFL) << 12 | getY() & 0xFFFL;
	}

	public int getX() {
		return data.x();
	}

	public int getY() {
		return data.y();
	}

	public int getZ() {
		return data.z();
	}

	public BlockPos add(int x, int y, int z) {
		return new BlockPos(data.add(x, y, z));
	}

	public BlockPos offset(Direction direction) {
		return offset(direction, 1);
	}

	public BlockPos offset(Direction direction, int distance) {
		return add(direction.getOffsetX() * distance, direction.getOffsetY() * distance, direction.getOffsetZ() * distance);
	}

	public BlockPos up() {
		return up(1);
	}

	public BlockPos up(int distance) {
		return add(0, distance, 0);
	}

	public BlockPos down() {
		return down(1);
	}

	public BlockPos down(int distance) {
		return add(0, -distance, 0);
	}

	public BlockPos north() {
		return offset(Direction.NORTH);
	}

	public BlockPos east() {
		return offset(Direction.EAST);
	}

	public BlockPos south() {
		return offset(Direction.SOUTH);
	}

	public BlockPos west() {
		return offset(Direction.WEST);
	}

	public int getManhattanDistance(Vector3i vector) {
		return Math.abs(getX() - vector.getX()) + Math.abs(getY() - vector.getY()) + Math.abs(getZ() - vector.getZ());
	}

	public String toShortString() {
		return getX() + ", " + getY() + ", " + getZ();
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof BlockPos blockPos && data.equals(blockPos.data);
	}

	@Override
	public int hashCode() {
		return data.hashCode();
	}

	@Override
	public String toString() {
		return "BlockPos{x=" + getX() + ", y=" + getY() + ", z=" + getZ() + "}";
	}
}
