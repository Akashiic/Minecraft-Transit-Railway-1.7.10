package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import org.mtr.mapping.tool.HolderBase;

public class Fluid extends HolderBase<Block> {

	public Fluid(Block data) {
		super(data);
	}

	public static Fluid cast(HolderBase<?> holder) {
		return new Fluid((Block) holder.data);
	}
}
