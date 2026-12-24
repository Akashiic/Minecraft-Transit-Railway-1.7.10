package org.mtr.mapping.impl;

import net.minecraft.entity.Entity;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The server decides the UUID of each player. Newer clients use the one the server sends when logging in, but this version keeps the one of the
 * account. They are different in servers that are in offline mode, and then the server wouldn't recognise the player of this client.
 */
public final class PlayerIdentity {

	@Nullable
	private static volatile UUID accountUuid;
	@Nullable
	private static volatile UUID serverUuid;

	public static void setClientPlayer(@Nullable UUID newAccountUuid, @Nullable UUID newServerUuid) {
		accountUuid = newAccountUuid;
		serverUuid = newServerUuid;
	}

	public static UUID getUuid(Entity entity) {
		final UUID uuid = entity.getUniqueID();
		final UUID newUuid = serverUuid;
		return newUuid != null && entity.worldObj != null && entity.worldObj.isRemote && uuid.equals(accountUuid) ? newUuid : uuid;
	}
}
