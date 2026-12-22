package org.mtr.mapping.holder;

import net.minecraft.client.entity.EntityClientPlayerMP;
import org.mtr.mapping.impl.PlayerUtilities;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.impl.PlayerIdentity;
import org.mtr.mapping.tool.HolderBase;

import java.util.UUID;

public final class ClientPlayerEntity extends HolderBase<EntityClientPlayerMP> {

	public ClientPlayerEntity(EntityClientPlayerMP data) {
		super(data);
	}

	public Hand getActiveHand() {
		return Hand.MAIN_HAND;
	}

	public BlockPos getBlockPos() {
		return new BlockPos(WorldUtilities.getBlockPosition(data));
	}

	public Vector3d getPos() {
		return new Vector3d(getX(), getY(), getZ());
	}

	public double getX() {
		return data.posX;
	}

	public double getY() {
		return WorldUtilities.getFeetY(data);
	}

	public double getZ() {
		return data.posZ;
	}

	public UUID getUuid() {
		return PlayerIdentity.getUuid(data);
	}

	public float getForwardSpeedMapped() {
		return data.moveForward;
	}

	public float getSidewaysSpeedMapped() {
		return data.moveStrafing;
	}

	public ItemStack getMainHandStack() {
		return new ItemStack(data.getHeldItem());
	}

	public ItemStack getOffHandStack() {
		return ItemStack.getEmptyMapped();
	}

	public ItemStack getStackInHand(Hand hand) {
		return hand == Hand.MAIN_HAND ? getMainHandStack() : getOffHandStack();
	}

	public boolean isHolding(Item item) {
		return PlayerUtilities.isHolding(data, item);
	}

	public boolean isSneaking() {
		return data.isSneaking();
	}

	/**
	 * There is no spectator mode in this version.
	 */
	public boolean isSpectator() {
		return false;
	}

	public boolean isSprinting() {
		return data.isSprinting();
	}

	public void playSound(SoundEvent sound, float volume, float pitch) {
		data.playSound(sound.data.toString(), volume, pitch);
	}

	public void sendMessage(Text message, boolean actionBar) {
		PlayerUtilities.sendMessage(data, message, actionBar);
	}

	public void setFallDistanceMapped(float fallDistance) {
		data.fallDistance = fallDistance;
	}

	public void setMovementSpeed(float movementSpeed) {
		data.setAIMoveSpeed(movementSpeed);
	}

	public void setVelocity(double x, double y, double z) {
		data.motionX = x;
		data.motionY = y;
		data.motionZ = z;
	}

	/**
	 * @param y the position of the feet
	 */
	public void updatePosition(double x, double y, double z) {
		data.setPosition(x, y + data.yOffset - data.ySize, z);
	}
}
