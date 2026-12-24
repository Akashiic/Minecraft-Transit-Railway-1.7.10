package org.mtr.mapping.holder;

import net.minecraft.world.chunk.Chunk;
import org.mtr.mapping.tool.HolderBase;

public final class WorldChunk extends HolderBase<Chunk> {

	public WorldChunk(Chunk data) {
		super(data);
	}
}
