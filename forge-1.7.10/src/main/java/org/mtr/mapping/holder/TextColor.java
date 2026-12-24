package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class TextColor extends HolderBase<Integer> {

	public TextColor(int color) {
		super(color);
	}

	public static TextColor fromRgb(int color) {
		return new TextColor(color & 0xFFFFFF);
	}
}
