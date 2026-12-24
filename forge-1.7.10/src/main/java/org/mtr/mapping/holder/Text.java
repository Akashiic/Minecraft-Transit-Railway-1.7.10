package org.mtr.mapping.holder;

import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.HolderBase;

public final class Text extends HolderBase<TextData> {

	public Text(TextData data) {
		super(data);
	}

	public String getString() {
		return data.getString();
	}
}
