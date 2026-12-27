package org.mtr.mod.solid;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import org.mtr.core.data.Lift;
import org.mtr.core.data.VehicleCar;
import org.mtr.core.tool.Vector;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import org.mtr.mapping.holder.ClientWorld;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mod.client.CustomResourceLoader;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.config.Config;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.render.PositionAndRotation;
import org.mtr.mod.render.RenderLifts;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongPredicate;

/**
 * Finds the cars and lifts around the player in every frame.
 */
final class SolidCars {

	private static final Map<Key, SolidCar> CARS = new HashMap<>();
	private static final List<SolidCar> NEARBY_CARS = new ArrayList<>();
	private static final Map<List<Object>, CarShape> LIFT_SHAPES = new HashMap<>();

	private static final double RANGE = 12;
	/**
	 * The game waits for the model if the player is this close to a car
	 */
	private static final double WAIT_RANGE = 1;
	private static final int LIFT_FLOOR_RANGE = 24;
	private static final double LIFT_PADDING = 0.25;
	private static final double LIFT_DOOR_WIDTH = 0.75;
	private static final double LIFT_ROOF_THICKNESS = 0.125;

	private SolidCars() {
	}

	/**
	 * @param isNeeded vehicles that have to be found at any distance
	 */
	static void update(EntityPlayer player, LongPredicate isNeeded) {
		NEARBY_CARS.clear();
		final Vec3 position = Vec3.createVectorHelper(player.posX, player.boundingBox.minY, player.posZ);
		MinecraftClientData.getInstance().vehicles.forEach(vehicle -> updateVehicle(vehicle, position, isNeeded.test(vehicle.getId())));
		MinecraftClientData.getInstance().lifts.forEach(lift -> updateLift(lift, position, isNeeded.test(lift.getId())));
		CARS.values().removeIf(car -> car.lastFrame != FrameClock.getFrame());
	}

	/**
	 * @return all cars with a known shape that are close to the player
	 */
	static Collection<SolidCar> getNearby() {
		return NEARBY_CARS;
	}

	@Nullable
	static SolidCar get(long vehicleId, int carNumber) {
		return CARS.get(new Key(vehicleId, carNumber));
	}

	static void clear() {
		CARS.clear();
		NEARBY_CARS.clear();
	}

	private static void updateVehicle(VehicleExtension vehicle, Vec3 position, boolean isNeeded) {
		final ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<ObjectObjectImmutablePair<Vector, Vector>>>> carsAndPositions = vehicle.getSmoothedVehicleCarsAndPositions(0);
		final SolidCar[] cars = new SolidCar[carsAndPositions.size()];
		for (int i = 0; i < cars.length; i++) {
			final VehicleCar vehicleCar = carsAndPositions.get(i).left();
			final ObjectArrayList<ObjectObjectImmutablePair<Vector, Vector>> bogiePositions = carsAndPositions.get(i).right();
			if (bogiePositions.isEmpty()) {
				continue;
			}
			// The bogies can be anywhere in the car
			final Vector bogiePosition = bogiePositions.get(0).left();
			final double range = vehicleCar.getLength() * 1.5 + vehicleCar.getWidth() + RANGE;
			final boolean isNearby = square(bogiePosition.x - position.xCoord) + square(bogiePosition.y - position.yCoord) + square(bogiePosition.z - position.zCoord) < square(range);
			if (isNearby || isNeeded) {
				final ObjectArrayList<PositionAndRotation> positionsAndRotations = new ObjectArrayList<>();
				bogiePositions.forEach(positions -> positionsAndRotations.add(new PositionAndRotation(positions.left(), positions.right(), true)));
				final SolidCar car = CARS.computeIfAbsent(new Key(vehicle.getId(), i), key -> new SolidCar(key.vehicleId, key.carNumber));
				car.vehicle = vehicle;
				car.lastFrame = FrameClock.getFrame();
				car.positionAndRotation = new PositionAndRotation(positionsAndRotations, vehicleCar, vehicle.getTransportMode().hasPitchAscending || vehicle.getTransportMode().hasPitchDescending);
				car.pose = new CarPose(car.positionAndRotation.position, car.positionAndRotation.yaw, car.positionAndRotation.pitch, Math.toRadians(vehicle.persistentVehicleData.getOscillation(i).getAmount() * Config.getClient().getVehicleOscillationMultiplier()));
				if (isNearby) {
					final Vec3 localPosition = car.pose.toLocal(position);
					final boolean wait = Math.abs(localPosition.xCoord) < vehicleCar.getWidth() / 2 + WAIT_RANGE && Math.abs(localPosition.zCoord) < vehicleCar.getLength() / 2 + WAIT_RANGE && Math.abs(localPosition.yCoord) < RANGE;
					final int carNumber = i;
					CustomResourceLoader.getVehicleById(vehicle.getTransportMode(), vehicleCar.getVehicleId(), vehicleResourceDetails -> car.shape = vehicleResourceDetails.left().getSolidShape(carNumber, cars.length, wait));
					if (car.shape != null) {
						NEARBY_CARS.add(car);
					}
				}
				cars[i] = car;
			}
		}
		for (int i = 0; i < cars.length; i++) {
			if (cars[i] != null && cars[i].shape != null) {
				cars[i].updateGangways(i == 0 ? null : cars[i - 1], i == cars.length - 1 ? null : cars[i + 1]);
			}
		}
	}

