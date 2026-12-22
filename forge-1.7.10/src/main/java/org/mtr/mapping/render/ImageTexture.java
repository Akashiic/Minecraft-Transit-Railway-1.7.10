package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.IResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.IntBuffer;

/**
 * A texture with an image that can be changed.
 */
public final class ImageTexture extends AbstractTexture {

	public final ImageData imageData;
	private boolean needsUpload = true;

	private static IntBuffer buffer;

	public ImageTexture(ImageData imageData) {
		this.imageData = imageData;
		if (Minecraft.getMinecraft().func_152345_ab()) {
			upload();
		}
	}

	public void upload() {
		needsUpload = false;
		buffer = imageData.toBuffer(buffer);
		final int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, super.getGlTextureId());
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, imageData.width, imageData.height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
	}

	/**
	 * Images from other threads are uploaded when they are used for the first time.
	 */
	@Override
	public int getGlTextureId() {
		if (needsUpload) {
			upload();
		}
		return super.getGlTextureId();
	}

	@Override
	public void loadTexture(IResourceManager resourceManager) {
	}
}
