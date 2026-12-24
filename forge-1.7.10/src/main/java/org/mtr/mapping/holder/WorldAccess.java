package org.mtr.mapping.holder;

import net.minecraft.world.World;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

public final class WorldAccess extends HolderBase<World> {

	public WorldAccess(World data) {
		super(data);
	}

	public static WorldAccess cast(HolderBase<?> holder) {
		return new WorldAccess((World) holder.data);
	}

	public BlockState getBlockState(BlockPos pos) {
		return new BlockState(WorldUtilities.getState(data, pos.data));
	}

	public boolean isClient() {
		return data.isRemote;
	}
}
