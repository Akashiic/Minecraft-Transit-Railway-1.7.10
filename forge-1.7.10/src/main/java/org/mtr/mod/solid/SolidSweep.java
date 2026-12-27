package org.mtr.mod.solid;

import net.minecraft.util.Vec3;

import java.util.List;

/**
 * Moves a box until it touches something, with the same rules as {@link net.minecraft.entity.Entity#moveEntity(double, double, double)}: first up or down, then sideways, then the same again from one step higher.
 */
final class SolidSweep {

	/**
	 * Boxes that overlap less than this only touch each other. World coordinates are not exact after they have been rotated.
	 */
	static final double TOLERANCE = 0.001;

	private static final int STEP_ATTEMPTS = 3;

	final double x;
	final double y;
	final double z;
	final boolean hitX;
	final boolean hitZ;
	final boolean hitBelow;
	final boolean hitAbove;

	private SolidSweep(double x, double y, double z, boolean hitX, boolean hitZ, boolean hitBelow, boolean hitAbove) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.hitX = hitX;
		this.hitZ = hitZ;
		this.hitBelow = hitBelow;
		this.hitAbove = hitAbove;
	}

	boolean hitAnything() {
		return hitX || hitZ || hitBelow || hitAbove;
	}

	static SolidSweep move(SolidBox box, Vec3 movement, List<SolidBox> solids, double stepHeight, boolean onGround) {
		final double x = movement.xCoord;
		final double y = movement.yCoord;
		final double z = movement.zCoord;
		final double newY = clipY(box, y, solids);
		final SolidBox box1 = offset(box, 0, newY, 0);
		final double newX = clipX(box1, x, solids);
		final SolidBox box2 = offset(box1, newX, 0, 0);
		final double newZ = clipZ(box2, z, solids);
		final boolean hitBelow = y <= 0 && newY > y;
		final boolean hitAbove = y > 0 && newY < y;

		SolidSweep result = new SolidSweep(newX, newY, newZ, newX != x, newZ != z, hitBelow, hitAbove);
		if (onGround || hitBelow) {
			// Unlike Minecraft, also try smaller steps because the ceiling of a car can be just above the player
			double step = stepHeight;
			for (int i = 0; i < STEP_ATTEMPTS && (result.hitX || result.hitZ); i++) {
				final double stepUp = clipY(box, step, solids);
				final SolidBox stepBox1 = offset(box, 0, stepUp, 0);
				final double stepX = clipX(stepBox1, x, solids);
				final SolidBox stepBox2 = offset(stepBox1, stepX, 0, 0);
				final double stepZ = clipZ(stepBox2, z, solids);
				if (stepX * stepX + stepZ * stepZ > result.x * result.x + result.z * result.z + 1E-7) {
					final double stepDown = clipY(offset(stepBox2, 0, 0, stepZ), Math.min(0, y) - stepUp, solids);
					result = new SolidSweep(stepX, stepUp + stepDown, stepZ, stepX != x, stepZ != z, stepDown > Math.min(0, y) - stepUp, false);
				}
				step /= 2;
			}
		}
		return result;
	}

	static SolidBox offset(SolidBox box, double x, double y, double z) {
		return new SolidBox(box.minX + x, box.minY + y, box.minZ + z, box.maxX + x, box.maxY + y, box.maxZ + z);
	}

	private static double clipX(SolidBox box, double movement, List<SolidBox> solids) {
		double result = movement;
		for (final SolidBox solid : solids) {
			if (overlaps(box.minY, box.maxY, solid.minY, solid.maxY) && overlaps(box.minZ, box.maxZ, solid.minZ, solid.maxZ)) {
				result = clip(box.minX, box.maxX, solid.minX, solid.maxX, movement, result);
			}
		}
		return result;
	}

	private static double clipY(SolidBox box, double movement, List<SolidBox> solids) {
		double result = movement;
		for (final SolidBox solid : solids) {
			if (overlaps(box.minX, box.maxX, solid.minX, solid.maxX) && overlaps(box.minZ, box.maxZ, solid.minZ, solid.maxZ)) {
				result = clip(box.minY, box.maxY, solid.minY, solid.maxY, movement, result);
			}
		}
		return result;
	}

	private static double clipZ(SolidBox box, double movement, List<SolidBox> solids) {
		double result = movement;
		for (final SolidBox solid : solids) {
			if (overlaps(box.minX, box.maxX, solid.minX, solid.maxX) && overlaps(box.minY, box.maxY, solid.minY, solid.maxY)) {
				result = clip(box.minZ, box.maxZ, solid.minZ, solid.maxZ, movement, result);
			}
		}
		return result;
	}

	private static double clip(double min, double max, double solidMin, double solidMax, double movement, double result) {
		if (movement > 0 && max <= solidMin + TOLERANCE) {
			return Math.min(result, solidMin - max);
		} else if (movement < 0 && min >= solidMax - TOLERANCE) {
			return Math.max(result, solidMax - min);
		} else {
			return result;
		}
	}

	private static boolean overlaps(double min1, double max1, double min2, double max2) {
		return max1 > min2 + TOLERANCE && min1 < max2 - TOLERANCE;
	}
}
