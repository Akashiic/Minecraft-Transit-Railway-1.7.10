package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.tool.DummyClass;

public abstract class BlockEntityRenderer<T extends BlockEntityExtension> extends DummyClass {

	public BlockEntityRenderer(Argument argument) {
	}

	public abstract void render(T entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay);

	public boolean rendersOutsideBoundingBox2(T blockEntity) {
		return false;
	}

	public int getRenderDistance2() {
		return 0;
	}

	public boolean isInRenderDistance(T blockEntity, Vector3d position) {
		return true;
	}

	public static final class Argument {
	}
}
