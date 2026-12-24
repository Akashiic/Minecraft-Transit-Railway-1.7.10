package org.mtr.mapping.holder;

import javax.annotation.Nullable;

@FunctionalInterface
public interface BlockColorProvider {

	int getColor2(BlockState blockState, @Nullable BlockRenderView blockRenderView, @Nullable BlockPos blockPos, int tintIndex);
}
