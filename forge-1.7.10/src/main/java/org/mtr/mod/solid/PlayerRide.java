package org.mtr.mod.solid;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lets the player walk on and in vehicles.
 * <br>
 * While the player touches a car, only their position relative to the car is stored. Every tick, Minecraft moves the player as usual (same speed, jumps and sneaking), but against the walls and the floor of the car instead of blocks.
 * Every frame, the player is placed at that position in the car, right after the car has moved. Because the car and the camera always move together, there is no shaking.
 */
public final class PlayerRide implements RideHandler {

	public static final PlayerRide INSTANCE = new PlayerRide();

	private EntityClientPlayerMP player;
	/**
	 * The car the player stands on or is inside of
	 */
	@Nullable
	private SolidCar car;
	/**
	 * The position of the feet in the car during the previous and the current tick
	 */
	private Vec3 previousLocalPosition;
	private Vec3 localPosition;
	private double previousEyeHeight;
	private double eyeHeight;
	private CarPose placedPose;
	/**
	 * Where the player was placed during this tick. If they are somewhere else, the server has teleported them.
	 */
	private Vec3 tickPosition;
	private int missingFrames;
	private boolean isMovingWithBlocks;
	private int nextStepDistance;
	/**
	 * Vehicles that the player goes through until they are outside, for example after being crushed against a wall
	 */
	private final Set<Long> ignoredVehicles = new HashSet<>();

	private static final double PLAYER_HALF_WIDTH = 0.3;
	private static final double PLAYER_HEIGHT = 1.8;
	private static final double MAX_MOVEMENT = 8;
	private static final double SEARCH_MARGIN = 1.5;
	private static final double DOOR_MARGIN = 0.7;
	/**
	 * Overlapping more than this means that the player was crushed
	 */
	private static final double MAX_OVERLAP = 0.05;
	/**
	 * How far a passing train pushes players sideways instead of taking them with it
	 */
	private static final double MAX_SIDE_OVERLAP = 0.4;
	/**
	 * How high a player can jump without leaving the roof
	 */
	private static final double JUMP_HEIGHT = 3;
	private static final double SNEAK_STEP = 0.05;
	private static final double SUPPORT_DISTANCE = 0.06;
	private static final int MAX_MISSING_FRAMES = 5;

	private PlayerRide() {
	}

	public long getVehicleId() {
		return car == null ? 0 : car.vehicleId;
	}

	public int getCarNumber() {
		return car == null ? 0 : car.carNumber;
	}

	@Nullable
	SolidCar getCar() {
		return car;
	}

	/**
	 * @return the position of the feet in the car, or {@code null}
	 */
	@Nullable
	public Vec3 getLocalPosition() {
		return car == null ? null : localPosition;
	}

	/**
	 * Leaves the vehicle, no matter if there is a door.
	 */
	public void dismount() {
		if (car != null) {
			ignoredVehicles.add(car.vehicleId);
			detach(false);
		}
	}

	/**
	 * Has to be called at the start of each frame, after the vehicles have been simulated.
	 */
	void onFrame(EntityClientPlayerMP newPlayer, float partialTicks) {
		if (player != newPlayer) {
			player = newPlayer;
			car = null;
			ignoredVehicles.clear();
		}
		if (car != null) {
			if (car.lastFrame != FrameClock.getFrame() || car.shape == null) {
				// Vehicles can be missing for a moment while they are updated
				missingFrames++;
				if (missingFrames > MAX_MISSING_FRAMES) {
					detach(false);
				}
			} else {
				missingFrames = 0;
				followCar(partialTicks);
			}
		}
	}

