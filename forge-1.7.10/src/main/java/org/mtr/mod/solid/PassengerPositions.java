package org.mtr.mod.solid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import org.mtr.mod.InitClient;
import org.mtr.mod.packet.PacketPassengerPosition;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Other players in vehicles. The normal position of a player arrives a moment later, when the vehicle is already somewhere else. So their position in the car is sent as well, and Minecraft moves them there relative to the car.
 */
public final class PassengerPositions {

	public static final PassengerPositions INSTANCE = new PassengerPositions();

	private final Map<Integer, Passenger> passengers = new HashMap<>();
	private PacketPassengerPosition lastPacket;
	private int ticksSincePacket;

	private static final int KEEP_ALIVE_TICKS = 20;
	private static final int MAX_TICKS_WITHOUT_PACKET = 60;
	/**
	 * Same as in Minecraft for normal positions
	 */
	private static final int INTERPOLATION_TICKS = 3;
	private static final double MAX_INTERPOLATION_DISTANCE = 4;

	private PassengerPositions() {
	}

	void clear() {
		passengers.clear();
		lastPacket = null;
	}

	/**
	 * Tells the server where this player is.
	 */
	void send(EntityClientPlayerMP player, @Nullable SolidCar car, @Nullable Vec3 localPosition) {
		final PacketPassengerPosition packet = car == null || localPosition == null ? PacketPassengerPosition.createDismount() : new PacketPassengerPosition(
				0, car.vehicleId, car.carNumber,
				(float) localPosition.xCoord, (float) localPosition.yCoord, (float) localPosition.zCoord,
				(float) (player.rotationYaw + Math.toDegrees(car.pose.yaw)), player.rotationPitch, player.onGround
		);
		ticksSincePacket++;
		if (!packet.equals(lastPacket) && (lastPacket != null || packet.vehicleId != 0) || packet.vehicleId != 0 && ticksSincePacket >= KEEP_ALIVE_TICKS) {
			InitClient.REGISTRY_CLIENT.sendPacketToServer(packet);
			lastPacket = packet;
			ticksSincePacket = 0;
		}
	}

	public void receive(PacketPassengerPosition packet) {
		if (packet.vehicleId == 0) {
			passengers.remove(packet.entityId);
		} else {
			passengers.computeIfAbsent(packet.entityId, key -> new Passenger()).update(packet);
		}
	}

	boolean isNeeded(long vehicleId) {
		return passengers.values().stream().anyMatch(passenger -> passenger.packet.vehicleId == vehicleId);
	}

	boolean isRiding(Entity entity) {
		final Passenger passenger = entity instanceof EntityOtherPlayerMP ? passengers.get(entity.getEntityId()) : null;
		return passenger != null && passenger.localPosition != null;
	}

	boolean isLit(Entity entity) {
		if (isRiding(entity)) {
			final Passenger passenger = passengers.get(entity.getEntityId());
			final SolidCar car = passenger.getCar();
			return car != null && car.isLitInside() && (car.shape == null || car.containsInside(passenger.localPosition));
		} else {
			return false;
		}
	}

	void onTickStart() {
		passengers.values().removeIf(passenger -> ++passenger.ticksSincePacket > MAX_TICKS_WITHOUT_PACKET);
	}

	void onFrame(float partialTicks) {
		passengers.forEach((entityId, passenger) -> {
			if (Minecraft.getMinecraft().theWorld.getEntityByID(entityId) instanceof EntityOtherPlayerMP player) {
				passenger.place(player, partialTicks);
			}
		});
	}

	/**
	 * Called before Minecraft moves another player towards their latest position.
	 */
	public void beforeUpdate(EntityOtherPlayerMP player) {
		final Passenger passenger = passengers.get(player.getEntityId());
		if (passenger != null) {
			passenger.beforeUpdate(player);
		}
	}

	public void afterUpdate(EntityOtherPlayerMP player) {
		final Passenger passenger = passengers.get(player.getEntityId());
		if (passenger != null) {
			passenger.afterUpdate(player);
		}
	}

	private static final class Passenger {

		private PacketPassengerPosition packet;
		private int ticksSincePacket;
		private int interpolationTicks;
		/**
		 * {@code null} while the vehicle is unknown
		 */
		@Nullable
		private Vec3 localPosition;
		private Vec3 previousLocalPosition;
		private CarPose placedPose;

