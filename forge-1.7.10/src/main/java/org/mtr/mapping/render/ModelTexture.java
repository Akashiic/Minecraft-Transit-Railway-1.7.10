package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.DummyClass;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * A texture of a model. Newer versions have the full path of the texture in the model, but Minecraft 1.7.10 only looks for textures in {@code textures/blocks} and {@code textures/items}.
 */
public final class ModelTexture extends TextureAtlasSprite {

	private final ResourceLocation texture;
	private final boolean hasMipmaps;

	private static final int MISSING_TEXTURE_SIZE = 16;
	private static final int MISSING_TEXTURE_COLOR = 0xFFF800F8;

	public ModelTexture(ResourceLocation texture, boolean hasMipmaps) {
		super(texture.toString());
		this.texture = texture;
		this.hasMipmaps = hasMipmaps;
	}

	@Override
	public boolean hasCustomLoader(IResourceManager resourceManager, ResourceLocation location) {
		return true;
	}

	/**
	 * @return {@code false} to add the texture to the atlas (the documentation of Forge says the opposite)
	 */
	@Override
	public boolean load(IResourceManager resourceManager, ResourceLocation location) {
		final BufferedImage[] images = new BufferedImage[hasMipmaps ? Minecraft.getMinecraft().gameSettings.mipmapLevels + 1 : 1];
		final boolean anisotropicFiltering = hasMipmaps && Minecraft.getMinecraft().gameSettings.anisotropicFiltering > 1;
		try {
			final IResource resource = resourceManager.getResource(new ResourceLocation(texture.getResourceDomain(), String.format("textures/%s.png", texture.getResourcePath())));
			try (final InputStream inputStream = resource.getInputStream()) {
				images[0] = ImageIO.read(inputStream);
			}
			loadSprite(images, (AnimationMetadataSection) resource.getMetadata("animation"), anisotropicFiltering);
		} catch (Exception e) {
			DummyClass.logException(e);
			images[0] = createMissingTexture();
			loadSprite(images, null, anisotropicFiltering);
		}
		return false;
	}

	private static BufferedImage createMissingTexture() {
		final BufferedImage image = new BufferedImage(MISSING_TEXTURE_SIZE, MISSING_TEXTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < MISSING_TEXTURE_SIZE; x++) {
			for (int y = 0; y < MISSING_TEXTURE_SIZE; y++) {
				image.setRGB(x, y, x < MISSING_TEXTURE_SIZE / 2 == y < MISSING_TEXTURE_SIZE / 2 ? 0xFF000000 : MISSING_TEXTURE_COLOR);
			}
		}
		return image;
	}
}
