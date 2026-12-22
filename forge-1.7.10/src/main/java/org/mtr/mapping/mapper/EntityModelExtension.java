package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.EntityAbstractMapping;
import org.mtr.mapping.holder.EntityModelAbstractMapping;

public abstract class EntityModelExtension<T extends EntityAbstractMapping> extends EntityModelAbstractMapping<T> implements ModelHelper {

	private final int textureWidth;
	private final int textureHeight;

	public EntityModelExtension(int textureWidth, int textureHeight) {
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
	}

	public final ModelPartExtension createModelPart() {
		return new ModelPartExtension(textureWidth, textureHeight);
	}

	public final void buildModel() {
	}
}
