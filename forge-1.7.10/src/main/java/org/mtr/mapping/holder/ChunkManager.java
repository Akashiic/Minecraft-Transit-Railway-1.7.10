package org.mtr.mapping.holder;

import net.minecraft.world.World;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class ChunkManager extends HolderBase<World> {

	public ChunkManager(World data) {
		super(data);
	}

	@Nullable
	public WorldChunk getWorldChunk(int chunkX, int chunkZ) {
		return isChunkLoaded(chunkX, chunkZ) ? new WorldChunk(data.getChunkFromChunkCoords(chunkX, chunkZ)) : null;
	}

	public boolean isChunkLoaded(int chunkX, int chunkZ) {
		return data.getChunkProvider().chunkExists(chunkX, chunkZ) && !data.getChunkFromChunkCoords(chunkX, chunkZ).isEmpty();
	}
}
