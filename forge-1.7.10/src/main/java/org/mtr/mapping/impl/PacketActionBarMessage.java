package org.mtr.mapping.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IChatComponent;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;

/**
 * Minecraft 1.7.10 cannot send messages above the hotbar to players.
 */
public final class PacketActionBarMessage extends PacketHandler {

	private final String json;

	public PacketActionBarMessage(TextData textData) {
		json = IChatComponent.Serializer.func_150696_a(textData.toChatComponent());
	}

	public PacketActionBarMessage(PacketBufferReceiver packetBufferReceiver) {
		json = packetBufferReceiver.readString();
	}

	@Override
	public void write(PacketBufferSender packetBufferSender) {
		packetBufferSender.writeString(json);
	}

	@Override
	public void runClient() {
		show(IChatComponent.Serializer.func_150699_a(json));
	}

	public static void show(IChatComponent chatComponent) {
		Minecraft.getMinecraft().ingameGUI.func_110326_a(chatComponent.getFormattedText(), false);
	}
}
