package org.mtr.mapping.holder;

import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;

public abstract class ButtonWidgetAbstractMapping extends Widget {

	private final PressAction onPress;

	public ButtonWidgetAbstractMapping(int x, int y, int width, int height, Text message, PressAction onPress) {
		super(x, y, width, height, message);
		this.onPress = onPress;
	}

	public void onPress2() {
		onPress.onPress(this);
	}

	@Override
	public void onClick2(double mouseX, double mouseY) {
		onPress2();
	}

	@Override
	public boolean keyPressed(char character, int keyCode) {
		if (active && visible && isActivationKey(keyCode)) {
			playDownSound2(MinecraftClient.getInstance().getSoundManager());
			onPress2();
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		drawButtonTexture(graphicsHolder, x, y, width, height, active, isHovered());
		drawMessage(graphicsHolder);
	}
}
