package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.holder.TextFieldWidgetAbstractMapping;
import org.mtr.mapping.tool.TextCase;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public class TextFieldWidgetExtension extends TextFieldWidgetAbstractMapping {

	private final int maxLength;
	private final TextCase textCase;
	private final String filter;
	private final String suggestion;

	public TextFieldWidgetExtension(int x, int y, int width, int height, int maxLength, TextCase textCase, @Nullable String filter, @Nullable String suggestion) {
		this(x, y, width, height, "", maxLength, textCase, filter, suggestion);
	}

	public TextFieldWidgetExtension(int x, int y, int width, int height, String message, int maxLength, TextCase textCase, @Nullable String filter, @Nullable String suggestion) {
		this(x, y, width, height, TextHelper.literal(message), maxLength, textCase, filter, suggestion);
	}

	/**
	 * @param filter a regular expression for all characters that are not allowed
	 */
	public TextFieldWidgetExtension(int x, int y, int width, int height, MutableText text, int maxLength, TextCase textCase, @Nullable String filter, @Nullable String suggestion) {
		super(x, y, width, height, new Text(text.data));
		this.maxLength = maxLength;
		this.textCase = textCase;
		this.filter = filter;
		this.suggestion = suggestion;
		setChangedListener2(value -> {
		});
		setMaxLength2(0);
	}

	@Override
	public final void setChangedListener2(Consumer<String> changedListener) {
		super.setChangedListener2(text -> {
			final String newText;
			if (filter == null || filter.isEmpty()) {
				newText = trySetLength(textCase.convert.apply(text));
			} else {
				newText = trySetLength(textCase.convert.apply(text).replaceAll(filter, ""));
				if (!newText.equals(text)) {
					setText2(newText);
				}
			}
			setSuggestion2(newText.isEmpty() && suggestion != null ? suggestion : "");
			changedListener.accept(newText);
		});
	}

	@Override
	public boolean mouseClicked2(double mouseX, double mouseY, int button) {
		if (isVisible2() && isBetween(mouseX, getX2(), getX2() + width) && isBetween(mouseY, getY2(), getY2() + height)) {
			if (button == 1) {
				setText2("");
			}
			return super.mouseClicked2(mouseX, mouseY, 0);
		} else {
			setTextFieldFocused2(false);
			return false;
		}
	}

	/**
	 * The text may be too long temporarily because the filter is applied afterwards.
	 */
	@Override
	public final void setMaxLength2(int maxLength) {
		super.setMaxLength2(Integer.MAX_VALUE);
	}

	private String trySetLength(String text) {
		return text.isEmpty() ? "" : text.substring(0, Math.min(maxLength, text.length()));
	}

	private static boolean isBetween(double value, double min, double max) {
		return value >= min && value <= max;
	}
}
