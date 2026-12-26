package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.tool.HolderBase;

public final class BlockState extends HolderBase<StateData> {

	public BlockState(StateData data) {
		super(data);
	}

	public org.mtr.mapping.holder.Block getBlock() {
		return new org.mtr.mapping.holder.Block(data.block, data.definition == null ? data.index : 0);
	}

	public boolean contains(Property<?> property) {
		return data.contains(property.data);
	}

	@SuppressWarnings("unchecked")
	public <T extends Comparable<T>> T get(Property<T> property) {
		return (T) data.getValue(property.data);
	}

	public <T extends Comparable<T>, U extends T> BlockState with(Property<T> property, U value) {
		return new BlockState(data.withValue(property.data, value));
	}

	public <T extends Comparable<T>> BlockState cycle(Property<T> property) {
		final T value = get(property);
		final int index = property.data.values().indexOf(value);
		return with(property, property.data.values().get((index + 1) % property.data.values().size()));
	}

	public boolean isAir() {
		return data.block.getMaterial() == Material.air;
	}

	public boolean isOf(org.mtr.mapping.holder.Block block) {
		return data.block == block.data;
	}

	public boolean isOpaqueFullCube(BlockView world, BlockPos pos) {
		return data.block instanceof BlockExtension blockExtension ? blockExtension.isOpaqueFullCube(data) : data.block.isOpaqueCube();
	}

	public boolean canReplace(ItemPlacementContext context) {
		final PlacementData placementData = context.data;
		if (data.block instanceof BlockExtension blockExtension) {
			return blockExtension.canReplaceState(this, context);
		} else {
			return data.block.isReplaceable(placementData.world(), placementData.position().x(), placementData.position().y(), placementData.position().z()) && (placementData.itemStack() == null || Block.getBlockFromItem(placementData.itemStack().getItem()) != data.block);
		}
	}

	public void updateNeighbors(WorldAccess world, BlockPos pos, int flags) {
		if (!world.data.isRemote) {
			WorldUtilities.updateNeighborShapes(world.data, pos.data, data, flags);
		}
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof BlockState blockState && data.equals(blockState.data);
	}

	@Override
	public int hashCode() {
		return data.hashCode();
	}

	@Override
	public String toString() {
		return data.toString();
	}
}
