package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.OrderedText;
import org.mtr.mapping.holder.Style;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.DummyClass;
import org.mtr.mapping.tool.HolderBase;

public final class TextHelper extends DummyClass {

	public static MutableText literal(String text) {
		return new MutableText(TextData.literal(text));
	}

	public static MutableText translatable(String text, Object... arguments) {
		final Object[] newArguments = new Object[arguments.length];
		for (int i = 0; i < arguments.length; i++) {
			newArguments[i] = arguments[i] instanceof HolderBase<?> holder ? holder.data : arguments[i];
		}
		return new MutableText(TextData.translatable(text, newArguments));
	}

	public static MutableText append(MutableText parent, MutableText... children) {
		for (final MutableText child : children) {
			parent.data.append(child.data);
		}
		return parent;
	}

	public static MutableText setStyle(MutableText text, Style style) {
		text.data.setStyle(style.data);
		return text;
	}

	public static OrderedText mutableTextToOrderedText(MutableText text) {
		return new OrderedText(text.data.getSegments());
	}
}
