package org.mtr.mapping.holder;

import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.HolderBase;

public final class TextureManager extends HolderBase<net.minecraft.client.renderer.texture.TextureManager> {

	private static int dynamicTextureCount;

	public TextureManager(net.minecraft.client.renderer.texture.TextureManager data) {
		super(data);
	}

	public void bindTexture(Identifier identifier) {
		data.bindTexture(identifier.data);
	}

	/**
	 * Also removes the texture from the map, which Minecraft 1.7.10 does not do.
	 */
	public void destroyTexture(Identifier identifier) {
		final Object texture = data.mapTextureObjects.remove(identifier.data);
		if (texture instanceof ITextureObject textureObject) {
			TextureUtil.deleteTexture(textureObject.getGlTextureId());
		}
	}

	public Identifier registerDynamicTexture(String prefix, NativeImageBackedTexture texture) {
		final Identifier identifier = new Identifier(new ResourceLocation(String.format("dynamic/%s_%s", prefix, ++dynamicTextureCount)));
		registerTexture(identifier, new AbstractTexture(texture.data));
		return identifier;
	}

	public void registerTexture(Identifier identifier, AbstractTexture texture) {
		final Object oldTexture = data.mapTextureObjects.get(identifier.data);
		if (oldTexture != texture.data) {
			destroyTexture(identifier);
		}
		data.loadTexture(identifier.data, texture.data);
	}
}
