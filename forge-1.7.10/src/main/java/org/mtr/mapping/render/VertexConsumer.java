package org.mtr.mapping.render;

import net.minecraft.client.renderer.OpenGlHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Collects vertices for one render layer at a time and draws them when the layer changes.
 */
public final class VertexConsumer {

	@Nullable
	private RenderLayerData renderLayer;
	private int vertexCount;
	private ByteBuffer buffer = BufferUtils.createByteBuffer(INITIAL_CAPACITY);

	private static int vertexBufferId;
	private static ByteBuffer lineBuffer = BufferUtils.createByteBuffer(0);
	private static final int INITIAL_CAPACITY = 0x40000;
	private static final int STRIDE = 32;
	private static final int OFFSET_TEXTURE = 12;
	private static final int OFFSET_COLOR = 20;
	private static final int OFFSET_LIGHT = 24;
	private static final int OFFSET_NORMAL = 28;
	private static final int VERTICES_PER_QUAD = 4;
	/**
	 * Lines are moved this much closer to the camera so that they are not hidden by the surface that they are on.
	 */
	private static final float LINE_SCALE = 1 - 1F / 256;
	private static final float SHADOW_LINE_SIZE = 1F / 32;
	private static final float LINE_NEAR = -0.05F;
	private static final FloatBuffer MATRIX_BUFFER = BufferUtils.createFloatBuffer(16);

	public void begin(RenderLayerData newRenderLayer) {
		if (!newRenderLayer.equals(renderLayer)) {
			flush();
			renderLayer = newRenderLayer;
		}
	}

	/**
	 * @param normal the direction in world space or {@code null} for no shading
	 */
	public void vertex(MatrixStack.Entry entry, float x, float y, float z, int r, int g, int b, int a, float u, float v, int light, @Nullable Vector3f normal) {
		if (renderLayer == null) {
			return;
		}

		if (buffer.remaining() < STRIDE) {
			final ByteBuffer newBuffer = BufferUtils.createByteBuffer(buffer.capacity() * 2);
			buffer.flip();
			newBuffer.put(buffer);
			buffer = newBuffer;
		}

		final float shade = normal == null || !renderLayer.type().usesDiffuseLighting ? 1 : DrawState.getDiffuseLight(normal);
		final Matrix4f pose = entry.pose();
		buffer.putFloat(pose.m00() * x + pose.m10() * y + pose.m20() * z + pose.m30());
		buffer.putFloat(pose.m01() * x + pose.m11() * y + pose.m21() * z + pose.m31());
		buffer.putFloat(pose.m02() * x + pose.m12() * y + pose.m22() * z + pose.m32());
		buffer.putFloat(u).putFloat(v);
		buffer.put((byte) (r * shade)).put((byte) (g * shade)).put((byte) (b * shade)).put((byte) a);
		buffer.putShort((short) (light & 0xFFFF)).putShort((short) (light >> 16 & 0xFFFF));
		// Only for shader packs, the shade is already part of the color
		if (normal == null) {
			buffer.put((byte) 0).put(Byte.MAX_VALUE).put((byte) 0).put((byte) 0);
		} else {
			buffer.put((byte) (normal.x * Byte.MAX_VALUE)).put((byte) (normal.y * Byte.MAX_VALUE)).put((byte) (normal.z * Byte.MAX_VALUE)).put((byte) 0);
		}
		vertexCount++;
	}

	public void flush() {
		if (renderLayer != null && vertexCount > 0) {
			buffer.flip();
			if (renderLayer.type() == RenderLayerData.Type.LINES) {
				final int lineVertexCount = convertLines();
				if (lineVertexCount > 0) {
					draw(renderLayer, lineBuffer, lineVertexCount);
				}
			} else {
				draw(renderLayer, buffer, vertexCount);
			}
		}
		buffer.clear();
		vertexCount = 0;
		renderLayer = null;
	}

