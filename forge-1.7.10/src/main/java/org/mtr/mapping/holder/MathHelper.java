package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class MathHelper extends HolderBase<Object> {

	private static final float SQUARE_ROOT_OF_TWO = net.minecraft.util.MathHelper.sqrt_float(2);

	private MathHelper(Object data) {
		super(data);
	}

	public static int clamp(int value, int min, int max) {
		return value < min ? min : Math.min(value, max);
	}

	public static float clamp(float value, float min, float max) {
		return value < min ? min : Math.min(value, max);
	}

	public static double clamp(double value, double min, double max) {
		return value < min ? min : Math.min(value, max);
	}

	public static int floor(double value) {
		return net.minecraft.util.MathHelper.floor_double(value);
	}

	public static double fractionalPart(double value) {
		return value - Math.floor(value);
	}

	public static float getSquareRootOfTwoMapped() {
		return SQUARE_ROOT_OF_TWO;
	}
}
