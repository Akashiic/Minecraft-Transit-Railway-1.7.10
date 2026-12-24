package org.mtr.mapping.holder;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import org.mtr.mapping.impl.PlayerUtilities;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.impl.PlayerIdentity;
import org.mtr.mapping.tool.HolderBase;

import java.util.UUID;

public final class ServerPlayerEntity extends HolderBase<EntityPlayerMP> {

	public ServerPlayerEntity(EntityPlayerMP data) {
		super(data);
	}

	public static ServerPlayerEntity cast(HolderBase<?> holder) {
		return new ServerPlayerEntity((EntityPlayerMP) holder.data);
	}

	public static boolean isInstance(HolderBase<?> holder) {
		return holder.data instanceof EntityPlayerMP;
	}

	public BlockPos getBlockPos() {
		return new BlockPos(WorldUtilities.getBlockPosition(data));
	}

	public World getEntityWorld() {
		return new World(data.worldObj);
	}

	public ServerWorld getServerWorld() {
		return new ServerWorld((WorldServer) data.worldObj);
	}

	public Text getName() {
		return new Text(TextData.literal(data.getCommandSenderName()));
	}

	public UUID getUuid() {
		return PlayerIdentity.getUuid(data);
	}

	public void sendMessage(Text message, boolean actionBar) {
		PlayerUtilities.sendMessage(data, message, actionBar);
	}

	public void setFallDistanceMapped(float fallDistance) {
		data.fallDistance = fallDistance;
	}

	public void setNoClipMapped(boolean noClip) {
		data.noClip = noClip;
	}

	/**
	 * Players without gravity may float in newer versions, so the check for that is turned off as well.
	 */
	public void setNoGravity(boolean noGravity) {
		PlayerUtilities.setNoGravity(data, noGravity);
		if (noGravity) {
			PlayerUtilities.resetFloatingTime(data);
		}
	}
}
