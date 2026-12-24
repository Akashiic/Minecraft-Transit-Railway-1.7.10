package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import org.mtr.mapping.tool.HolderBase;

public final class FluidState extends HolderBase<Block> {

	public FluidState(Block data) {
		super(data);
	}

	public Fluid getFluid() {
		return new Fluid(data);
	}
}
