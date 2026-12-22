package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import org.mtr.mapping.impl.PlayerIdentity;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.util.UUID;

public final class ClientPlayNetworkHandler extends HolderBase<NetHandlerPlayClient> {

	public ClientPlayNetworkHandler(NetHandlerPlayClient data) {
		super(data);
	}

	/**
	 * In this version, the client only knows the game mode of its own player.
	 */
	@Nullable
	public PlayerListEntry getPlayerListEntry(UUID uuid) {
		final Minecraft minecraft = Minecraft.getMinecraft();
		return minecraft.thePlayer == null || minecraft.playerController == null || !PlayerIdentity.getUuid(minecraft.thePlayer).equals(uuid) ? null : new PlayerListEntry(minecraft.playerController.currentGameType);
	}
}