	private void followCar(float partialTicks) {
		double turn = wrapRadians(car.pose.yaw - placedPose.yaw);
		if (Math.abs(turn) > Math.PI / 2) {
			// The vehicle has changed its direction. The cars are still at the same places, but the front is now the back.
			changeCarAt(placedPose.toWorld(localPosition), placedPose.toWorld(previousLocalPosition));
			turn = 0;
		}

		final Vec3 oldPosition = placedPose.toWorld(localPosition);
		final Vec3 newPosition = car.pose.toWorld(localPosition);
		turnPlayer(turn);
		// These are used for the cape, which would otherwise fly away
		final double offsetX = newPosition.xCoord - oldPosition.xCoord;
		final double offsetY = newPosition.yCoord - oldPosition.yCoord;
		final double offsetZ = newPosition.zCoord - oldPosition.zCoord;
		player.field_71091_bM += offsetX;
		player.field_71094_bP += offsetX;
		player.field_71096_bN += offsetY;
		player.field_71095_bQ += offsetY;
		player.field_71097_bO += offsetZ;
		player.field_71085_bR += offsetZ;
		placedPose = car.pose;

		place(car.pose.toWorldWithRoll(Vec3.createVectorHelper(
				interpolate(previousLocalPosition.xCoord, localPosition.xCoord, partialTicks),
				interpolate(previousLocalPosition.yCoord, localPosition.yCoord, partialTicks),
				interpolate(previousLocalPosition.zCoord, localPosition.zCoord, partialTicks)
		)), interpolate(previousEyeHeight, eyeHeight, partialTicks));
	}

	private void changeCarAt(Vec3 position, Vec3 previousPosition) {
		SolidCar newCar = car;
		for (final SolidCar nearbyCar : SolidCars.getNearby()) {
			final Vec3 newLocalPosition = nearbyCar.pose.toLocal(position);
			if (nearbyCar.vehicleId == car.vehicleId && nearbyCar.shape.hull.containsHorizontally(newLocalPosition.xCoord, newLocalPosition.zCoord, 0)) {
				newCar = nearbyCar;
			}
		}
		final Vec3 newLocalPosition = newCar.pose.toLocal(position);
		if (newCar.shape.hull.containsHorizontally(newLocalPosition.xCoord, newLocalPosition.zCoord, SEARCH_MARGIN)) {
			car = newCar;
			localPosition = newLocalPosition;
			previousLocalPosition = newCar.pose.toLocal(previousPosition);
		}
		placedPose = car.pose;
	}

	private void turnPlayer(double turn) {
		if (turn != 0) {
			final float degrees = (float) -Math.toDegrees(turn);
			player.rotationYaw += degrees;
			player.prevRotationYaw += degrees;
			player.renderYawOffset += degrees;
			player.prevRenderYawOffset += degrees;
			player.rotationYawHead += degrees;
			player.prevRotationYawHead += degrees;
			player.renderArmYaw += degrees;
			player.prevRenderArmYaw += degrees;
			final double sin = Math.sin(turn);
			final double cos = Math.cos(turn);
			final double motionX = player.motionX;
			player.motionX = motionX * cos + player.motionZ * sin;
			player.motionZ = player.motionZ * cos - motionX * sin;
		}
	}

	/**
	 * Has to be called before Minecraft starts a tick.
	 */
	void onTickStart() {
		if (player == null) {
			return;
		}

		if (car != null && (player.isDead || player.ridingEntity != null || player.noClip || player.isPlayerSleeping())) {
			detach(false);
		}
		SolidCars.getNearby().forEach(nearbyCar -> nearbyCar.updateDoors(nearbyCar == car ? localPosition : null));
		final Vec3 feet = getFeet();
		ignoredVehicles.removeIf(vehicleId -> SolidCars.getNearby().stream().noneMatch(nearbyCar -> nearbyCar.vehicleId == vehicleId && nearbyCar.shape.hull.intersects(createBox(nearbyCar.pose.toLocal(feet)), 0)));

		if (car != null) {
			tickPosition = car.pose.toWorld(localPosition);
			place(tickPosition, eyeHeight);
			previousLocalPosition = localPosition;
			// Tunnels and bridges can be too low for players on the roof
			if (!car.containsInside(localPosition) && !player.worldObj.getCollidingBoundingBoxes(player, player.boundingBox.contract(MAX_OVERLAP, MAX_OVERLAP, MAX_OVERLAP)).isEmpty()) {
				if (car.previousTickPose != null) {
					place(car.previousTickPose.toWorld(localPosition), eyeHeight);
				}
				dismount();
			}
		}
	}

