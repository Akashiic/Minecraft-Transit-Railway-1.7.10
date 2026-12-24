package org.mtr.mapping.impl;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.init.Blocks;
import org.mtr.mapping.holder.SlabType;

import javax.annotation.Nullable;

/**
 * The state of a block. For blocks of this mod, {@link #index} is a position in the {@link #definition}. For any other block, it is the metadata.
 */
public final class StateData {

	/**
	 * The block that identifies this state. If the block uses multiple IDs, this is always the first one.
	 */
	public final Block block;
	public final int index;
	@Nullable
	public final StateDefinition definition;

	StateData(Block block, int index, @Nullable StateDefinition definition) {
		this.block = block;
		this.index = index;
		this.definition = definition;
	}

	public static StateData get(Block block, int metadata) {
		if (block instanceof StatefulBlock statefulBlock) {
			return statefulBlock.getStateDefinition().getState(statefulBlock.getBlockIndex() * StateDefinition.STATES_PER_BLOCK + metadata);
		} else {
			return new StateData(block, metadata, null);
		}
	}

	/**
	 * @return the block to put into the world
	 */
	public Block getStoredBlock() {
		return definition == null ? block : definition.getBlock(index / StateDefinition.STATES_PER_BLOCK);
	}

	/**
	 * @return the metadata to put into the world
	 */
	public int getStoredMetadata() {
		return definition == null ? index : index % StateDefinition.STATES_PER_BLOCK;
	}

	public boolean contains(StateProperty<?> property) {
		if (definition == null) {
			return property == StateProperties.TYPE && block instanceof BlockSlab;
		} else {
			return definition.getValue(index, property) != null;
		}
	}

	/**
	 * @param propertyName the name of a property in block state definition files and loot tables
	 * @return the name of the value or {@code null} if this block does not have the property
	 */
	@Nullable
	public String getValueName(String propertyName) {
		if (definition != null) {
			for (final StateProperty<?> property : definition.getProperties()) {
				if (property.name().equals(propertyName)) {
					return property.getName(getValue(property));
				}
			}
		}
		return propertyName.equals(StateProperties.WATERLOGGED.name()) ? "false" : null;
	}

	public Object getValue(StateProperty<?> property) {
		final Object value;
		if (definition != null) {
			value = definition.getValue(index, property);
		} else if (property == StateProperties.TYPE && block instanceof BlockSlab) {
			value = block.isOpaqueCube() ? SlabType.DOUBLE : (index & 8) == 0 ? SlabType.BOTTOM : SlabType.TOP;
		} else {
			value = property == StateProperties.WATERLOGGED ? Boolean.FALSE : null;
		}

		if (value == null) {
			throw new IllegalArgumentException(String.format("Cannot get property %s as it does not exist in %s", property, block));
		} else {
			return value;
		}
	}

	public StateData withValue(StateProperty<?> property, Object value) {
		if (definition != null) {
			return definition.withValue(index, property, value);
		} else if (property == StateProperties.TYPE && block instanceof BlockSlab) {
			if (value == SlabType.DOUBLE) {
				return new StateData(getDoubleSlab(block), index & 7, null);
			} else {
				return new StateData(block, value == SlabType.TOP ? index | 8 : index & 7, null);
			}
		} else if (property == StateProperties.WATERLOGGED) {
			return this;
		} else {
			throw new IllegalArgumentException(String.format("Cannot set property %s as it does not exist in %s", property, block));
		}
	}

	private static Block getDoubleSlab(Block block) {
		if (block == Blocks.stone_slab) {
			return Blocks.double_stone_slab;
		} else if (block == Blocks.wooden_slab) {
			return Blocks.double_wooden_slab;
		} else {
			return block;
		}
	}

	@Override
	public boolean equals(Object object) {
		return this == object || object instanceof StateData stateData && stateData.block == block && stateData.index == index;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(block) * 31 + index;
	}

	@Override
	public String toString() {
		final StringBuilder stringBuilder = new StringBuilder("Block{").append(Block.blockRegistry.getNameForObject(block)).append('}');
		if (definition == null) {
			stringBuilder.append('[').append(index).append(']');
		} else {
			for (final StateProperty<?> property : definition.getProperties()) {
				stringBuilder.append('[').append(property.name()).append('=').append(property.getName(getValue(property))).append(']');
			}
		}
		return stringBuilder.toString();
	}
}
