package org.mtr.mapping.holder;

import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class ItemUsageContext extends HolderBase<PlacementData> {

	public ItemUsageContext(PlacementData data) {
		super(data);
	}

	public BlockPos getBlockPos() {
		return new BlockPos(data.position());
	}

	public Vector3d getHitPos() {
		return new Vector3d(data.hitPosition());
	}

	@Nullable
	public PlayerEntity getPlayer() {
		return data.player() == null ? null : new PlayerEntity(data.player());
	}

	public Direction getPlayerFacing() {
		return data.getPlayerFacing();
	}

	public Direction getSide() {
		return data.side();
	}

	public ItemStack getStack() {
		return new ItemStack(data.itemStack());
	}

	public World getWorld() {
		return new World(data.world());
	}
}
