package org.mtr.mapping.holder;

import net.minecraft.init.Blocks;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.tool.HolderBase;

public final class Block extends HolderBase<net.minecraft.block.Block> {

	private static final int PIXELS_PER_BLOCK = 16;

	/**
	 * Vanilla blocks of this version keep their variants in the metadata, which only matters for their names.
	 */
	private final int metadata;

	public Block(net.minecraft.block.Block data) {
		this(data, 0);
	}

	Block(net.minecraft.block.Block data, int metadata) {
		super(data);
		this.metadata = metadata;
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

	/**
	 * The variants of a block, such as the colors of wool, also have different map colors.
	 */
	public MapColor getDefaultMapColor() {
		return new MapColor(data.getMapColor(metadata).colorValue);
	}

	public String getTranslationKey() {
		if (data instanceof BlockExtension blockExtension) {
			return blockExtension.getTranslationKey2();
		} else if (data == Blocks.air) {
			return "block.minecraft.air";
		} else {
			// The item knows the name of the variant, such as the color of wool
			final net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(data);
			return (item == null ? data.getUnlocalizedName() : new net.minecraft.item.ItemStack(data, 1, data.damageDropped(metadata)).getUnlocalizedName()) + ".name";
		}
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