	/**
	 * Has to be called after Minecraft has finished a tick.
	 */
	void onTickEnd() {
		if (player != null && car != null) {
			checkTeleport();
			previousEyeHeight = eyeHeight;
			eyeHeight = getEyeHeight();
		}
		SolidCars.getNearby().forEach(nearbyCar -> nearbyCar.previousTickPose = nearbyCar.pose);
	}

	/**
	 * Replaces the movement of Minecraft while the player is close to a vehicle.
	 */
	@Override
	public boolean move(Entity entity, double x, double y, double z) {
		if (entity != player || isMovingWithBlocks || player.noClip || player.ridingEntity != null) {
			return false;
		}
		if (car != null) {
			checkTeleport();
		}
		if (car != null && isEnclosed()) {
			moveInside(x, y, z);
			return true;
		} else {
			return moveNearVehicles(x, y, z);
		}
	}

	/**
	 * @return whether the player cannot touch any blocks because the car is between them
	 */
	private boolean isEnclosed() {
		return car.containsInside(localPosition) && !car.isNearOpenDoor(createBox(localPosition), DOOR_MARGIN);
	}

	private void moveInside(double x, double y, double z) {
		final Vec3 movement = car.pose.movementToLocal(x, y, z);
		final SolidBox box = createBox(localPosition);
		final SolidSweep sweep = SolidSweep.move(box, movement, car.getSolids(box), player.stepHeight, player.onGround);
		player.ySize *= 0.4F;
		localPosition = localPosition.addVector(sweep.x, sweep.y, sweep.z);
		player.onGround = sweep.hitBelow;
		player.isCollidedHorizontally = sweep.hitX || sweep.hitZ;
		player.isCollidedVertically = sweep.hitBelow || sweep.hitAbove;
		player.isCollided = player.isCollidedHorizontally || player.isCollidedVertically;
		player.fallDistance = sweep.hitBelow ? 0 : Math.max(0, player.fallDistance - (float) sweep.y);
		stopMotion(car, sweep);
		changeCarInGangway();
		placeAfterMoving();
		playStepSound(sweep.x, sweep.z);
	}

