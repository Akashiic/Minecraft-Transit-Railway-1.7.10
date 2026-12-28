package org.mtr.mod.solid;

import net.minecraft.util.Vec3;

/**
 * A box in the coordinates of a car: X is sideways, Y is up from the rail and Z goes towards the back of the car.
 */
public final class SolidBox {

	public final double minX;
	public final double minY;
	public final double minZ;
	public final double maxX;
	public final double maxY;
	public final double maxZ;

	public SolidBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	/**
	 * @param margin positive to also find boxes that are only close to each other
	 */
	public boolean intersects(SolidBox other, double margin) {
		return maxX + margin > other.minX && minX - margin < other.maxX && maxY + margin > other.minY && minY - margin < other.maxY && maxZ + margin > other.minZ && minZ - margin < other.maxZ;
	}

	public boolean containsHorizontally(double x, double z, double margin) {
		return x > minX - margin && x < maxX + margin && z > minZ - margin && z < maxZ + margin;
	}

	/**
	 * @return how far a line can go before it enters the box, from 0 (start) to 1 (end), or 1 if it does not touch it or starts inside of it
	 */
	double trace(Vec3 start, Vec3 end) {
		final double[] starts = {start.xCoord, start.yCoord, start.zCoord};
		final double[] ends = {end.xCoord, end.yCoord, end.zCoord};
		final double[] mins = {minX, minY, minZ};
		final double[] maxs = {maxX, maxY, maxZ};
		double enter = 0;
		double exit = 1;
		for (int i = 0; i < 3; i++) {
			final double length = ends[i] - starts[i];
			if (length == 0) {
				if (starts[i] <= mins[i] || starts[i] >= maxs[i]) {
					return 1;
				}
			} else {
				final double distance1 = (mins[i] - starts[i]) / length;
				final double distance2 = (maxs[i] - starts[i]) / length;
				enter = Math.max(enter, Math.min(distance1, distance2));
				exit = Math.min(exit, Math.max(distance1, distance2));
			}
		}
		return enter > 0 && enter < exit ? enter : 1;
	}

	@Override
	public String toString() {
		return String.format("[%.3f %.3f %.3f, %.3f %.3f %.3f]", minX, minY, minZ, maxX, maxY, maxZ);
	}
}
