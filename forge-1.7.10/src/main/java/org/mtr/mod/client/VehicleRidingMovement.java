package org.mtr.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.Vec3;
import org.apache.commons.lang3.StringUtils;
import org.mtr.libraries.it.unimi.dsi.fastutil.ints.IntObjectImmutablePair;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectBooleanImmutablePair;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import org.mtr.mapping.holder.*;
import org.mtr.mod.InitClient;
import org.mtr.mod.KeyBindings;
import org.mtr.mod.data.VehicleExtension;
import org.mtr.mod.generated.lang.TranslationProvider;
import org.mtr.mod.item.ItemDepotDriverKey;
import org.mtr.mod.item.ItemDriverKey;
import org.mtr.mod.packet.PacketUpdateVehicleRidingEntities;
import org.mtr.mod.render.PositionAndRotation;
import org.mtr.mod.screen.LiftSelectionScreen;
import org.mtr.mod.solid.PlayerRide;

import javax.annotation.Nullable;

/**
 * Tells the simulation about the player and their driver key.
 * <br>
 * Replaces the class with the same name upstream, which also moves the player: always at the same speed, without jumping, and at a position that is one frame old. Here, vehicles are solid and Minecraft moves the player, see {@link PlayerRide}.
 */
public class VehicleRidingMovement {

	private static long ridingSidingId;
	private static long ridingDepotId;
	private static long ridingVehicleId;
	private static int ridingVehicleCarNumber;
	@Nullable
	private static Vec3 ridingPosition;
	private static float dismountHoldingTicks;

	// Cooldown for sending player position to simulator
	private static long sendPositionUpdateTime;

	private static boolean isHoldingDriverKey = false;
	private static int pressingAccelerateTicks = 0;
	private static int pressingBrakeTicks = 0;
	private static int pressingDoorsTicks = 0;
	private static int pressingAtoTicks = 0;
	private static int doorOverrideTicks;

	public static final int SEND_UPDATE_FREQUENCY = 1000;
	private static final double DOOR_PADDING = 0.05;
	private static final double POSITION_PRECISION = 1E-6;
	private static final int DISMOUNT_ACTIVATE_TICKS = 30;
	private static final int DISMOUNT_PROGRESS_BAR_LENGTH = 30;

	public static void tick() {
		final MinecraftClient minecraftClient = MinecraftClient.getInstance();
		updateRidingVehicle();
		final ItemDriverKey driverKey = getValidHoldingKey(ridingDepotId);

		final boolean isHoldingDriverKeyNew = driverKey != null;
		pressingAccelerateTicks = isHoldingDriverKeyNew && driverKey.canDrive && KeyBindings.TRAIN_ACCELERATE.isPressed() ? pressingAccelerateTicks + 1 : 0;
		pressingBrakeTicks = isHoldingDriverKeyNew && driverKey.canDrive && KeyBindings.TRAIN_BRAKE.isPressed() ? pressingBrakeTicks + 1 : 0;
		pressingDoorsTicks = isHoldingDriverKeyNew && driverKey.canOpenDoors && KeyBindings.TRAIN_TOGGLE_DOORS.isPressed() ? pressingDoorsTicks + 1 : 0;
		pressingAtoTicks = isHoldingDriverKeyNew && driverKey.canDrive && KeyBindings.TRAIN_TOGGLE_DOORS.isPressed() ? pressingAtoTicks + 1 : 0;

		if (sendPositionUpdateTime > 0 && sendPositionUpdateTime <= System.currentTimeMillis() || isHoldingDriverKeyNew != isHoldingDriverKey || pressingAccelerateTicks == 1 || pressingBrakeTicks == 1 || pressingDoorsTicks == 1 || pressingAtoTicks == 1 || doorOverrideTicks == 1) {
			isHoldingDriverKey = isHoldingDriverKeyNew;
			sendUpdate(false);
		}

		if (doorOverrideTicks > 0) {
			doorOverrideTicks--;
		}

		if (ridingVehicleId == 0) {
			dismountHoldingTicks = 0;
		} else {
			if (KeyBindings.LIFT_MENU.isPressed()) {
				final Screen currentScreen = minecraftClient.getCurrentScreenMapped();
				if (MinecraftClientData.getLift(ridingVehicleId) != null && (currentScreen == null || !(currentScreen.data instanceof LiftSelectionScreen))) {
					minecraftClient.openScreen(new Screen(new LiftSelectionScreen(ridingVehicleId)));
				}
			}

			// Players can sneak in a vehicle like everywhere else, so sneaking alone is not enough to leave it
			final ClientPlayerEntity clientPlayerEntity = minecraftClient.getPlayerMapped();
			if (clientPlayerEntity != null && clientPlayerEntity.data.movementInput.sneak && clientPlayerEntity.data.movementInput.jump) {
				dismountHoldingTicks += minecraftClient.getLastFrameDuration();
				if (dismountHoldingTicks >= DISMOUNT_ACTIVATE_TICKS) {
					dismountHoldingTicks = 0;
					PlayerRide.INSTANCE.dismount();
					updateRidingVehicle();
				}
			} else {
				dismountHoldingTicks = 0;
			}
		}
	}

