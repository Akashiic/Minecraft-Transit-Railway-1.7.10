package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.ButtonWidgetAbstractMapping;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.PressAction;
import org.mtr.mapping.holder.Text;

public class ButtonWidgetExtension extends ButtonWidgetAbstractMapping {

	public ButtonWidgetExtension(int x, int y, int width, int height, PressAction onPress) {
		this(x, y, width, height, "", onPress);
	}

	public ButtonWidgetExtension(int x, int y, int width, int height, String message, PressAction onPress) {
		this(x, y, width, height, TextHelper.literal(message), onPress);
	}

	public ButtonWidgetExtension(int x, int y, int width, int height, MutableText message, PressAction onPress) {
		super(x, y, width, height, new Text(message.data), onPress);
	}
}
