package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.SliderWidgetAbstractMapping;
import org.mtr.mapping.holder.Text;

public abstract class SliderWidgetExtension extends SliderWidgetAbstractMapping {

	public SliderWidgetExtension(int x, int y, int width, int height) {
		this(x, y, width, height, "");
	}

	public SliderWidgetExtension(int x, int y, int width, int height, String message) {
		this(x, y, width, height, TextHelper.literal(message));
	}

	public SliderWidgetExtension(int x, int y, int width, int height, MutableText message) {
		super(x, y, width, height, new Text(message.data), 0);
	}

	public final void setHeight(int height) {
		this.height = height;
	}
}
