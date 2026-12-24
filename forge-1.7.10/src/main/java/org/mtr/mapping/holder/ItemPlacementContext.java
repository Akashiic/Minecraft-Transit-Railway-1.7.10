package org.mtr.mapping.holder;

import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.tool.HolderBase;

public final class ItemPlacementContext extends HolderBase<PlacementData> {

	public ItemPlacementContext(PlacementData data) {
		super(data);
	}

	public BlockPos getBlockPos() {
		return new BlockPos(data.position());
	}

	public Vector3d getHitPos() {
		return new Vector3d(data.hitPosition());
	}

	public Direction getPlayerFacing() {
		return data.getPlayerFacing();
	}

	public float getPlayerYaw() {
		return data.getPlayerYaw();
	}

	public Direction getSide() {
		return data.side();
	}

	public World getWorld() {
		return new World(data.world());
	}
}
