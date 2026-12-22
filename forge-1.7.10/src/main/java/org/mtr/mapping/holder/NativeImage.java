package org.mtr.mapping.holder;

import org.mtr.mapping.render.ImageData;
import org.mtr.mapping.tool.HolderBase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

public final class NativeImage extends HolderBase<ImageData> {

	public NativeImage(ImageData data) {
		super(data);
	}

	public NativeImage(int width, int height, boolean clear) {
		this(new ImageData(width, height));
	}

	public NativeImage(NativeImageFormat format, int width, int height, boolean clear) {
		this(width, height, clear);
	}

	public static NativeImage read(ByteBuffer buffer) throws IOException {
		final byte[] bytes = new byte[buffer.remaining()];
		buffer.duplicate().get(bytes);
		return read(new ByteArrayInputStream(bytes));
	}

	public static NativeImage read(InputStream inputStream) throws IOException {
		return new NativeImage(ImageData.read(inputStream));
	}

	public static NativeImage read(NativeImageFormat format, InputStream inputStream) throws IOException {
		return read(inputStream);
	}

	public int getWidth() {
		return data.width;
	}

	public int getHeight() {
		return data.height;
	}

	/**
	 * @return an ABGR color
	 */
	public int getColor(int x, int y) {
		return data.get(x, y);
	}

	/**
	 * @param color an ABGR color
	 */
	public void setPixelColor(int x, int y, int color) {
		data.set(x, y, color);
	}

	/**
	 * @param color an ABGR color
	 */
	public void fillRect(int x, int y, int width, int height, int color) {
		data.fill(x, y, width, height, color);
	}

	public void close() {
	}
}
