package org.mtr.mapping.holder;

public enum HeightMapType {
	MOTION_BLOCKING;

	public final HeightMapType data = this;

	public static HeightMapType getMotionBlockingMapped() {
		return MOTION_BLOCKING;
	}
}
