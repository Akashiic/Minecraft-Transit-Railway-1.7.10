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

	public static void resetFloatingTime(EntityPlayerMP player) {
		if (player.playerNetServerHandler != null) {
			player.playerNetServerHandler.floatingTickCount = 0;
		}
	}
}
