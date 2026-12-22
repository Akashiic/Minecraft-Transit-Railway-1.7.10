package org.mtr.mapping.render;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

/**
 * Adds textures of models to the current texture atlas.
 */
public final class TextureRegister {

	private final IIconRegister iconRegister;
	private final boolean isBlockAtlas;

	public TextureRegister(IIconRegister iconRegister) {
		this.iconRegister = iconRegister;
		isBlockAtlas = !(iconRegister instanceof TextureMap textureMap) || textureMap.getTextureType() == 0;
	}

	public IIcon register(String texture) {
		final ResourceLocation identifier = new ResourceLocation(texture);
		if (iconRegister instanceof TextureMap textureMap) {
			final TextureAtlasSprite existingTexture = textureMap.getTextureExtry(identifier.toString());
			if (existingTexture != null) {
				return existingTexture;
			}
			final ModelTexture modelTexture = new ModelTexture(identifier, isBlockAtlas);
			textureMap.setTextureEntry(identifier.toString(), modelTexture);
			return modelTexture;
		} else {
			return iconRegister.registerIcon(identifier.toString());
		}
	}
}
