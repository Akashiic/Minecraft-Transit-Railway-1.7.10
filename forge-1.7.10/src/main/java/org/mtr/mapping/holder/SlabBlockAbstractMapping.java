package org.mtr.mapping.holder;

import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.impl.StateProperties;
import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockExtension;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public abstract class SlabBlockAbstractMapping extends BlockExtension {

	private static final VoxelShape BOTTOM_SHAPE = new VoxelShape(VoxelShapeData.cuboid(0, 0, 0, 1, 0.5, 1));
	private static final VoxelShape TOP_SHAPE = new VoxelShape(VoxelShapeData.cuboid(0, 0.5, 0, 1, 1, 1));

	public SlabBlockAbstractMapping(BlockSettings blockSettings) {
		super(blockSettings);
		setDefaultState2(getDefaultState2().with(new Property<>(StateProperties.TYPE), SlabType.BOTTOM));
	}

	@Nonnull
	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return switch (state.get(new Property<>(StateProperties.TYPE))) {
			case DOUBLE -> VoxelShapes.fullCube();
			case TOP -> TOP_SHAPE;
			case BOTTOM -> BOTTOM_SHAPE;
		};
	}

	@Nullable
	@Override
	public BlockState getPlacementState2(ItemPlacementContext context) {
		final BlockState oldState = new BlockState(WorldUtilities.getState(context.data.world(), context.data.position()));
		if (oldState.data.block == getPrimaryBlock()) {
			return oldState.with(new Property<>(StateProperties.TYPE), SlabType.DOUBLE);
		} else {
			final boolean isBottom = context.getSide() == Direction.UP || context.getSide() != Direction.DOWN && context.data.hitPosition().yCoord - context.data.position().y() <= 0.5;
			return getDefaultState2().with(new Property<>(StateProperties.TYPE), isBottom ? SlabType.BOTTOM : SlabType.TOP);
		}
	}

	@Override
	public boolean canReplaceState(BlockState state, ItemPlacementContext context) {
		final PlacementData placementData = context.data;
		final SlabType slabType = state.get(new Property<>(StateProperties.TYPE));
		if (slabType == SlabType.DOUBLE || placementData.itemStack() == null || placementData.itemStack().getItem() != asItem2().data) {
			return false;
		} else if (placementData.replacingClicked()) {
			final boolean clickedTopHalf = placementData.hitPosition().yCoord - placementData.position().y() > 0.5;
			if (slabType == SlabType.BOTTOM) {
				return placementData.side() == Direction.UP || clickedTopHalf && placementData.side().getAxis().isHorizontal();
			} else {
				return placementData.side() == Direction.DOWN || !clickedTopHalf && placementData.side().getAxis().isHorizontal();
			}
		} else {
			return true;
		}
	}
}
