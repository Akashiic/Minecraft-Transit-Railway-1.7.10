package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.Frustum;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.tool.DummyClass;

public abstract class EntityRenderer<T extends EntityExtension> extends DummyClass {

	public EntityRenderer(Argument argument) {
	}

	public abstract void render(T entity, float yaw, float tickDelta, GraphicsHolder graphicsHolder, int light);

	public abstract Identifier getTexture2(T entity);

	public boolean shouldRender2(T entity, Frustum frustum, double x, double y, double z) {
		return true;
	}

	public static final class Argument {
	}
}