		private void update(PacketPassengerPosition newPacket) {
			final SolidCar newCar = SolidCars.get(newPacket.vehicleId, newPacket.carNumber);
			if (packet != null && localPosition != null && (packet.vehicleId != newPacket.vehicleId || packet.carNumber != newPacket.carNumber)) {
				if (newCar == null) {
					localPosition = null;
				} else {
					localPosition = newCar.pose.toLocal(placedPose.toWorld(localPosition));
					previousLocalPosition = newCar.pose.toLocal(placedPose.toWorld(previousLocalPosition));
					placedPose = newCar.pose;
				}
			}
			packet = newPacket;
			ticksSincePacket = 0;
			interpolationTicks = INTERPOLATION_TICKS;
		}

		@Nullable
		private SolidCar getCar() {
			return SolidCars.get(packet.vehicleId, packet.carNumber);
		}

		private void beforeUpdate(EntityOtherPlayerMP player) {
			final SolidCar car = getCar();
			if (car == null) {
				localPosition = null;
				return;
			}

			final Vec3 target = Vec3.createVectorHelper(packet.x, packet.y, packet.z);
			if (localPosition == null) {
				localPosition = car.pose.toLocal(player.posX, player.boundingBox.minY, player.posZ);
				placedPose = car.pose;
			}
			if (localPosition.distanceTo(target) > MAX_INTERPOLATION_DISTANCE) {
				localPosition = target;
			}
			previousLocalPosition = localPosition;
			final double yOffset = player.yOffset - player.ySize;
			final Vec3 position = car.pose.toWorld(localPosition);
			player.setPosition(position.xCoord, position.yCoord + yOffset, position.zCoord);
			final Vec3 targetPosition = car.pose.toWorld(target);
			player.setPositionAndRotation2(targetPosition.xCoord, targetPosition.yCoord + yOffset, targetPosition.zCoord, (float) (packet.yaw - Math.toDegrees(car.pose.yaw)), packet.pitch, interpolationTicks);
			interpolationTicks = Math.max(0, interpolationTicks - 1);
			player.onGround = packet.onGround;
		}

		private void afterUpdate(EntityOtherPlayerMP player) {
			final SolidCar car = getCar();
			if (car != null && localPosition != null) {
				localPosition = car.pose.toLocal(player.posX, player.boundingBox.minY, player.posZ);
				player.onGround = packet.onGround;
				player.fallDistance = 0;
			}
		}

		private void place(EntityOtherPlayerMP player, float partialTicks) {
			final SolidCar car = getCar();
			if (car == null || localPosition == null) {
				return;
			}

			final float degrees = (float) -Math.toDegrees(PlayerRide.wrapRadians(car.pose.yaw - placedPose.yaw));
			// If the vehicle has changed its direction, the next packet contains the new position
			if (Math.abs(degrees) < 90) {
				player.rotationYaw += degrees;
				player.prevRotationYaw += degrees;
				player.renderYawOffset += degrees;
				player.prevRenderYawOffset += degrees;
				player.rotationYawHead += degrees;
				player.prevRotationYawHead += degrees;
			}
			final Vec3 offset = placedPose.toWorld(localPosition).subtract(car.pose.toWorld(localPosition));
			player.field_71091_bM += offset.xCoord;
			player.field_71094_bP += offset.xCoord;
			player.field_71096_bN += offset.yCoord;
			player.field_71095_bQ += offset.yCoord;
			player.field_71097_bO += offset.zCoord;
			player.field_71085_bR += offset.zCoord;
			placedPose = car.pose;

			final Vec3 movement = previousLocalPosition.subtract(localPosition);
			final Vec3 position = car.pose.toWorldWithRoll(previousLocalPosition.addVector(movement.xCoord * partialTicks, movement.yCoord * partialTicks, movement.zCoord * partialTicks));
			player.setPosition(position.xCoord, position.yCoord + player.yOffset - player.ySize, position.zCoord);
			player.lastTickPosX = player.posX;
			player.lastTickPosY = player.posY;
			player.lastTickPosZ = player.posZ;
			// The renderer only uses the position above. Animations of other mods use this to find out how fast the player walks, which should not include the speed of the vehicle.
			final Vec3 worldMovement = car.pose.movementToWorld(movement.xCoord, movement.yCoord, movement.zCoord);
			player.prevPosX = player.posX - worldMovement.xCoord;
			player.prevPosY = player.posY - worldMovement.yCoord;
			player.prevPosZ = player.posZ - worldMovement.zCoord;
		}
	}
}
