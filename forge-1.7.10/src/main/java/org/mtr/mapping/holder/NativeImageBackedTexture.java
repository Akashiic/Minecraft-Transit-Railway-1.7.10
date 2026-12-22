package org.mtr.mapping.holder;

import org.mtr.mapping.render.ImageTexture;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class NativeImageBackedTexture extends HolderBase<ImageTexture> {

	public NativeImageBackedTexture(ImageTexture data) {
		super(data);
	}

	public NativeImageBackedTexture(NativeImage image) {
		this(new ImageTexture(image.data));
	}

	@Nullable
	public NativeImage getImage() {
		return new NativeImage(data.imageData);
	}

	public void upload() {
		data.upload();
	}
}
