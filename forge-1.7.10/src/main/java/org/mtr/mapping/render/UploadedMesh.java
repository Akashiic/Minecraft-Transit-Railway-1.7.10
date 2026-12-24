package org.mtr.mapping.render;

import net.minecraft.client.renderer.OpenGlHelper;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * A mesh in the memory of the graphics card.
 */
public final class UploadedMesh {

	public final MaterialProperties materialProperties;
	private final int vertexBufferId;
	private final int indexBufferId;
	private final int indexCount;

	static final int STRIDE = 24;
	private static final int OFFSET_TEXTURE = 12;
	private static final int OFFSET_NORMAL = 20;

	UploadedMesh(MaterialProperties materialProperties, ByteBuffer vertexBuffer, IntBuffer indexBuffer) {
		this.materialProperties = materialProperties;
		indexCount = indexBuffer.limit();
		vertexBufferId = GL15.glGenBuffers();
		indexBufferId = GL15.glGenBuffers();
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBufferId);
		GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertexBuffer, GL15.GL_STATIC_DRAW);
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
		GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBufferId);
		GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL15.GL_STATIC_DRAW);
		GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
	}

	/**
	 * @param color the RGBA color
	 */
	void draw(Matrix4f matrix, int color, int light) {
		GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBufferId);
		GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBufferId);
		GL11.glVertexPointer(3, GL11.GL_FLOAT, STRIDE, 0);
		GL11.glTexCoordPointer(2, GL11.GL_FLOAT, STRIDE, OFFSET_TEXTURE);
		GL11.glNormalPointer(GL11.GL_BYTE, STRIDE, OFFSET_NORMAL);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		GL11.glColor4ub((byte) (color >> 24 & 0xFF), (byte) (color >> 16 & 0xFF), (byte) (color >> 8 & 0xFF), (byte) (color & 0xFF));
		GL11.glPushMatrix();
		MatrixStack.applyToOpenGL(matrix);
		GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0);
		GL11.glPopMatrix();
	}

	public void close() {
		GL15.glDeleteBuffers(vertexBufferId);
		GL15.glDeleteBuffers(indexBufferId);
	}
}
