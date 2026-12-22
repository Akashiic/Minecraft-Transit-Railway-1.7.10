package org.mtr.mapping.holder;

import java.util.Locale;

public enum SlabType implements StringIdentifiable {
	TOP, BOTTOM, DOUBLE;

	public final SlabType data = this;

	public static SlabType convert(SlabType slabType) {
		return slabType;
	}

	@Override
	public String asString2() {
		return name().toLowerCase(Locale.ENGLISH);
	}
}
