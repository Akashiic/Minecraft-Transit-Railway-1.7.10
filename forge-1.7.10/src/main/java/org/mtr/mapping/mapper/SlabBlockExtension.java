package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.SlabBlockAbstractMapping;
import org.mtr.mapping.holder.SlabType;
import org.mtr.mapping.impl.StateProperties;
import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.tool.HolderBase;

import java.util.List;

public class SlabBlockExtension extends SlabBlockAbstractMapping {

	public static final StateProperty<SlabType> TYPE = StateProperties.TYPE;
	public static final StateProperty<Boolean> WATERLOGGED = StateProperties.WATERLOGGED;

	public SlabBlockExtension(BlockSettings blockSettings) {
		super(blockSettings);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(new Property<>(TYPE));
		properties.add(new Property<>(WATERLOGGED));
	}

	public static SlabType getType(BlockState state) {
		return state.get(new Property<>(TYPE));
	}
}
