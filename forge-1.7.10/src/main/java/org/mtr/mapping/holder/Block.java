package org.mtr.mapping.holder;

import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.tool.HolderBase;

public final class Block extends HolderBase<net.minecraft.block.Block> {

	private static final int PIXELS_PER_BLOCK = 16;

	public Block(net.minecraft.block.Block data) {
		super(data);
	}

	public static VoxelShape createCuboidShape(double x1, double y1, double z1, double x2, double y2, double z2) {
		return new VoxelShape(VoxelShapeData.cuboid(x1 / PIXELS_PER_BLOCK, y1 / PIXELS_PER_BLOCK, z1 / PIXELS_PER_BLOCK, x2 / PIXELS_PER_BLOCK, y2 / PIXELS_PER_BLOCK, z2 / PIXELS_PER_BLOCK));
	}

	public static Block getBlockFromItem(Item item) {
		return new Block(net.minecraft.block.Block.getBlockFromItem(item.data));
	}

	public static int getRawIdFromState(BlockState state) {
		return WorldUtilities.getRawId(state.data);
	}

	public static BlockState getStateFromRawId(int stateId) {
		return new BlockState(WorldUtilities.getStateFromRawId(stateId));
	}

	public Item asItem() {
		return data instanceof BlockExtension blockExtension ? blockExtension.asItem2() : new Item(net.minecraft.item.Item.getItemFromBlock(data));
	}

	public BlockState getDefaultState() {
		return data instanceof BlockExtension blockExtension ? blockExtension.getDefaultState2() : new BlockState(StateData.get(data, 0));
	}

	public MapColor getDefaultMapColor() {
		return new MapColor(data.getMapColor(0).colorValue);
	}

	public String getTranslationKey() {
		return data instanceof BlockExtension blockExtension ? blockExtension.getTranslationKey2() : data.getUnlocalizedName() + ".name";
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Block block && data == block.data;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(data);
	}

	@Override
	public String toString() {
		return String.valueOf(data);
	}
}
