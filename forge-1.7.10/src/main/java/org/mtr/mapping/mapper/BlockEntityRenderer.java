package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.tool.DummyClass;

public abstract class BlockEntityRenderer<T extends BlockEntityExtension> extends DummyClass {

	private static final int DEFAULT_RENDER_DISTANCE = 64;

	public BlockEntityRenderer(Argument argument) {
	}

	public abstract void render(T entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay);

	public boolean rendersOutsideBoundingBox2(T blockEntity) {
		return false;
	}

	/**
	 * @return the distance in blocks
	 */
	public int getRenderDistance2() {
		return DEFAULT_RENDER_DISTANCE;
	}

	/**
	 * @param position the position of the camera
	 */
	public boolean isInRenderDistance(T blockEntity, Vector3d position) {
		return blockEntity.getDistanceFrom(position.getXMapped(), position.getYMapped(), position.getZMapped()) < getRenderDistance2() * getRenderDistance2();
	}

	public static final class Argument {
	}
}