	/**
	 * Sends an update as soon as the player enters or leaves a vehicle.
	 */
	private static void updateRidingVehicle() {
		final long vehicleId = PlayerRide.INSTANCE.getVehicleId();
		if (vehicleId != ridingVehicleId) {
			sendUpdate(true);
			ridingVehicleId = vehicleId;
			ridingDepotId = 0;
			ridingSidingId = 0;
			ridingPosition = null;
		}

		if (vehicleId != 0) {
			final boolean isNewPassenger = ridingPosition == null;
			final Vec3 newPosition = PlayerRide.INSTANCE.getLocalPosition();
			if (sendPositionUpdateTime == 0 && (ridingVehicleCarNumber != PlayerRide.INSTANCE.getCarNumber() || !isNewPassenger && ridingPosition.squareDistanceTo(newPosition) > 0)) {
				sendPositionUpdateTime = System.currentTimeMillis() + SEND_UPDATE_FREQUENCY;
			}
			ridingVehicleCarNumber = PlayerRide.INSTANCE.getCarNumber();
			ridingPosition = newPosition;

			if (isNewPassenger) {
				for (final VehicleExtension vehicle : MinecraftClientData.getInstance().vehicles) {
					if (vehicle.getId() == vehicleId) {
						ridingDepotId = vehicle.vehicleExtraData.getDepotId();
						ridingSidingId = vehicle.vehicleExtraData.getSidingId();
					}
				}
				sendUpdate(false);
			}
		}
	}

	/**
	 * Not needed because the player can simply walk into the vehicle.
	 */
	public static void startRiding(ObjectArrayList<Box> openFloorsAndDoorways, long depotId, long sidingId, long vehicleId, int carNumber, double x, double y, double z, double yaw) {
	}

	/**
	 * Not needed because Minecraft moves the player.
	 */
	public static void movePlayer(
			long millisElapsed, long vehicleId, int carNumber,
			ObjectArrayList<ObjectBooleanImmutablePair<Box>> floorsAndDoorways,
			@Nullable GangwayMovementPositions previousCarGangwayMovementPositions,
			@Nullable GangwayMovementPositions thisCarGangwayMovementPositions1,
			@Nullable GangwayMovementPositions thisCarGangwayMovementPositions2,
			PositionAndRotation positionAndRotation
	) {
	}

	/**
	 * Upstream, vehicles are drawn relative to the passenger to hide that both do not move at the same time. Here, they do, so vehicles are always drawn where they are.
	 */
	@Nullable
	public static IntObjectImmutablePair<ObjectObjectImmutablePair<Vector3d, Double>> getRidingVehicleCarNumberAndOffset(long vehicleId) {
		return null;
	}

	/**
	 * @return the position of the feet in the car to find out if the player holds a door open, or {@code null} if the player is not in this car
	 */
	@Nullable
	public static Vector3d getPositionInCar(long vehicleId, int carNumber) {
		final Vec3 position = PlayerRide.INSTANCE.getVehicleId() == vehicleId && PlayerRide.INSTANCE.getCarNumber() == carNumber ? PlayerRide.INSTANCE.getLocalPosition() : null;
		return position == null ? null : getDoorHoldingPosition(position);
	}

