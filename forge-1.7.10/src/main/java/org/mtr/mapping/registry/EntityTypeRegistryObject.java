package org.mtr.mapping.registry;

import org.mtr.mapping.holder.EntityType;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.mapper.EntityExtension;
import org.mtr.mapping.tool.RegistryObject;

import java.util.function.Consumer;

public final class EntityTypeRegistryObject<T extends EntityExtension> extends RegistryObject<EntityType<T>> {

	private final EntityType<T> entityType;

	EntityTypeRegistryObject(Identifier identifier) {
		entityType = new EntityType<>(identifier.data);
	}

	@Override
	public EntityType<T> get() {
		return entityType;
	}

	@Override
	public boolean isPresent() {
		return true;
	}

	@Override
	public void ifPresent(Consumer<EntityType<T>> consumer) {
		consumer.accept(entityType);
	}
}