	/**
	 * For everywhere else: next to a vehicle, on the roof, or in an open door. The player can touch cars and blocks at the same time.
	 */
	private boolean moveNearVehicles(double x, double y, double z) {
		final Vec3 feet = getFeet();
		final List<SolidCar> cars = new ArrayList<>();
		if (car != null) {
			cars.add(car);
		}
		for (final SolidCar nearbyCar : SolidCars.getNearby()) {
			if (nearbyCar != car && (car == null || nearbyCar.vehicleId == car.vehicleId) && !ignoredVehicles.contains(nearbyCar.vehicleId) && nearbyCar.shape.hull.intersects(createBox(nearbyCar.pose.toLocal(feet)), getMovedDistance(nearbyCar, feet) + SEARCH_MARGIN)) {
				cars.add(nearbyCar);
			}
		}
		if (cars.isEmpty()) {
			return false;
		}

		final boolean wasOnGround = player.onGround;
		final boolean isSneaking = wasOnGround && player.isSneaking();
		Vec3 movement = Vec3.createVectorHelper(x, y, z);
		if (isSneaking) {
			movement = stopAtEdge(cars, feet, movement);
		}
		final double fallY = movement.yCoord;
		if (wasOnGround && car == null && y < 0) {
			// The platform holds the player, otherwise they would walk against the side of the floor
			for (final Object blockBox : player.worldObj.getCollidingBoundingBoxes(player, player.boundingBox.addCoord(0, y, 0))) {
				movement.yCoord = ((AxisAlignedBB) blockBox).calculateYOffset(player.boundingBox, movement.yCoord);
			}
		}
		if (car != null) {
			final Vec3 localMovement = car.pose.movementToLocal(movement.xCoord, movement.yCoord, movement.zCoord);
			movement = feet.subtract(car.pose.toWorld(localPosition.addVector(localMovement.xCoord, localMovement.yCoord, localMovement.zCoord)));
		}

		// First, find out how far the player can move without going through a car. Cars push the player if they have moved since the previous tick.
		SolidCar supportingCar = null;
		double supportY = 0;
		boolean hitSideways = false;
		boolean hitAbove = false;
		for (final SolidCar nearbyCar : cars) {
			Vec3 start = nearbyCar == car ? localPosition : (car == null && nearbyCar.previousTickPose != null ? nearbyCar.previousTickPose : nearbyCar.pose).toLocal(feet);
			if (car == null) {
				final double sideOverlap = getSideOverlap(nearbyCar, feet);
				if (sideOverlap != 0) {
					start = start.addVector(sideOverlap, 0, 0);
					final Vec3 sideMovement = nearbyCar.pose.movementToWorld(sideOverlap, 0, 0);
					movement = movement.addVector(sideMovement.xCoord, sideMovement.yCoord, sideMovement.zCoord);
				}
			}
			final Vec3 localMovement = start.subtract(nearbyCar.pose.toLocal(feet.addVector(movement.xCoord, movement.yCoord, movement.zCoord)));
			if (localMovement.lengthVector() < MAX_MOVEMENT) {
				final SolidBox box = createBox(start);
				final SolidSweep sweep = SolidSweep.move(box, localMovement, nearbyCar.getSolids(box), player.stepHeight, wasOnGround);
				if (sweep.hitAnything()) {
					movement = feet.subtract(nearbyCar.pose.toWorld(start.addVector(sweep.x, sweep.y, sweep.z)));
					if (sweep.hitBelow) {
						supportingCar = nearbyCar;
						supportY = start.yCoord + sweep.y;
					}
					hitSideways = hitSideways || sweep.hitX || sweep.hitZ;
					hitAbove = hitAbove || sweep.hitAbove;
					stopMotion(nearbyCar, sweep);
				}
			}
		}

		// Then, let Minecraft do the same with blocks
		if (car == null && supportingCar == null && !hitAbove) {
			// Minecraft only notices the ground when falling
			movement.yCoord = fallY;
		}
		player.onGround = wasOnGround && !isSneaking;
		isMovingWithBlocks = true;
		player.moveEntity(movement.xCoord, movement.yCoord, movement.zCoord);
		isMovingWithBlocks = false;
		if (hitSideways) {
			player.isCollidedHorizontally = true;
			player.isCollided = true;
		}
		final boolean isOnBlock = player.onGround || !player.worldObj.getCollidingBoundingBoxes(player, player.boundingBox.getOffsetBoundingBox(0, -SUPPORT_DISTANCE, 0)).isEmpty();
		if (supportingCar != null) {
			player.onGround = true;
			player.isCollidedVertically = true;
			player.isCollided = true;
			player.fallDistance = 0;
		}

		updateCar(cars, supportingCar, supportY, isOnBlock);
		if (car != null) {
			placeAfterMoving();
			final Vec3 localMovement = previousLocalPosition.subtract(localPosition);
			playStepSound(localMovement.xCoord, localMovement.zCoord);
		}
		return true;
	}

