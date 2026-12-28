package org.mtr.mod.solid;

import org.mtr.mapping.holder.Box;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The solid parts of a car, in the coordinates of the car. The same shape is used for all cars of the same type.
 */
public final class CarShape {

	/**
	 * Always solid
	 */
	final List<SolidBox> boxes;
	/**
	 * One box for each doorway, in the same order. A closed door is solid.
	 */
	final List<SolidBox> doors;
	/**
	 * The parts of the floor below the doors, only used to check if a door can open
	 */
	final List<Box> doorways;
	/**
	 * The openings towards the previous car ({@code -Z}) and the next car ({@code +Z}), {@code null} if there is no gangway
	 */
	@Nullable
	final SolidBox gangway1;
	@Nullable
	final SolidBox gangway2;
	/**
	 * Everything together
	 */
	final SolidBox hull;
	/**
	 * The lowest floor
	 */
	final double floorY;
	final double ceilingY;

	CarShape(List<SolidBox> boxes, List<SolidBox> doors, List<Box> doorways, @Nullable SolidBox gangway1, @Nullable SolidBox gangway2, SolidBox hull, double floorY, double ceilingY) {
		this.boxes = boxes;
		this.doors = doors;
		this.doorways = doorways;
		this.gangway1 = gangway1;
		this.gangway2 = gangway2;
		this.hull = hull;
		this.floorY = floorY;
		this.ceilingY = ceilingY;
	}

	/**
	 * A simple shape without gangways, where the doors are as high as the ceiling
	 */
	static CarShape create(List<SolidBox> boxes, List<SolidBox> doorways, double ceilingY, SolidBox hull) {
		return new CarShape(
				List.copyOf(boxes),
				doorways.stream().map(doorway -> new SolidBox(doorway.minX, doorway.maxY, doorway.minZ, doorway.maxX, ceilingY, doorway.maxZ)).toList(),
				doorways.stream().map(CarShape::toHolder).toList(),
				null, null, hull, 0, ceilingY
		);
	}

	static Box toHolder(SolidBox box) {
		return new Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
	}
}
