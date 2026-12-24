package org.mtr.mapping.impl;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import org.mtr.mapping.holder.Item;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.registry.Registry;

public final class PlayerUtilities {

	private PlayerUtilities() {
	}

	public static boolean isHolding(EntityPlayer player, Item item) {
		return new org.mtr.mapping.holder.ItemStack(player.getHeldItem()).getItem().equals(item);
	}

	public static void sendMessage(EntityPlayer player, Text message, boolean actionBar) {
		if (!actionBar) {
			player.addChatMessage(message.data.toChatComponent());
		} else if (player instanceof EntityPlayerMP playerMP) {
			Registry.sendInternalPacketToClient(new ServerPlayerEntity(playerMP), new PacketActionBarMessage(message.data));
		} else {
			PacketActionBarMessage.show(message.data.toChatComponent());
		}
	}

	public static void setNoGravity(EntityPlayerMP player, boolean noGravity) {
		if (((NoGravityAccessor) player).mtr$hasNoGravity() != noGravity) {
			((NoGravityAccessor) player).mtr$setNoGravity(noGravity);
			sendNoGravity(player, noGravity);
		}
	}

	/**
	 * The client creates a new player when the dimension changes, but the server does not.
	 */
	public static void resendNoGravity(EntityPlayerMP player) {
		if (((NoGravityAccessor) player).mtr$hasNoGravity()) {
			sendNoGravity(player, true);
		}
	}

	private static void sendNoGravity(EntityPlayerMP player, boolean noGravity) {
		Registry.sendInternalPacketToClient(new ServerPlayerEntity(player), new PacketNoGravity(noGravity));
	}

	public static void resetFloatingTime(EntityPlayerMP player) {
		if (player.playerNetServerHandler != null) {
			player.playerNetServerHandler.floatingTickCount = 0;
		}
	}
}
