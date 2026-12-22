package org.mtr.mapping.registry;

import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.tool.DummyClass;
import org.mtr.mapping.tool.PacketBufferSender;

public abstract class PacketHandler extends DummyClass {

	public abstract void write(PacketBufferSender packetBufferSender);

	public void runServer(MinecraftServer minecraftServer, ServerPlayerEntity serverPlayerEntity) {
	}

	public void runClient() {
	}
}
