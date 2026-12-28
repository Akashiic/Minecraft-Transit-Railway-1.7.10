package org.mtr.mod.packet;

import net.minecraft.entity.player.EntityPlayerMP;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import org.mtr.mixin.PlayerTeleportationStateAccessor;
import org.mtr.mod.Init;
import org.mtr.mod.solid.PassengerPositions;

/**
 * Where a passenger is in their car. Every client sends its own position and the server forwards it to the players around it.
 */
public final class PacketPassengerPosition extends PacketHandler {

	/**
	 * Only used by the server
	 */
	public final int entityId;
	/**
	 * 0 if the player has left the vehicle
	 */
	public final long vehicleId;
	public final int carNumber;
	public final float x;
	public final float y;
	public final float z;
	/**
	 * Relative to the car
	 */
	public final float yaw;
	public final float pitch;
	public final boolean onGround;

	/**
	 * Farther than the radius for players in {@link net.minecraft.entity.EntityTracker} (512 blocks), because vehicles can be fast
	 */
	private static final double MAX_DISTANCE = 600;
	private static final float MAX_POSITION = 1000;

	public PacketPassengerPosition(int entityId, long vehicleId, int carNumber, float x, float y, float z, float yaw, float pitch, boolean onGround) {
		this.entityId = entityId;
		this.vehicleId = vehicleId;
		this.carNumber = carNumber;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.pitch = pitch;
		this.onGround = onGround;
	}

	public PacketPassengerPosition(PacketBufferReceiver packetBufferReceiver) {
		this(
				packetBufferReceiver.readInt(), packetBufferReceiver.readLong(), packetBufferReceiver.readInt(),
				packetBufferReceiver.readFloat(), packetBufferReceiver.readFloat(), packetBufferReceiver.readFloat(),
				packetBufferReceiver.readFloat(), packetBufferReceiver.readFloat(), packetBufferReceiver.readBoolean()
		);
	}

	public static PacketPassengerPosition createDismount() {
		return new PacketPassengerPosition(0, 0, 0, 0, 0, 0, 0, 0, false);
	}

	@Override
	public void write(PacketBufferSender packetBufferSender) {
		packetBufferSender.writeInt(entityId);
		packetBufferSender.writeLong(vehicleId);
		packetBufferSender.writeInt(carNumber);
		packetBufferSender.writeFloat(x);
		packetBufferSender.writeFloat(y);
		packetBufferSender.writeFloat(z);
		packetBufferSender.writeFloat(yaw);
		packetBufferSender.writeFloat(pitch);
		packetBufferSender.writeBoolean(onGround);
	}

	@Override
	public void runServer(MinecraftServer minecraftServer, ServerPlayerEntity serverPlayerEntity) {
		final EntityPlayerMP player = serverPlayerEntity.data;
		if (vehicleId == 0 || ((PlayerTeleportationStateAccessor) player).isInTeleportationState() && isValid()) {
			final PacketPassengerPosition packet = new PacketPassengerPosition(player.getEntityId(), vehicleId, carNumber, x, y, z, yaw, pitch, onGround);
			for (final Object otherPlayer : player.worldObj.playerEntities) {
				if (otherPlayer != player && otherPlayer instanceof EntityPlayerMP otherPlayerMP && otherPlayerMP.getDistanceSqToEntity(player) < MAX_DISTANCE * MAX_DISTANCE) {
					Init.REGISTRY.sendPacketToClient(new ServerPlayerEntity(otherPlayerMP), packet);
				}
			}
		}
	}

	@Override
	public void runClient() {
		PassengerPositions.INSTANCE.receive(this);
	}

	private boolean isValid() {
		// Also false for NaN
		return carNumber >= 0 && Math.abs(x) < MAX_POSITION && Math.abs(y) < MAX_POSITION && Math.abs(z) < MAX_POSITION && Math.abs(yaw) < Float.MAX_VALUE && Math.abs(pitch) <= 90;
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof PacketPassengerPosition packet && packet.entityId == entityId && packet.vehicleId == vehicleId && packet.carNumber == carNumber && packet.x == x && packet.y == y && packet.z == z && packet.yaw == yaw && packet.pitch == pitch && packet.onGround == onGround;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(vehicleId) * 31 + Float.hashCode(x + 31 * y + 961 * z);
	}
}
