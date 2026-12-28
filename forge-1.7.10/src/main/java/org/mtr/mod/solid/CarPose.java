package org.mtr.mod.solid;

import net.minecraft.util.Vec3;
import org.mtr.core.tool.Vector;

/**
 * Where a car is. The angles are the same as in {@link org.mtr.mod.render.PositionAndRotation}, but without the light and without rounding to {@code float}.
 */
public final class CarPose {

	public final double x;
	public final double y;
	public final double z;
	public final double yaw;
	private final double sinYaw;
	private final double cosYaw;
	private final double sinPitch;
	private final double cosPitch;
	private final double sinRoll;
	private final double cosRoll;

	/**
	 * @param roll the swinging of the car, which only changes how the car is drawn
	 */
	public CarPose(Vector position, double yaw, double pitch, double roll) {
		x = position.x;
		y = position.y;
		z = position.z;
		this.yaw = yaw;
		sinYaw = Math.sin(yaw);
		cosYaw = Math.cos(yaw);
		sinPitch = Math.sin(pitch);
		cosPitch = Math.cos(pitch);
		sinRoll = Math.sin(roll);
		cosRoll = Math.cos(roll);
	}

	public Vec3 toWorld(double localX, double localY, double localZ) {
		final double newY = localY * cosPitch + localZ * sinPitch;
		final double newZ = localZ * cosPitch - localY * sinPitch;
		return Vec3.createVectorHelper(x + localX * cosYaw + newZ * sinYaw, y + newY, z + newZ * cosYaw - localX * sinYaw);
	}

	public Vec3 toWorld(Vec3 local) {
		return toWorld(local.xCoord, local.yCoord, local.zCoord);
	}

	/**
	 * Same as {@link #toWorld(Vec3)}, but for the car as it is drawn.
	 */
	public Vec3 toWorldWithRoll(Vec3 local) {
		return toWorld(local.xCoord * cosRoll - local.yCoord * sinRoll, local.xCoord * sinRoll + local.yCoord * cosRoll, local.zCoord);
	}

	public Vec3 toLocal(double worldX, double worldY, double worldZ) {
		final double offsetX = worldX - x;
		final double offsetY = worldY - y;
		final double offsetZ = worldZ - z;
		final double newZ = offsetZ * cosYaw + offsetX * sinYaw;
		return Vec3.createVectorHelper(offsetX * cosYaw - offsetZ * sinYaw, offsetY * cosPitch - newZ * sinPitch, newZ * cosPitch + offsetY * sinPitch);
	}

	public Vec3 toLocal(Vec3 world) {
		return toLocal(world.xCoord, world.yCoord, world.zCoord);
	}

	/**
	 * Movements only turn with the car. If they were tilted as well, gravity would push passengers down along a slope.
	 */
	public Vec3 movementToLocal(double worldX, double worldY, double worldZ) {
		return Vec3.createVectorHelper(worldX * cosYaw - worldZ * sinYaw, worldY, worldZ * cosYaw + worldX * sinYaw);
	}

	public Vec3 movementToWorld(double localX, double localY, double localZ) {
		return Vec3.createVectorHelper(localX * cosYaw + localZ * sinYaw, localY, localZ * cosYaw - localX * sinYaw);
	}
}
