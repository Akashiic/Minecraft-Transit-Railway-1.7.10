package org.mtr.mapping.holder;

import net.minecraft.util.MovingObjectPosition;
import org.mtr.mapping.impl.IntPosition;
import org.mtr.mapping.tool.HolderBase;

public final class BlockHitResult extends HolderBase<MovingObjectPosition> {

	public BlockHitResult(MovingObjectPosition data) {
		super(data);
	}

	public Vector3d getPos() {
		return new Vector3d(data.hitVec);
	}

	public Direction getSide() {
		return Direction.fromSide(data.sideHit);
	}

	public BlockPos getBlockPos() {
		return new BlockPos(new IntPosition(data.blockX, data.blockY, data.blockZ));
	}
}
