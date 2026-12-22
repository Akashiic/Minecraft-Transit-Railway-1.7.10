package org.mtr.mapping.registry;

import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.tool.RegistryObject;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public final class BlockRegistryObject extends RegistryObject<Block> {

	@Nullable
	private Block block;
	private final Identifier identifier;

	BlockRegistryObject(Identifier identifier) {
		this.identifier = identifier;
	}

	void set(Block block) {
		this.block = block;
	}

	@Override
	public Block get() {
		if (block == null) {
			throw new IllegalStateException(String.format("Block %s is not registered yet", identifier.data));
		}
		return block;
	}

	@Override
	public boolean isPresent() {
		return block != null;
	}

	@Override
	public void ifPresent(Consumer<Block> consumer) {
		if (block != null) {
			consumer.accept(block);
		}
	}
}