	/**
	 * The vertices are drawn from a buffer of the graphics card because Angelica does not support a {@link ByteBuffer} that contains several attributes.
	 */
	private static void draw(RenderLayerData renderLayer, ByteBuffer buffer, int vertexCount) {
		DrawState.begin();
		DrawState.apply(renderLayer);
		if (vertexBufferId == 0) {
			vertexBufferId = GL15.glGenBuffers();
		}
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBufferId);
		GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_STREAM_DRAW);
		GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
		GL11.glVertexPointer(3, GL11.GL_FLOAT, STRIDE, 0);
		GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
		GL11.glColorPointer(4, GL11.GL_UNSIGNED_BYTE, STRIDE, OFFSET_COLOR);
		GL11.glEnableClientState(GL11.GL_NORMAL_ARRAY);
		GL11.glNormalPointer(GL11.GL_BYTE, STRIDE, OFFSET_NORMAL);

		if (renderLayer.type() != RenderLayerData.Type.LINES) {
			GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			GL11.glTexCoordPointer(2, GL11.GL_FLOAT, STRIDE, OFFSET_TEXTURE);
		}
		if (renderLayer.type().usesLightmap) {
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
			GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			GL11.glTexCoordPointer(2, GL11.GL_SHORT, STRIDE, OFFSET_LIGHT);
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
		}

		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

		final boolean isBeaconBeam = renderLayer.type() == RenderLayerData.Type.BEACON_BEAM;
		if (isBeaconBeam) {
			ShaderMod.beginBeaconBeam();
		}
		try {
			GL11.glDrawArrays(GL11.GL_QUADS, 0, vertexCount / VERTICES_PER_QUAD * VERTICES_PER_QUAD);
		} finally {
			if (isBeaconBeam) {
				ShaderMod.endBeaconBeam();
			}
		}

		if (renderLayer.type().usesLightmap) {
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
			GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
		}
		GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
		GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
		GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
		GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
		DrawState.end();
	}

	/**
	 * Replaces every line with a rectangle that faces the camera, same as newer versions. Graphics cards may not support wide lines.
	 *
	 * @return the number of vertices in {@link #lineBuffer}, which is 0 if everything is behind the camera
	 */
	private int convertLines() {
		final Matrix4f modelView = getMatrix(GL11.GL_MODELVIEW_MATRIX);
		final Matrix4f inverseModelView = new Matrix4f(modelView).invert();
		final Matrix4f projection = getMatrix(GL11.GL_PROJECTION_MATRIX);
		// Shader packs render shadows without perspective
		final boolean hasPerspective = projection.m23() != 0;
		// The size of half the line, at a distance of one block if there is perspective. The size in pixels has no meaning in shadows.
		final float lineWidth = DrawState.getLineWidth();
		final float offsetX = hasPerspective ? lineWidth / Display.getWidth() / projection.m00() : SHADOW_LINE_SIZE;
		final float offsetY = hasPerspective ? lineWidth / Display.getHeight() / projection.m11() : SHADOW_LINE_SIZE;

		if (lineBuffer.capacity() < buffer.limit() * 2) {
			lineBuffer = BufferUtils.createByteBuffer(buffer.limit() * 2);
		}
		lineBuffer.clear();
		final Vector3f start = new Vector3f();
		final Vector3f end = new Vector3f();
		final Vector3f position = new Vector3f();
		int newVertexCount = 0;

		for (int i = 0; i + 1 < vertexCount; i += 2) {
			final int startOffset = i * STRIDE;
			final int endOffset = startOffset + STRIDE;
			modelView.transformPosition(start.set(buffer.getFloat(startOffset), buffer.getFloat(startOffset + 4), buffer.getFloat(startOffset + 8))).mul(LINE_SCALE);
			modelView.transformPosition(end.set(buffer.getFloat(endOffset), buffer.getFloat(endOffset + 4), buffer.getFloat(endOffset + 8))).mul(LINE_SCALE);

			// The part behind the camera cannot be projected
			if (hasPerspective) {
				if (start.z > LINE_NEAR && end.z > LINE_NEAR) {
					continue;
				} else if (start.z > LINE_NEAR) {
					start.lerp(end, (LINE_NEAR - start.z) / (end.z - start.z));
				} else if (end.z > LINE_NEAR) {
					end.lerp(start, (LINE_NEAR - end.z) / (start.z - end.z));
				}
			}
			final float startDistance = hasPerspective ? -start.z : 1;
			final float endDistance = hasPerspective ? -end.z : 1;

			// The direction in pixels
			final float directionX = (end.x / endDistance - start.x / startDistance) / offsetX;
			final float directionY = (end.y / endDistance - start.y / startDistance) / offsetY;
			final float length = (float) Math.sqrt(directionX * directionX + directionY * directionY);
			if (length > 0) {
				final float sideX = -directionY / length * offsetX;
				final float sideY = directionX / length * offsetY;
				for (int j = 0; j < VERTICES_PER_QUAD; j++) {
					final Vector3f corner = j < 2 ? start : end;
					final float side = (j == 0 || j == 3 ? 1 : -1) * (j < 2 ? startDistance : endDistance);
					inverseModelView.transformPosition(position.set(corner.x + sideX * side, corner.y + sideY * side, corner.z));
					lineBuffer.putFloat(position.x).putFloat(position.y).putFloat(position.z);
					for (int k = OFFSET_TEXTURE; k < STRIDE; k += 4) {
						lineBuffer.putInt(buffer.getInt((j < 2 ? startOffset : endOffset) + k));
					}
				}
				newVertexCount += VERTICES_PER_QUAD;
			}
		}

		lineBuffer.flip();
		return newVertexCount;
	}

	private static Matrix4f getMatrix(int name) {
		MATRIX_BUFFER.clear();
		GL11.glGetFloat(name, MATRIX_BUFFER);
		MATRIX_BUFFER.rewind();
		return new Matrix4f(MATRIX_BUFFER);
	}
}
