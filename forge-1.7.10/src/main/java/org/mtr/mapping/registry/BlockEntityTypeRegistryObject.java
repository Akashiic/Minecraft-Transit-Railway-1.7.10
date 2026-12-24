package org.mtr.mapping.registry;

import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.tool.RegistryObject;

import java.util.function.Consumer;

public final class BlockEntityTypeRegistryObject<T extends BlockEntityExtension> extends RegistryObject<BlockEntityType<T>> {

	private final BlockEntityType<T> blockEntityType;

	BlockEntityTypeRegistryObject(Identifier identifier) {
		blockEntityType = new BlockEntityType<>(identifier.data);
	}

	@Override
	public BlockEntityType<T> get() {
		return blockEntityType;
	}

	@Override
	public boolean isPresent() {
		return true;
	}

	@Override
	public void ifPresent(Consumer<BlockEntityType<T>> consumer) {
		consumer.accept(blockEntityType);
	}
}
