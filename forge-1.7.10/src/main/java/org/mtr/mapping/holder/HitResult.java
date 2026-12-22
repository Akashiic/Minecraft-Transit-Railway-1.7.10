package org.mtr.mapping.holder;

import net.minecraft.util.MovingObjectPosition;
import org.mtr.mapping.tool.HolderBase;

public final class HitResult extends HolderBase<MovingObjectPosition> {

	public HitResult(MovingObjectPosition data) {
		super(data);
	}

	public Vector3d getPos() {
		return new Vector3d(data.hitVec);
	}
}
