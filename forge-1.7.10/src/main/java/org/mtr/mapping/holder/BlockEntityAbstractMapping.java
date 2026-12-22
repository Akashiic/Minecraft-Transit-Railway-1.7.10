package org.mtr.mapping.holder;

import net.minecraft.tileentity.TileEntity;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockWithEntity;

import javax.annotation.Nullable;

public abstract class BlockEntityAbstractMapping extends TileEntity {

	private StateData lastState;

	public BlockEntityAbstractMapping(@Nullable BlockState blockState) {
		lastState = blockState == null ? null : blockState.data;
	}

	/**
	 * @return the state of the block that this belongs to; the last known state if the block has already been removed
	 */
	public BlockState getCachedState2() {
		if (worldObj != null) {
			final StateData state = WorldUtilities.getState(worldObj, xCoord, yCoord, zCoord);
			if (lastState == null || state.block instanceof BlockWithEntity) {
				lastState = state;
			}
		}
		return new BlockState(lastState);
	}

	public BlockPos getPos2() {
		return new BlockPos(xCoord, yCoord, zCoord);
	}

	@Nullable
	public World getWorld2() {
		return worldObj == null ? null : new World(worldObj);
	}

	public void markDirty2() {
		super.markDirty();
	}

	public void markRemoved2() {
		super.invalidate();
	}

	@Override
	public final void invalidate() {
		markRemoved2();
	}
}
