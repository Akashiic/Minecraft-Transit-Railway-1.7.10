package org.mtr.mapping.render;

import org.lwjgl.BufferUtils;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.Arrays;

/**
 * The pixels of an image as ABGR integers, which is the order that OpenGL uses for RGBA bytes.
 */
public final class ImageData {

	public final int width;
	public final int height;
	private final int[] pixels;

	public ImageData(int width, int height) {
		this.width = width;
		this.height = height;
		pixels = new int[width * height];
	}

	public static ImageData read(InputStream inputStream) throws IOException {
		final BufferedImage bufferedImage = ImageIO.read(inputStream);
		if (bufferedImage == null) {
			throw new IOException("Unknown image format");
		}
		final ImageData imageData = new ImageData(bufferedImage.getWidth(), bufferedImage.getHeight());

		if (bufferedImage.getColorModel().getColorSpace().getType() == ColorSpace.TYPE_GRAY) {
			// Java would convert the brightness from a linear color space
			final Raster raster = bufferedImage.getRaster();
			final int shift = Math.max(0, raster.getSampleModel().getSampleSize(0) - 8);
			final boolean hasAlpha = raster.getNumBands() > 1;
			final int[] samples = new int[raster.getNumBands()];
			for (int y = 0; y < imageData.height; y++) {
				for (int x = 0; x < imageData.width; x++) {
					raster.getPixel(x, y, samples);
					imageData.set(x, y, (hasAlpha ? samples[1] >> shift : 0xFF) << 24 | (samples[0] >> shift) * 0x010101);
				}
			}
		} else {
			bufferedImage.getRGB(0, 0, imageData.width, imageData.height, imageData.pixels, 0, imageData.width);
			for (int i = 0; i < imageData.pixels.length; i++) {
				imageData.pixels[i] = swapRedAndBlue(imageData.pixels[i]);
			}
		}

		return imageData;
	}

	public int get(int x, int y) {
		return pixels[getIndex(x, y)];
	}

	public void set(int x, int y, int color) {
		pixels[getIndex(x, y)] = color;
	}

	public void fill(int x, int y, int width, int height, int color) {
		for (int i = y; i < y + height; i++) {
			final int index = getIndex(x, i);
			Arrays.fill(pixels, index, index + width, color);
		}
	}

	/**
	 * @param buffer the buffer from the last time, which is used again if it is large enough
	 */
	IntBuffer toBuffer(@Nullable IntBuffer buffer) {
		final IntBuffer newBuffer = buffer == null || buffer.capacity() < pixels.length ? BufferUtils.createIntBuffer(pixels.length) : buffer;
		newBuffer.clear();
		newBuffer.put(pixels);
		newBuffer.flip();
		return newBuffer;
	}

	private int getIndex(int x, int y) {
		if (x < 0 || y < 0 || x >= width || y >= height) {
			throw new IllegalArgumentException(String.format("(%s, %s) outside of image bounds (%s, %s)", x, y, width, height));
		}
		return x + y * width;
	}

	public static int swapRedAndBlue(int color) {
		return color & 0xFF00FF00 | color >> 16 & 0xFF | (color & 0xFF) << 16;
	}
}
