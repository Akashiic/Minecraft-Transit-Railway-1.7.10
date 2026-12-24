package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.tool.DummyInterface;

import javax.annotation.Nonnull;

public interface BlockWithEntity extends DummyInterface {

	@Nonnull
	BlockEntityExtension createBlockEntity(BlockPos pos, BlockState state);
}
