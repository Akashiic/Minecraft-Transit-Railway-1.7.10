package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import org.mtr.mapping.mapper.SlabBlockExtension;
import org.mtr.mapping.tool.HolderBase;

public final class SlabBlock extends HolderBase<Block> {

	public SlabBlock(Block data) {
		super(data);
	}

	public static boolean isInstance(HolderBase<?> holder) {
		return holder.data instanceof BlockSlab || holder.data instanceof SlabBlockExtension;
	}
}
