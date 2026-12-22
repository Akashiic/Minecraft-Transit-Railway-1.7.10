package org.mtr.mapping.holder;

import net.minecraft.util.MathHelper;

/**
 * The order matches the side numbers used by Minecraft.
 */
public enum Direction {
	DOWN(0, -1, 0, Axis.Y, -1), UP(0, 1, 0, Axis.Y, -1), NORTH(0, 0, -1, Axis.Z, 2), SOUTH(0, 0, 1, Axis.Z, 0), WEST(-1, 0, 0, Axis.X, 1), EAST(1, 0, 0, Axis.X, 3);

	public final Direction data = this;
	private final int offsetX;
	private final int offsetY;
	private final int offsetZ;
	private final Axis axis;
	private final int horizontalIndex;

	private static final Direction[] HORIZONTAL = {SOUTH, WEST, NORTH, EAST};
	private static final Direction[] VALUES = values();

	Direction(int offsetX, int offsetY, int offsetZ, Axis axis, int horizontalIndex) {
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		this.offsetZ = offsetZ;
		this.axis = axis;
		this.horizontalIndex = horizontalIndex;
	}

	public static Direction convert(Direction direction) {
		return direction;
	}

	/**
	 * @param side a side number used by Minecraft
	 */
	public static Direction fromSide(int side) {
		return side < 0 ? UP : VALUES[side % VALUES.length];
	}

	public static Direction fromHorizontal(int value) {
		return HORIZONTAL[Math.floorMod(value, HORIZONTAL.length)];
	}

	public static Direction fromRotation(double rotation) {
		return fromHorizontal(MathHelper.floor_double(rotation / 90 + 0.5) & 3);
	}

	public float asRotation() {
		return (horizontalIndex & 3) * 90;
	}

	public Axis getAxis() {
		return axis;
	}

	public int getHorizontal() {
		return horizontalIndex;
	}

	public int getOffsetX() {
		return offsetX;
	}

	public int getOffsetY() {
		return offsetY;
	}

	public int getOffsetZ() {
		return offsetZ;
	}

	public Vector3i getVector() {
		return new Vector3i(offsetX, offsetY, offsetZ);
	}

	public Direction getOpposite() {
		return VALUES[ordinal() ^ 1];
	}

	public Direction rotateYClockwise() {
		if (horizontalIndex < 0) {
			throw new IllegalStateException("Unable to get Y-rotated facing of " + this);
		}
		return fromHorizontal(horizontalIndex + 1);
	}

	public Direction rotateYCounterclockwise() {
		if (horizontalIndex < 0) {
			throw new IllegalStateException("Unable to get CCW facing of " + this);
		}
		return fromHorizontal(horizontalIndex + 3);
	}
}
