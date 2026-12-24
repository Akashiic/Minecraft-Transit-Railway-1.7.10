package org.mtr.mapping.mapper;

import org.joml.Matrix4f;
import org.mtr.mapping.render.BatchManager;
import org.mtr.mapping.render.ShaderMod;
import org.mtr.mapping.tool.DummyClass;

public final class OptimizedRenderer extends DummyClass {

	private final BatchManager batchManager = new BatchManager();

	public void beginReload() {
	}

	public void finishReload() {
	}

	/**
	 * @param color the ARGB color for models that do not have their own color
	 */
	public void queue(OptimizedModel optimizedModel, GraphicsHolder graphicsHolder, int color, int light) {
		final Matrix4f matrix = new Matrix4f(graphicsHolder.matrixStack.peek().pose());
		final int rgbaColor = color << 8 | color >>> 24;
		optimizedModel.uploadedMeshes.forEach(uploadedMesh -> batchManager.queue(uploadedMesh, matrix, rgbaColor, light));
	}

	public void render(boolean renderTranslucent) {
		batchManager.drawAll(renderTranslucent);
	}

	/**
	 * @return whether a shader pack is rendering the world from the direction of the sun, which happens in addition to the normal rendering
	 */
	public static boolean renderingShadows() {
		return ShaderMod.isRenderingShadows();
	}

	/**
	 * @return {@code true} because models can be stored on the graphics card in this version
	 */
	public static boolean hasOptimizedRendering() {
		return true;
	}
}