	private static void updateLift(Lift lift, Vec3 position, boolean isNeeded) {
		// All floors of a lift are above each other or connected with a track
		final boolean[] isNearby = {isNeeded};
		lift.iterateFloors(liftFloor -> isNearby[0] = isNearby[0] || Math.abs(liftFloor.getPosition().getX() - position.xCoord) < LIFT_FLOOR_RANGE && Math.abs(liftFloor.getPosition().getZ() - position.zCoord) < LIFT_FLOOR_RANGE);
		final ClientWorld clientWorld = MinecraftClient.getInstance().getWorldMapped();
		if (isNearby[0] && clientWorld != null) {
			final PositionAndRotation positionAndRotation = RenderLifts.getLiftPositionAndRotation(clientWorld, lift);
			final SolidCar car = CARS.computeIfAbsent(new Key(lift.getId(), 0), key -> new SolidCar(key.vehicleId, key.carNumber));
			car.lift = lift;
			car.lastFrame = FrameClock.getFrame();
			car.positionAndRotation = positionAndRotation;
			car.pose = new CarPose(positionAndRotation.position, positionAndRotation.yaw, positionAndRotation.pitch, 0);
			car.shape = LIFT_SHAPES.computeIfAbsent(List.of(lift.getWidth(), lift.getHeight(), lift.getDepth(), lift.getIsDoubleSided()), key -> createLiftShape(lift.getWidth(), lift.getHeight(), lift.getDepth(), lift.getIsDoubleSided()));
			NEARBY_CARS.add(car);
		}
	}

	/**
	 * Same floor and doorways as in {@link RenderLifts}
	 */
	private static CarShape createLiftShape(double width, double height, double depth, boolean isDoubleSided) {
		final double x = width / 2;
		final double z = depth / 2;
		final double innerX = x - LIFT_PADDING;
		final double innerZ = z - LIFT_PADDING;
		final double roofY = height + LIFT_ROOF_THICKNESS;
		final List<SolidBox> boxes = new ArrayList<>();
		boxes.add(new SolidBox(-x, -LIFT_ROOF_THICKNESS, -z, x, 0, z));
		boxes.add(new SolidBox(-x, height, -z, x, roofY, z));
		boxes.add(new SolidBox(-x, -LIFT_ROOF_THICKNESS, -z, -innerX, roofY, z));
		boxes.add(new SolidBox(innerX, -LIFT_ROOF_THICKNESS, -z, x, roofY, z));
		boxes.add(new SolidBox(-x, 0, -z, -LIFT_DOOR_WIDTH, height, -innerZ));
		boxes.add(new SolidBox(LIFT_DOOR_WIDTH, 0, -z, x, height, -innerZ));
		final List<SolidBox> doorways = new ArrayList<>();
		doorways.add(new SolidBox(-LIFT_DOOR_WIDTH, 0, -z, LIFT_DOOR_WIDTH, 0, -innerZ));
		if (isDoubleSided) {
			boxes.add(new SolidBox(-x, 0, innerZ, -LIFT_DOOR_WIDTH, height, z));
			boxes.add(new SolidBox(LIFT_DOOR_WIDTH, 0, innerZ, x, height, z));
			doorways.add(new SolidBox(-LIFT_DOOR_WIDTH, 0, innerZ, LIFT_DOOR_WIDTH, 0, z));
		} else {
			boxes.add(new SolidBox(-x, 0, innerZ, x, height, z));
		}
		return CarShape.create(boxes, doorways, height, new SolidBox(-x, -LIFT_ROOF_THICKNESS, -z, x, roofY, z));
	}

	private static double square(double value) {
		return value * value;
	}

	private record Key(long vehicleId, int carNumber) {
	}
}
