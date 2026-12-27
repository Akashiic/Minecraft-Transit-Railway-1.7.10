package org.mtr.mod.solid;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

import javax.annotation.Nullable;

/**
 * What the mixins need to know about passengers on the client.
 */
public interface RideHandler {

	/**
	 * @return whether the entity has been moved already
	 */
	boolean move(Entity entity, double x, double y, double z);

	/**
	 * @return whether the entity stands on or is inside of a vehicle
	 */
	boolean isRiding(Entity entity);

	/**
	 * @return whether the entity is inside of a vehicle, so blocks and water do not matter
	 */
	boolean isEnclosed(Entity entity);

	/**
	 * @return whether the entity is inside of a vehicle with lights
	 */
	boolean isLit(Entity entity);

	/**
	 * @return the first point between the start and the end that is in the wall of a vehicle, or {@code null}
	 */
	@Nullable
	Vec3 trace(Vec3 start, Vec3 end);
}
