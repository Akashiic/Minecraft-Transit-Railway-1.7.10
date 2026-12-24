package org.mtr.mapping.holder;

public enum NativeImageFormat {
	ABGR;

	public final NativeImageFormat data = this;

	public static NativeImageFormat getAbgrMapped() {
		return ABGR;
	}
}
