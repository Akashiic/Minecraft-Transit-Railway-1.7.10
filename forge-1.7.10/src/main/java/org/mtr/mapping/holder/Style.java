package org.mtr.mapping.holder;

import org.mtr.mapping.impl.TextStyle;
import org.mtr.mapping.tool.HolderBase;

public final class Style extends HolderBase<TextStyle> {

	public Style(TextStyle data) {
		super(data);
	}

	public static Style getEmptyMapped() {
		return new Style(TextStyle.EMPTY);
	}

	public Style withColor(TextColor color) {
		return new Style(data.withColor(color.data));
	}

	public Style withColor(TextFormatting textFormatting) {
		return new Style(data.withFormatting(textFormatting));
	}

	public Style withFont(Identifier font) {
		return new Style(data.withFont(font.data));
	}
}
