package org.mtr.mapping.holder;

import net.minecraft.init.Blocks;
import org.mtr.mapping.tool.HolderBase;

public final class Fluids extends HolderBase<Object> {

	private Fluids(Object data) {
		super(data);
	}

	public static FlowableFluid getWaterMapped() {
		return new FlowableFluid(Blocks.water);
	}
}
