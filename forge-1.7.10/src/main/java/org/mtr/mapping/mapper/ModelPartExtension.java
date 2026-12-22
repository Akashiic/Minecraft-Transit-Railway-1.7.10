package org.mtr.mapping.mapper;

import org.joml.Vector3f;
import org.mtr.mapping.render.MatrixStack;
import org.mtr.mapping.render.ModelCuboid;
import org.mtr.mapping.render.VertexConsumer;

import java.util.ArrayList;
import java.util.List;

/**
 * A group of boxes. One unit is a sixteenth of a block.
 */
public final class ModelPartExtension {

	private int textureOffsetU;
	private int textureOffsetV;
	private float pivotX;
	private float pivotY;
	private float pivotZ;
	private float rotationX;
	private float rotationY;
	private float rotationZ;
	private final int textureWidth;
	private final int textureHeight;
	private final List<ModelCuboid> cuboids = new ArrayList<>();
	private final List<ModelPartExtension> children = new ArrayList<>();

	private static final int PIXELS_PER_BLOCK = 16;

	ModelPartExtension(int textureWidth, int textureHeight) {
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
	}

	public void setPivot(float x, float y, float z) {
		pivotX = x;
		pivotY = y;
		pivotZ = z;
	}

	public ModelPartExtension setTextureUVOffset(int textureOffsetU, int textureOffsetV) {
		this.textureOffsetU = textureOffsetU;
		this.textureOffsetV = textureOffsetV;
		return this;
	}

	public void setRotation(float rotationX, float rotationY, float rotationZ) {
		this.rotationX = rotationX;
		this.rotationY = rotationY;
		this.rotationZ = rotationZ;
	}

	public ModelPartExtension addChild() {
		final ModelPartExtension modelPartExtension = new ModelPartExtension(textureWidth, textureHeight);
		children.add(modelPartExtension);
		return modelPartExtension;
	}

	public void addCuboid(float x, float y, float z, int sizeX, int sizeY, int sizeZ, float inflation, boolean mirrored) {
		cuboids.add(new ModelCuboid(textureOffsetU, textureOffsetV, x, y, z, sizeX, sizeY, sizeZ, inflation, mirrored, textureWidth, textureHeight));
	}

	public void setOffset(float x, int y, float z) {
		setPivot(x, y, z);
	}

	public void render(GraphicsHolder graphicsHolder, float x, float z, float rotateY, int light, int overlay) {
		render(graphicsHolder, x, 0, z, rotateY, light, overlay);
	}

	public void render(GraphicsHolder graphicsHolder, float x, float y, float z, float rotateY, int light, int overlay) {
		setPivot(x, y, z);
		rotationY = rotateY;
		final VertexConsumer vertexConsumer = graphicsHolder.vertexConsumer;
		if (vertexConsumer != null) {
			render(graphicsHolder.matrixStack, (entry, vertexX, vertexY, vertexZ, u, v, normal) -> vertexConsumer.vertex(entry, vertexX, vertexY, vertexZ, 0xFF, 0xFF, 0xFF, 0xFF, u, v, light, normal));
		}
	}

	void render(MatrixStack matrixStack, ModelVertexConsumer modelVertexConsumer) {
		if (cuboids.isEmpty() && children.isEmpty()) {
			return;
		}

		matrixStack.push();
		matrixStack.translate(pivotX / PIXELS_PER_BLOCK, pivotY / PIXELS_PER_BLOCK, pivotZ / PIXELS_PER_BLOCK);
		if (rotationZ != 0) {
			matrixStack.rotateZ(rotationZ);
		}
		if (rotationY != 0) {
			matrixStack.rotateY(rotationY);
		}
		if (rotationX != 0) {
			matrixStack.rotateX(rotationX);
		}

		final MatrixStack.Entry entry = matrixStack.peek();
		for (final ModelCuboid cuboid : cuboids) {
			for (final ModelCuboid.Quad quad : cuboid.quads) {
				final Vector3f normal = entry.transformNormal(quad.normalX(), quad.normalY(), quad.normalZ());
				for (final ModelCuboid.Vertex vertex : quad.vertices()) {
					modelVertexConsumer.accept(entry, vertex.x() / PIXELS_PER_BLOCK, vertex.y() / PIXELS_PER_BLOCK, vertex.z() / PIXELS_PER_BLOCK, vertex.u(), vertex.v(), normal);
				}
			}
		}

		children.forEach(child -> child.render(matrixStack, modelVertexConsumer));
		matrixStack.pop();
	}

	@FunctionalInterface
	interface ModelVertexConsumer {
		void accept(MatrixStack.Entry entry, float x, float y, float z, float u, float v, Vector3f normal);
	}
}
