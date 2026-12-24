package org.mtr.mapping.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;

/**
 * Newer versions send this attribute to the client. Players are moved by their own client, so that is where gravity has to be turned off.
 */
public final class PacketNoGravity extends PacketHandler {

	private final boolean noGravity;

	public PacketNoGravity(boolean noGravity) {
		this.noGravity = noGravity;
	}

	public PacketNoGravity(PacketBufferReceiver packetBufferReceiver) {
		noGravity = packetBufferReceiver.readBoolean();
	}

	@Override
	public void write(PacketBufferSender packetBufferSender) {
		packetBufferSender.writeBoolean(noGravity);
	}

	@Override
	public void runClient() {
		final EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
		if (player != null) {
			((NoGravityAccessor) player).mtr$setNoGravity(noGravity);
		}
	}
}
