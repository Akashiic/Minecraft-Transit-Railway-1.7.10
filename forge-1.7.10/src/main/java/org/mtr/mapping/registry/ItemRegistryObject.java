package org.mtr.mapping.registry;

import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.Item;
import org.mtr.mapping.tool.RegistryObject;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public final class ItemRegistryObject extends RegistryObject<Item> {

	@Nullable
	private Item item;
	private final Identifier identifier;

	ItemRegistryObject(Identifier identifier) {
		this.identifier = identifier;
	}

	void set(Item item) {
		this.item = item;
	}

	@Override
	public Item get() {
		if (item == null) {
			throw new IllegalStateException(String.format("Item %s is not registered yet", identifier.data));
		}
		return item;
	}

	@Override
	public boolean isPresent() {
		return item != null;
	}

	@Override
	public void ifPresent(Consumer<Item> consumer) {
		if (item != null) {
			consumer.accept(item);
		}
	}
}
