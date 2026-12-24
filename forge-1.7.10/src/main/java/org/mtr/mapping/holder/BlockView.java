package org.mtr.mapping.holder;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class BlockView extends HolderBase<IBlockAccess> {

	public BlockView(IBlockAccess data) {
		super(data);
	}

	public static BlockView cast(HolderBase<?> holder) {
		return new BlockView((IBlockAccess) holder.data);
	}

	@Nullable
	public BlockEntity getBlockEntity(BlockPos pos) {
		final TileEntity tileEntity = data.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
		return tileEntity == null ? null : new BlockEntity(tileEntity);
	}

	public BlockState getBlockState(BlockPos pos) {
		return new BlockState(WorldUtilities.getState(data, pos.data));
	}
}
