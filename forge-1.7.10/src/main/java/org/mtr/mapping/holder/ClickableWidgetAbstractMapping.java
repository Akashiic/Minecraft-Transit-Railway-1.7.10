package org.mtr.mapping.holder;

import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;

public abstract class ClickableWidgetAbstractMapping extends Widget {

	public ClickableWidgetAbstractMapping(int x, int y, int width, int height, Text message) {
		super(x, y, width, height, message);
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		drawButtonTexture(graphicsHolder, x, y, width, height, active, isHovered());
		drawMessage(graphicsHolder);
	}
}
