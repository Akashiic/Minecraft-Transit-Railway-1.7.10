package org.mtr.mapping.holder;

import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.HolderBase;

public final class MutableText extends HolderBase<TextData> {

	public MutableText(TextData data) {
		super(data);
	}

	public MutableText formatted(TextFormatting textFormatting) {
		data.setStyle(data.getStyle().withFormatting(textFormatting));
		return this;
	}

	public String getString() {
		return data.getString();
	}
}