	/**
	 * Doors are solid, so players can lean against them. This should not hold them open.
	 */
	public static Vector3d getDoorHoldingPosition(Vec3 position) {
		// The floors of the doorways have no height
		return new Vector3d(position.xCoord - Math.copySign(DOOR_PADDING, position.xCoord), Math.round(position.yCoord / POSITION_PRECISION) * POSITION_PRECISION, position.zCoord);
	}

	public static boolean isRiding(long vehicleId) {
		return vehicleId == ridingVehicleId;
	}

	public static void overrideDoors() {
		final double oldDoorOverrideTicks = doorOverrideTicks;
		doorOverrideTicks = 2;
		if (oldDoorOverrideTicks == 0) {
			sendUpdate(false);
		}
	}

	/**
	 * @param depotId the {@link org.mtr.core.data.Depot} ID
	 * @return the driver key item that is valid for the depot ID (either a matching key or the {@link org.mtr.mod.item.ItemCreativeDriverKey})
	 */
	@Nullable
	public static ItemDriverKey getValidHoldingKey(long depotId) {
		final ClientPlayerEntity clientPlayerEntity = MinecraftClient.getInstance().getPlayerMapped();
		if (clientPlayerEntity != null) {
			final ItemStack itemStack1 = clientPlayerEntity.getMainHandStack();
			final Item item1 = itemStack1.getItem();
			if (item1.data instanceof ItemDriverKey) {
				return ItemDepotDriverKey.isCreativeDriverKeyOrMatchesDepot(itemStack1, depotId) ? (ItemDriverKey) item1.data : null;
			}

			final ItemStack itemStack2 = clientPlayerEntity.getOffHandStack();
			final Item item2 = itemStack2.getItem();
			if (item2.data instanceof ItemDriverKey) {
				return ItemDepotDriverKey.isCreativeDriverKeyOrMatchesDepot(itemStack2, depotId) ? (ItemDriverKey) item2.data : null;
			}
		}

		return null;
	}

	public static boolean showShiftProgressBar() {
		final ClientPlayerEntity clientPlayerEntity = MinecraftClient.getInstance().getPlayerMapped();

		if (dismountHoldingTicks > 0 && clientPlayerEntity != null) {
			final int progressFilled = MathHelper.clamp((int) (dismountHoldingTicks * DISMOUNT_PROGRESS_BAR_LENGTH / DISMOUNT_ACTIVATE_TICKS), 0, DISMOUNT_PROGRESS_BAR_LENGTH);
			final String progressBar = String.format("§6%s§7%s", StringUtils.repeat('|', progressFilled), StringUtils.repeat('|', DISMOUNT_PROGRESS_BAR_LENGTH - progressFilled));
			clientPlayerEntity.sendMessage(TranslationProvider.GUI_MTR_DISMOUNT_HOLD.getText(String.format("%s + %s", InitClient.getShiftText(), getJumpText()), progressBar), true);
			return false;
		} else {
			return true;
		}
	}

	private static String getJumpText() {
		return GameSettings.getKeyDisplayString(Minecraft.getMinecraft().gameSettings.keyBindJump.getKeyCode());
	}

	private static void sendUpdate(boolean dismount) {
		if (ridingVehicleId != 0 && ridingPosition != null) {
			InitClient.REGISTRY_CLIENT.sendPacketToServer(PacketUpdateVehicleRidingEntities.create(ridingSidingId, ridingVehicleId, dismount ? -1 : ridingVehicleCarNumber, ridingPosition.xCoord, ridingPosition.yCoord, ridingPosition.zCoord, false, isHoldingDriverKey, pressingAccelerateTicks == 1, pressingBrakeTicks == 1, pressingDoorsTicks == 1, pressingAtoTicks == 1, doorOverrideTicks > 1));
			sendPositionUpdateTime = 0;
		}
	}
}
