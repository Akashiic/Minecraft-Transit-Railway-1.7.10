package org.mtr.mod.solid;

import net.minecraft.util.Vec3;
import org.mtr.core.data.Lift;
import org.mtr.mapping.holder.Box;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mod.client.VehicleRidingMovement;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.item.ItemDriverKey;
import org.mtr.mod.render.PositionAndRotation;
import org.mtr.mod.render.RenderVehicleHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One car of a vehicle, or a lift, that is close enough to touch the player.
 */
final class SolidCar {

	/**
	 * Doors that are less open than this are still solid.
	 */
	private static final double MIN_DOOR_VALUE = 0.25;
	private static final double MAX_LIFT_DOOR_VALUE = 0.75;
	/**
	 * Cars that are further apart than this are not connected
	 */
	private static final double MAX_GANGWAY_LENGTH = 4;
	private static final double GANGWAY_OVERLAP = 0.5;
	private static final double GANGWAY_THICKNESS = 0.25;

	final long vehicleId;
	final int carNumber;
	/**
	 * Vehicles are replaced when the server sends an update, so these always have to be the latest ones.
	 */
	@Nullable
	VehicleExtension vehicle;
	@Nullable
	Lift lift;
	/**
	 * {@code null} while the model is not loaded yet
	 */
	@Nullable
	CarShape shape;
	CarPose pose;
	/**
	 * The pose during the previous tick
	 */
	@Nullable
	CarPose previousTickPose;
	PositionAndRotation positionAndRotation;
	int lastFrame;
	/**
	 * The distance from the end of the car to the middle of the gangway, 0 if it is closed
	 */
	double gangwayLength1;
	double gangwayLength2;
	private boolean[] openDoors = {};

	SolidCar(long vehicleId, int carNumber) {
		this.vehicleId = vehicleId;
		this.carNumber = carNumber;
	}

	boolean isLitInside() {
		return lift != null || vehicle != null && vehicle.getIsOnRoute();
	}

	/**
	 * Must be called after the shapes and poses of all cars are up to date.
	 */
	void updateGangways(@Nullable SolidCar previousCar, @Nullable SolidCar nextCar) {
		gangwayLength1 = shape.gangway1 == null || previousCar == null ? 0 : getGangwayLength(previousCar, this);
		gangwayLength2 = shape.gangway2 == null || nextCar == null ? 0 : getGangwayLength(this, nextCar);
	}

	private static double getGangwayLength(SolidCar car1, SolidCar car2) {
		if (car1.shape == null || car2.shape == null || car1.shape.gangway2 == null || car2.shape.gangway1 == null) {
			return 0;
		}
		final double length = getCentre(car1, car1.shape.gangway2).distanceTo(getCentre(car2, car2.shape.gangway1));
		// At least a little bit, so that it does not count as closed
		return length > MAX_GANGWAY_LENGTH ? 0 : Math.max(length / 2, 0.01);
	}

	private static Vec3 getCentre(SolidCar car, SolidBox gangway) {
		return car.pose.toWorld((gangway.minX + gangway.maxX) / 2, gangway.minY, gangway.minZ);
	}

	/**
	 * Uses the same conditions as {@link org.mtr.mod.render.RenderVehicles} and {@link org.mtr.mod.render.RenderLifts}.
	 *
	 * @param ownPosition where the player is if they are in this car
	 */
	void updateDoors(@Nullable Vec3 ownPosition) {
		openDoors = new boolean[shape.doors.size()];
		if (vehicle != null) {
			final double doorValue = vehicle.persistentVehicleData.getDoorValue();
			final boolean canOpenDoors = vehicle.persistentVehicleData.checkCanOpenDoors();
			final boolean canUseKey = vehicle.getSpeed() == 0 && canBoardWithKey(vehicle);
			final Vector3d doorPosition = ownPosition == null ? null : VehicleRidingMovement.getDoorHoldingPosition(ownPosition);
			for (int i = 0; i < openDoors.length; i++) {
				final Box doorway = shape.doorways.get(i);
				final double blockedAmount = doorPosition == null ? 0 : RenderVehicleHelper.getDoorBlockedAmount(doorway, doorPosition.getXMapped(), doorPosition.getYMapped(), doorPosition.getZMapped());
				final double openAmount = Math.max(blockedAmount, doorValue);
				openDoors[i] = canUseKey || openAmount >= MIN_DOOR_VALUE && (blockedAmount > 0 || canOpenDoors) && RenderVehicleHelper.canOpenDoors(doorway, positionAndRotation, Math.max(blockedAmount, doorValue * 2));
			}
		} else if (lift != null && lift.hasCoolDown() && lift.getDoorValue() >= MIN_DOOR_VALUE) {
			for (int i = 0; i < openDoors.length; i++) {
				openDoors[i] = RenderVehicleHelper.canOpenDoors(shape.doorways.get(i), positionAndRotation, Math.min(lift.getDoorValue(), MAX_LIFT_DOOR_VALUE));
			}
		}
	}

