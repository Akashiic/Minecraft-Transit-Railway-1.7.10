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
			final AnimationMetadataSection animation = (AnimationMetadataSection) resource.getMetadata("animation");
			if (animation == null) {
				images[0] = stretchToSquare(images[0]);
			}
			loadSprite(images, animation, anisotropicFiltering);
		} catch (Exception e) {
			DummyClass.logException(e);
			images[0] = createMissingTexture();
			loadSprite(images, null, anisotropicFiltering);
		}
		return false;
	}

	/**
	 * Textures of newer versions can have any size. Models use relative texture coordinates, so stretching the texture does not change how it looks.
	 */
	private static BufferedImage stretchToSquare(BufferedImage image) {
		final int width = image.getWidth();
		final int height = image.getHeight();
		if (width == height) {
			return image;
		}
		final int size = Math.max(width, height);
		final BufferedImage newImage = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				newImage.setRGB(x, y, image.getRGB(x * width / size, y * height / size));
			}
		}
		return newImage;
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
