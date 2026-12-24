package org.mtr.mapping.holder;

public enum Axis {
	X, Y, Z;

	public final Axis data = this;

	public boolean isHorizontal() {
		return this != Y;
	}

	public boolean isVertical() {
		return this == Y;
	}
}
