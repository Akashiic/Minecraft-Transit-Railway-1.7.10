package org.mtr.mapping.mapper;

import org.joml.Vector3f;
import org.mtr.mapping.render.MatrixStack;
import org.mtr.mapping.render.ModelCuboid;
import org.mtr.mapping.render.VertexConsumer;

import java.util.ArrayList;
import java.util.List;

/**
 * A group of boxes. One unit is a sixteenth of a block.
 * <br>
 * Same as in newer versions: {@link #setPivot} and {@link #setRotation} only affect the boxes and children that are added afterwards.
 * The position used for rendering is applied on top of that.
 */
public final class ModelPartExtension {

	private int textureOffsetU;
	private int textureOffsetV;
	private Transform transform = Transform.NONE;
	private Transform nextTransform = Transform.NONE;
	private final int textureWidth;
	private final int textureHeight;
	private final List<TransformedCuboid> cuboids = new ArrayList<>();
	private final List<ModelPartExtension> children = new ArrayList<>();

	private static final int PIXELS_PER_BLOCK = 16;

	ModelPartExtension(int textureWidth, int textureHeight) {
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
	}

	public void setPivot(float x, float y, float z) {
		nextTransform = new Transform(x, y, z, nextTransform.rotationX, nextTransform.rotationY, nextTransform.rotationZ);
	}

	public ModelPartExtension setTextureUVOffset(int textureOffsetU, int textureOffsetV) {
		this.textureOffsetU = textureOffsetU;
		this.textureOffsetV = textureOffsetV;
		return this;
	}

	public void setRotation(float rotationX, float rotationY, float rotationZ) {
		nextTransform = new Transform(nextTransform.pivotX, nextTransform.pivotY, nextTransform.pivotZ, rotationX, rotationY, rotationZ);
	}

	public ModelPartExtension addChild() {
		final ModelPartExtension modelPartExtension = new ModelPartExtension(textureWidth, textureHeight);
		modelPartExtension.transform = nextTransform;
		children.add(modelPartExtension);
		return modelPartExtension;
	}

	public void addCuboid(float x, float y, float z, int sizeX, int sizeY, int sizeZ, float inflation, boolean mirrored) {
		cuboids.add(new TransformedCuboid(new ModelCuboid(textureOffsetU, textureOffsetV, x, y, z, sizeX, sizeY, sizeZ, inflation, mirrored, textureWidth, textureHeight), nextTransform));
	}

	public void setOffset(float x, int y, float z) {
		transform = new Transform(x, y, z, transform.rotationX, transform.rotationY, transform.rotationZ);
	}

	public void render(GraphicsHolder graphicsHolder, float x, float z, float rotateY, int light, int overlay) {
		render(graphicsHolder, x, 0, z, rotateY, light, overlay);
	}

	public void render(GraphicsHolder graphicsHolder, float x, float y, float z, float rotateY, int light, int overlay) {
		transform = new Transform(x, y, z, transform.rotationX, rotateY, transform.rotationZ);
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
		transform.apply(matrixStack);

		for (final TransformedCuboid transformedCuboid : cuboids) {
			matrixStack.push();
			transformedCuboid.transform.apply(matrixStack);
			final MatrixStack.Entry entry = matrixStack.peek();
			for (final ModelCuboid.Quad quad : transformedCuboid.cuboid.quads) {
				final Vector3f normal = entry.transformNormal(quad.normalX(), quad.normalY(), quad.normalZ());
				for (final ModelCuboid.Vertex vertex : quad.vertices()) {
					modelVertexConsumer.accept(entry, vertex.x() / PIXELS_PER_BLOCK, vertex.y() / PIXELS_PER_BLOCK, vertex.z() / PIXELS_PER_BLOCK, vertex.u(), vertex.v(), normal);
				}
			}
			matrixStack.pop();
		}

		children.forEach(child -> child.render(matrixStack, modelVertexConsumer));
		matrixStack.pop();
	}

	@FunctionalInterface
	interface ModelVertexConsumer {
		void accept(MatrixStack.Entry entry, float x, float y, float z, float u, float v, Vector3f normal);
	}

	private record TransformedCuboid(ModelCuboid cuboid, Transform transform) {
	}

	private record Transform(float pivotX, float pivotY, float pivotZ, float rotationX, float rotationY, float rotationZ) {

		private static final Transform NONE = new Transform(0, 0, 0, 0, 0, 0);

		private void apply(MatrixStack matrixStack) {
			if (pivotX != 0 || pivotY != 0 || pivotZ != 0) {
				matrixStack.translate(pivotX / PIXELS_PER_BLOCK, pivotY / PIXELS_PER_BLOCK, pivotZ / PIXELS_PER_BLOCK);
			}
			if (rotationZ != 0) {
				matrixStack.rotateZ(rotationZ);
			}
			if (rotationY != 0) {
				matrixStack.rotateY(rotationY);
			}
			if (rotationX != 0) {
				matrixStack.rotateX(rotationX);
			}
		}
	}
}
