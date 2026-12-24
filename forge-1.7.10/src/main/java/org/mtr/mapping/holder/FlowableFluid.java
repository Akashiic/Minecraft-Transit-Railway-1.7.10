package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import org.mtr.mapping.tool.HolderBase;

public final class FlowableFluid extends HolderBase<Block> {

	public FlowableFluid(Block data) {
		super(data);
	}

	public FluidState getStill(boolean falling) {
		return new FluidState(data);
	}
}
