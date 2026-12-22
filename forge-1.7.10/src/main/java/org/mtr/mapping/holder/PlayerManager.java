package org.mtr.mapping.holder;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.util.UUID;

public final class PlayerManager extends HolderBase<ServerConfigurationManager> {

	public PlayerManager(ServerConfigurationManager data) {
		super(data);
	}

	@Nullable
	public ServerPlayerEntity getPlayer(UUID uuid) {
		final EntityPlayerMP player = WorldUtilities.getPlayer(data.getServerInstance(), uuid);
		return player == null ? null : new ServerPlayerEntity(player);
	}
}