	private static boolean canBoardWithKey(VehicleExtension vehicle) {
		final ItemDriverKey driverKey = VehicleRidingMovement.getValidHoldingKey(vehicle.vehicleExtraData.getDepotId());
		return driverKey != null && (driverKey.canBoardAnyVehicle || vehicle.vehicleExtraData.getIsManualAllowed());
	}

	/**
	 * @return everything that the player can touch in this car
	 */
	List<SolidBox> getSolids(SolidBox playerBox) {
		final List<SolidBox> solids = new ArrayList<>(shape.boxes);
		for (int i = 0; i < shape.doors.size(); i++) {
			final SolidBox door = shape.doors.get(i);
			// Doors do not close through the player
			if (!isDoorOpen(i) && !door.intersects(playerBox, -SolidSweep.TOLERANCE)) {
				solids.add(door);
			}
		}
		if (shape.gangway1 != null) {
			addGangway(solids, shape.gangway1, gangwayLength1, -1);
		}
		if (shape.gangway2 != null) {
			addGangway(solids, shape.gangway2, gangwayLength2, 1);
		}
		return solids;
	}

	private void addGangway(List<SolidBox> solids, SolidBox gangway, double length, int direction) {
		if (length == 0) {
			solids.add(createGangwayBox(gangway.minX, gangway.minY, gangway.maxX, gangway.maxY, gangway.minZ, -GANGWAY_THICKNESS, direction));
		} else {
			final double fullLength = length + GANGWAY_OVERLAP;
			solids.add(createGangwayBox(gangway.minX, gangway.minY - GANGWAY_THICKNESS, gangway.maxX, gangway.minY, gangway.minZ, fullLength, direction));
			solids.add(createGangwayBox(gangway.minX - GANGWAY_THICKNESS, gangway.maxY, gangway.maxX + GANGWAY_THICKNESS, gangway.maxY + GANGWAY_THICKNESS, gangway.minZ, fullLength, direction));
			solids.add(createGangwayBox(gangway.minX - GANGWAY_THICKNESS, gangway.minY - GANGWAY_THICKNESS, gangway.minX, gangway.maxY, gangway.minZ, fullLength, direction));
			solids.add(createGangwayBox(gangway.maxX, gangway.minY - GANGWAY_THICKNESS, gangway.maxX + GANGWAY_THICKNESS, gangway.maxY, gangway.minZ, fullLength, direction));
		}
	}

	private static SolidBox createGangwayBox(double minX, double minY, double maxX, double maxY, double startZ, double length, int direction) {
		final double endZ = startZ + length * direction;
		return new SolidBox(minX, minY, Math.min(startZ, endZ), maxX, maxY, Math.max(startZ, endZ));
	}

	/**
	 * @return whether the player can go through a door from here
	 */
	boolean isNearOpenDoor(SolidBox playerBox, double distance) {
		for (int i = 0; i < shape.doors.size(); i++) {
			final SolidBox door = shape.doors.get(i);
			if ((isDoorOpen(i) || door.intersects(playerBox, -SolidSweep.TOLERANCE)) && door.intersects(playerBox, distance)) {
				return true;
			}
		}
		return false;
	}

	private boolean isDoorOpen(int index) {
		return index < openDoors.length && openDoors[index];
	}

	/**
	 * @return whether a point is above, below or inside this car or its half of the gangways
	 */
	boolean containsHorizontally(double x, double z) {
		return shape.hull.containsHorizontally(x, z, 0) || isInGangway(shape.gangway1, gangwayLength1, -1, x, z) || isInGangway(shape.gangway2, gangwayLength2, 1, x, z);
	}

	private static boolean isInGangway(@Nullable SolidBox gangway, double length, int direction, double x, double z) {
		final double distance = gangway == null ? -1 : (z - gangway.minZ) * direction;
		return length > 0 && distance >= 0 && distance <= length + GANGWAY_OVERLAP && x > gangway.minX && x < gangway.maxX;
	}

	/**
	 * @param feet the position of the feet of the player
	 */
	boolean containsInside(Vec3 feet) {
		return containsHorizontally(feet.xCoord, feet.zCoord) && feet.yCoord > shape.floorY - 0.5 && feet.yCoord < shape.ceilingY;
	}
}