	/**
	 * Finds the car that the player belongs to after moving.
	 */
	private void updateCar(List<SolidCar> cars, @Nullable SolidCar supportingCar, double supportY, boolean isOnBlock) {
		final Vec3 feet = getFeet();
		for (final SolidCar nearbyCar : cars) {
			final SolidBox box = createBox(nearbyCar.pose.toLocal(feet));
			if (nearbyCar.getSolids(box).stream().anyMatch(solid -> solid.intersects(box, -MAX_OVERLAP))) {
				ignoredVehicles.add(nearbyCar.vehicleId);
				detach(false);
				return;
			}
		}

		SolidCar newCar = null;
		if (supportingCar != null) {
			final Vec3 newLocalPosition = supportingCar.pose.toLocal(feet);
			if (!isOnBlock || supportingCar.containsHorizontally(newLocalPosition.xCoord, newLocalPosition.zCoord)) {
				newCar = supportingCar;
			}
		}
		if (newCar == null) {
			newCar = cars.stream().filter(nearbyCar -> nearbyCar.containsInside(nearbyCar.pose.toLocal(feet))).findFirst().orElse(null);
		}
		if (newCar == null && car != null && !isOnBlock) {
			final Vec3 newLocalPosition = car.pose.toLocal(feet);
			if (car.containsHorizontally(newLocalPosition.xCoord, newLocalPosition.zCoord) && newLocalPosition.yCoord > car.shape.floorY && newLocalPosition.yCoord < car.shape.hull.maxY + JUMP_HEIGHT) {
				newCar = car;
			}
		}

		if (newCar == null) {
			detach(true);
		} else {
			Vec3 newLocalPosition = newCar.pose.toLocal(feet);
			if (newCar == supportingCar && Math.abs(newLocalPosition.yCoord - supportY) < SUPPORT_DISTANCE) {
				// World coordinates are not exact
				newLocalPosition = Vec3.createVectorHelper(newLocalPosition.xCoord, supportY, newLocalPosition.zCoord);
			}
			if (newCar != car) {
				if (car == null) {
					nextStepDistance = (int) player.distanceWalkedOnStepModified + 1;
				}
				car = newCar;
				placedPose = newCar.pose;
				missingFrames = 0;
				previousLocalPosition = newCar.pose.toLocal(player.lastTickPosX, player.lastTickPosY - getEyeHeight(), player.lastTickPosZ);
				previousEyeHeight = eyeHeight = getEyeHeight();
			}
			localPosition = newLocalPosition;
			changeCarInGangway();
		}
	}

	/**
	 * In the middle of a gangway, the player changes to the other car.
	 */
	private void changeCarInGangway() {
		final SolidCar oldCar = car;
		final SolidBox gangway1 = oldCar.shape.gangway1;
		final SolidBox gangway2 = oldCar.shape.gangway2;
		if (oldCar.gangwayLength1 > 0 && localPosition.zCoord < gangway1.minZ - oldCar.gangwayLength1 && isInGangway(gangway1)) {
			changeCarInGangway(SolidCars.get(oldCar.vehicleId, oldCar.carNumber - 1), gangway1, false);
		} else if (oldCar.gangwayLength2 > 0 && localPosition.zCoord > gangway2.minZ + oldCar.gangwayLength2 && isInGangway(gangway2)) {
			changeCarInGangway(SolidCars.get(oldCar.vehicleId, oldCar.carNumber + 1), gangway2, true);
		}
	}

	private boolean isInGangway(SolidBox gangway) {
		return localPosition.xCoord > gangway.minX && localPosition.xCoord < gangway.maxX && localPosition.yCoord > gangway.minY - MAX_OVERLAP && localPosition.yCoord < gangway.maxY;
	}

	private void changeCarInGangway(@Nullable SolidCar newCar, SolidBox oldGangway, boolean isNextCar) {
		final SolidBox newGangway = newCar == null || newCar.shape == null ? null : isNextCar ? newCar.shape.gangway1 : newCar.shape.gangway2;
		if (newGangway != null) {
			final Vec3 newLocalPosition = newCar.pose.toLocal(car.pose.toWorld(localPosition));
			previousLocalPosition = newCar.pose.toLocal(car.pose.toWorld(previousLocalPosition));
			// The floors of both cars do not line up exactly in curves and on slopes
			localPosition = Vec3.createVectorHelper(
					Math.max(newGangway.minX + PLAYER_HALF_WIDTH, Math.min(newGangway.maxX - PLAYER_HALF_WIDTH, newLocalPosition.xCoord)),
					newGangway.minY + Math.max(0, localPosition.yCoord - oldGangway.minY),
					newLocalPosition.zCoord
			);
			car = newCar;
			placedPose = newCar.pose;
		}
	}

	private void detach(boolean keepSpeed) {
		if (car != null) {
			if (keepSpeed && car.previousTickPose != null) {
				final Vec3 speed = car.previousTickPose.toWorld(localPosition).subtract(car.pose.toWorld(localPosition));
				if (speed.lengthVector() < MAX_MOVEMENT) {
					player.motionX += speed.xCoord;
					player.motionY += speed.yCoord;
					player.motionZ += speed.zCoord;
				}
			}
			car = null;
		}
	}

