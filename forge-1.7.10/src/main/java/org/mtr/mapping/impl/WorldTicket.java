package org.mtr.mapping.impl;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

import javax.annotation.Nullable;

/**
 * Forge unloads some dimensions when there are no players. This keeps a dimension loaded for as long as there is something to do, same as newer versions.
 */
public final class WorldTicket {

	@Nullable
	private ForgeChunkManager.Ticket ticket;

	@Nullable
	private static Object mod;

	/**
	 * @param mod the instance of the main class of the mod
	 */
	public static void init(Object mod) {
		WorldTicket.mod = mod;
		// Tickets are saved with the world, but the work that they were for is not
		ForgeChunkManager.setForcedChunkLoadingCallback(mod, (tickets, world) -> tickets.forEach(ForgeChunkManager::releaseTicket));
	}

	/**
	 * @param blockX any position that is about to be used anyway
	 */
	public void acquire(WorldServer world, int blockX, int blockZ) {
		if (ticket == null && mod != null) {
			ticket = ForgeChunkManager.requestTicket(mod, world, ForgeChunkManager.Type.NORMAL);
			if (ticket != null) {
				ForgeChunkManager.forceChunk(ticket, new ChunkCoordIntPair(blockX >> 4, blockZ >> 4));
			}
		}
	}

	public void release() {
		if (ticket != null) {
			ForgeChunkManager.releaseTicket(ticket);
			ticket = null;
		}
	}
}
