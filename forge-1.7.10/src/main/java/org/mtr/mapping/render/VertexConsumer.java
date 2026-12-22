package org.mtr.mapping.render;

import net.minecraft.client.renderer.OpenGlHelper;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;

/**
 * Collects vertices for one render layer at a time and draws them when the layer changes.
 */
public final class VertexConsumer {

	@Nullable
	private RenderLayerData renderLayer;
	private int vertexCount;
	private ByteBuffer buffer = BufferUtils.createByteBuffer(INITIAL_CAPACITY);

	private static final int INITIAL_CAPACITY = 0x40000;
	private static final int STRIDE = 28;
	private static final int OFFSET_TEXTURE = 12;
	private static final int OFFSET_COLOR = 20;
	private static final int OFFSET_LIGHT = 24;
	private static final int VERTICES_PER_QUAD = 4;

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
		final org.joml.Matrix4f pose = entry.pose();
		buffer.putFloat(pose.m00() * x + pose.m10() * y + pose.m20() * z + pose.m30());
		buffer.putFloat(pose.m01() * x + pose.m11() * y + pose.m21() * z + pose.m31());
		buffer.putFloat(pose.m02() * x + pose.m12() * y + pose.m22() * z + pose.m32());
		buffer.putFloat(u).putFloat(v);
		buffer.put((byte) (r * shade)).put((byte) (g * shade)).put((byte) (b * shade)).put((byte) a);
		buffer.putShort((short) (light & 0xFFFF)).putShort((short) (light >> 16 & 0xFFFF));
		vertexCount++;
	}

	public void flush() {
		if (renderLayer != null && vertexCount > 0) {
			buffer.flip();
			DrawState.begin();
			DrawState.apply(renderLayer);
			GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
			buffer.position(0);
			GL11.glVertexPointer(3, GL11.GL_FLOAT, STRIDE, buffer);
			buffer.position(OFFSET_COLOR);
			GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
			GL11.glColorPointer(4, GL11.GL_UNSIGNED_BYTE, STRIDE, buffer);

			if (renderLayer.type() != RenderLayerData.Type.LINES) {
				buffer.position(OFFSET_TEXTURE);
				GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
				GL11.glTexCoordPointer(2, GL11.GL_FLOAT, STRIDE, buffer);
			}
			if (renderLayer.type().usesLightmap) {
				buffer.position(OFFSET_LIGHT);
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
				GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
				GL11.glTexCoordPointer(2, GL11.GL_SHORT, STRIDE, buffer);
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			}

			GL11.glDrawArrays(renderLayer.type() == RenderLayerData.Type.LINES ? GL11.GL_LINES : GL11.GL_QUADS, 0, renderLayer.type() == RenderLayerData.Type.LINES ? vertexCount : vertexCount / VERTICES_PER_QUAD * VERTICES_PER_QUAD);

			if (renderLayer.type().usesLightmap) {
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
				GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			}
			GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
			GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
			DrawState.end();
		}
		buffer.clear();
		vertexCount = 0;
		renderLayer = null;
	}
}