	private void checkTeleport() {
		final Vec3 feet = getFeet();
		if (tickPosition == null || feet.distanceTo(tickPosition) > SolidSweep.TOLERANCE) {
			final Vec3 newLocalPosition = car.pose.toLocal(feet);
			if (car.containsInside(newLocalPosition)) {
				localPosition = newLocalPosition;
				tickPosition = feet;
			} else {
				detach(false);
			}
		}
	}

	/**
	 * Sneaking players do not fall down. Minecraft only knows about blocks.
	 */
	private Vec3 stopAtEdge(List<SolidCar> cars, Vec3 feet, Vec3 movement) {
		double x = movement.xCoord;
		double z = movement.zCoord;
		while (x != 0 && !hasSupport(cars, feet, x, 0)) {
			x = shorten(x);
		}
		while (z != 0 && !hasSupport(cars, feet, 0, z)) {
			z = shorten(z);
		}
		while (x != 0 && z != 0 && !hasSupport(cars, feet, x, z)) {
			x = shorten(x);
			z = shorten(z);
		}
		return Vec3.createVectorHelper(x, movement.yCoord, z);
	}

	private boolean hasSupport(List<SolidCar> cars, Vec3 feet, double x, double z) {
		if (!player.worldObj.getCollidingBoundingBoxes(player, player.boundingBox.getOffsetBoundingBox(x, -1, z)).isEmpty()) {
			return true;
		}
		return cars.stream().anyMatch(nearbyCar -> {
			final SolidBox box = SolidSweep.offset(createBox(nearbyCar.pose.toLocal(feet.addVector(x, 0, z))), 0, -1, 0);
			return nearbyCar.getSolids(box).stream().anyMatch(solid -> solid.intersects(box, -SolidSweep.TOLERANCE));
		});
	}

	private static double shorten(double movement) {
		return Math.abs(movement) <= SNEAK_STEP ? 0 : movement - Math.copySign(SNEAK_STEP, movement);
	}

	/**
	 * @return how far a moving car has to push the player to the side, so that it does not drag players along that stand close to the edge of the platform
	 */
	private double getSideOverlap(SolidCar nearbyCar, Vec3 feet) {
		if (nearbyCar.vehicle != null && nearbyCar.vehicle.getSpeed() > 0) {
			final Vec3 local = nearbyCar.pose.toLocal(feet);
			final SolidBox hull = nearbyCar.shape.hull;
			if (hull.intersects(createBox(local), 0)) {
				final double overlap1 = local.xCoord + PLAYER_HALF_WIDTH - hull.minX;
				final double overlap2 = hull.maxX - local.xCoord + PLAYER_HALF_WIDTH;
				if (overlap1 < MAX_SIDE_OVERLAP) {
					return -overlap1;
				} else if (overlap2 < MAX_SIDE_OVERLAP) {
					return overlap2;
				}
			}
		}
		return 0;
	}

	private static double getMovedDistance(SolidCar nearbyCar, Vec3 feet) {
		if (nearbyCar.previousTickPose == null) {
			return 0;
		} else {
			final double distance = nearbyCar.previousTickPose.toLocal(feet).distanceTo(nearbyCar.pose.toLocal(feet));
			return distance > MAX_MOVEMENT ? 0 : distance;
		}
	}

	private void stopMotion(SolidCar hitCar, SolidSweep sweep) {
		if (sweep.hitX || sweep.hitZ) {
			final Vec3 motion = hitCar.pose.movementToLocal(player.motionX, 0, player.motionZ);
			final Vec3 newMotion = hitCar.pose.movementToWorld(sweep.hitX ? 0 : motion.xCoord, 0, sweep.hitZ ? 0 : motion.zCoord);
			player.motionX = newMotion.xCoord;
			player.motionZ = newMotion.zCoord;
		}
		if (sweep.hitBelow || sweep.hitAbove) {
			player.motionY = 0;
		}
	}

