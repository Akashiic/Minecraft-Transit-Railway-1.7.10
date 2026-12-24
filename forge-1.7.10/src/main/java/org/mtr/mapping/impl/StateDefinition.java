package org.mtr.mapping.impl;

import net.minecraft.block.Block;

import javax.annotation.Nullable;
import java.util.List;

/**
 * All states of a block. Minecraft 1.7.10 stores only 16 variants (4 bits of metadata) for each block ID, so a block with more states uses as many IDs as it needs.
 * State {@code n} is stored as ID number {@code n / 16} of that block with metadata {@code n % 16}.
 */
public final class StateDefinition {

	private final StateProperty<?>[] properties;
	private final int[] multipliers;
	private final StateData[] states;
	private final Block[] blocks;
	private final boolean waterloggable;

	public static final int STATES_PER_BLOCK = 16;

	public StateDefinition(Block primaryBlock, List<StateProperty<?>> properties) {
		// Water cannot share a position with a block in this version, so the property is accepted everywhere but never takes up any states. See WaterRestorer.
		waterloggable = properties.contains(StateProperties.WATERLOGGED);
		this.properties = properties.stream().filter(property -> property != StateProperties.WATERLOGGED).distinct().toArray(StateProperty[]::new);
		multipliers = new int[this.properties.length];
		int stateCount = 1;
		for (int i = 0; i < this.properties.length; i++) {
			multipliers[i] = stateCount;
			stateCount *= this.properties[i].values().size();
		}

		states = new StateData[stateCount];
		for (int i = 0; i < stateCount; i++) {
			states[i] = new StateData(primaryBlock, i, this);
		}
		blocks = new Block[(stateCount + STATES_PER_BLOCK - 1) / STATES_PER_BLOCK];
		blocks[0] = primaryBlock;
	}

	public StateProperty<?>[] getProperties() {
		return properties;
	}

	public boolean isWaterloggable() {
		return waterloggable;
	}

	public int getStateCount() {
		return states.length;
	}

	public StateData getState(int index) {
		return states[index < states.length ? index : 0];
	}

	public int getBlockCount() {
		return blocks.length;
	}

	public Block getBlock(int blockIndex) {
		return blocks[blockIndex];
	}

	public void setBlock(int blockIndex, Block block) {
		blocks[blockIndex] = block;
	}

	/**
	 * @return the current value or {@code null} if this block does not have the property
	 */
	@Nullable
	public Object getValue(int index, StateProperty<?> property) {
		for (int i = 0; i < properties.length; i++) {
			if (properties[i] == property) {
				return property.values().get(index / multipliers[i] % property.values().size());
			}
		}
		return property == StateProperties.WATERLOGGED ? Boolean.FALSE : null;
	}

	public StateData withValue(int index, StateProperty<?> property, Object value) {
		for (int i = 0; i < properties.length; i++) {
			if (properties[i] == property) {
				final int valueCount = property.values().size();
				final int newValueIndex = property.values().indexOf(value);
				if (newValueIndex < 0) {
					throw new IllegalArgumentException(String.format("Cannot set property %s to %s", property, value));
				}
				return states[index + (newValueIndex - index / multipliers[i] % valueCount) * multipliers[i]];
			}
		}

		if (property == StateProperties.WATERLOGGED) {
			return states[index];
		} else {
			throw new IllegalArgumentException(String.format("Cannot set property %s as it does not exist", property));
		}
	}
}
