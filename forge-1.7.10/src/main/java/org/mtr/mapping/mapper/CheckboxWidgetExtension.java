package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.CheckboxWidgetAbstractMapping;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.Text;

import java.util.function.Consumer;

public class CheckboxWidgetExtension extends CheckboxWidgetAbstractMapping {

	private final Consumer<Boolean> onPress;

	public CheckboxWidgetExtension(int x, int y, int width, int height, boolean showMessage, Consumer<Boolean> onPress) {
		this(x, y, width, height, "", showMessage, onPress);
	}

	public CheckboxWidgetExtension(int x, int y, int width, int height, String message, boolean showMessage, Consumer<Boolean> onPress) {
		this(x, y, width, height, TextHelper.literal(message), showMessage, onPress);
	}

	public CheckboxWidgetExtension(int x, int y, int width, int height, MutableText message, boolean showMessage, Consumer<Boolean> onPress) {
		super(x, y, width, height, new Text(message.data), false, showMessage);
		this.onPress = onPress;
	}

	@Override
	public final void onPress2() {
		super.onPress2();
		onPress.accept(isChecked2());
	}

	/**
	 * Does not call the listener.
	 */
	public final void setChecked(boolean checked) {
		if (checked != isChecked2()) {
			super.onPress2();
		}
	}
}