	private void playStepSound(double x, double z) {
		final double distance = Math.sqrt(x * x + z * z);
		player.distanceWalkedModified += (float) (distance * 0.6);
		player.distanceWalkedOnStepModified += (float) (distance * 0.6);
		if (player.distanceWalkedOnStepModified > nextStepDistance) {
			nextStepDistance = (int) player.distanceWalkedOnStepModified + 1;
			if (player.onGround && !player.isSneaking()) {
				player.playSound(Block.soundTypeMetal.getStepResourcePath(), Block.soundTypeMetal.getVolume() * 0.15F, Block.soundTypeMetal.getPitch());
			}
		}
	}

	private void place(Vec3 feet, double eyeHeight) {
		player.posX = player.prevPosX = player.lastTickPosX = feet.xCoord;
		player.posY = player.prevPosY = player.lastTickPosY = feet.yCoord + eyeHeight;
		player.posZ = player.prevPosZ = player.lastTickPosZ = feet.zCoord;
		player.boundingBox.setBounds(feet.xCoord - PLAYER_HALF_WIDTH, feet.yCoord, feet.zCoord - PLAYER_HALF_WIDTH, feet.xCoord + PLAYER_HALF_WIDTH, feet.yCoord + player.height, feet.zCoord + PLAYER_HALF_WIDTH);
	}

	private void placeAfterMoving() {
		tickPosition = car.pose.toWorld(localPosition);
		place(tickPosition, getEyeHeight());
		// Minecraft uses this to move the legs and to turn the body, which should not include the speed of the vehicle
		final Vec3 localMovement = previousLocalPosition.subtract(localPosition);
		final Vec3 movement = car.pose.movementToWorld(localMovement.xCoord, localMovement.yCoord, localMovement.zCoord);
		player.prevPosX -= movement.xCoord;
		player.prevPosY -= movement.yCoord;
		player.prevPosZ -= movement.zCoord;
	}

	private Vec3 getFeet() {
		final AxisAlignedBB box = player.boundingBox;
		return Vec3.createVectorHelper((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2);
	}

	/**
	 * Sneaking makes the player a bit smaller.
	 */
	private double getEyeHeight() {
		return player.yOffset - player.ySize;
	}

	private static SolidBox createBox(Vec3 feet) {
		return new SolidBox(feet.xCoord - PLAYER_HALF_WIDTH, feet.yCoord, feet.zCoord - PLAYER_HALF_WIDTH, feet.xCoord + PLAYER_HALF_WIDTH, feet.yCoord + PLAYER_HEIGHT, feet.zCoord + PLAYER_HALF_WIDTH);
	}

	private static double interpolate(double previousValue, double value, float partialTicks) {
		return previousValue + (value - previousValue) * partialTicks;
	}

	static double wrapRadians(double angle) {
		return Math.toRadians(MathHelper.wrapAngleTo180_double(Math.toDegrees(angle)));
	}

	@Override
	public boolean isRiding(Entity entity) {
		return entity == player && car != null || PassengerPositions.INSTANCE.isRiding(entity);
	}

	@Override
	public boolean isEnclosed(Entity entity) {
		return entity == player && car != null && !isMovingWithBlocks && entity.worldObj == Minecraft.getMinecraft().theWorld && car.containsInside(localPosition);
	}

	@Override
	public boolean isLit(Entity entity) {
		return entity == player ? car != null && car.isLitInside() && car.containsInside(localPosition) : PassengerPositions.INSTANCE.isLit(entity);
	}

	@Nullable
	@Override
	public Vec3 trace(Vec3 start, Vec3 end) {
		double distance = 1;
		for (final SolidCar nearbyCar : SolidCars.getNearby()) {
			final Vec3 localStart = nearbyCar.pose.toLocal(start);
			final Vec3 localEnd = nearbyCar.pose.toLocal(end);
			for (final SolidBox solid : nearbyCar.getSolids(createBox(localStart))) {
				distance = Math.min(distance, solid.trace(localStart, localEnd));
			}
		}
		return distance == 1 ? null : Vec3.createVectorHelper(
				start.xCoord + (end.xCoord - start.xCoord) * distance,
				start.yCoord + (end.yCoord - start.yCoord) * distance,
				start.zCoord + (end.zCoord - start.zCoord) * distance
		);
	}
}
