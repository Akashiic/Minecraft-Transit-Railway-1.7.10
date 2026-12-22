package org.mtr.mapping.holder;

import org.lwjgl.input.Keyboard;
import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;

public abstract class SliderWidgetAbstractMapping extends Widget {

	/**
	 * From 0 to 1.
	 */
	protected double value;

	private static final int HANDLE_WIDTH = 8;

	public SliderWidgetAbstractMapping(int x, int y, int width, int height, Text message, double value) {
		super(x, y, width, height, message);
		this.value = value;
	}

	@Override
	public void onClick2(double mouseX, double mouseY) {
		setValueFromMouse(mouseX);
	}

	@Override
	protected void onDrag2(double mouseX, double mouseY, double deltaX, double deltaY) {
		setValueFromMouse(mouseX);
	}

	@Override
	public void onRelease2(double mouseX, double mouseY) {
		super.playDownSound2(MinecraftClient.getInstance().getSoundManager());
	}

	@Override
	public void playDownSound2(SoundManager soundManager) {
	}

	@Override
	public boolean keyPressed(char character, int keyCode) {
		if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
			setValue(value + (keyCode == Keyboard.KEY_LEFT ? -1D : 1D) / Math.max(1, width - HANDLE_WIDTH));
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		drawButtonTexture(graphicsHolder, x, y, width, height, false, false);
		drawButtonTexture(graphicsHolder, x + (int) (value * (width - HANDLE_WIDTH)), y, HANDLE_WIDTH, height, true, isHovered());
		drawMessage(graphicsHolder);
	}

	protected abstract void updateMessage2();

	protected abstract void applyValue2();

	private void setValueFromMouse(double mouseX) {
		setValue((mouseX - x - HANDLE_WIDTH / 2D) / Math.max(1, width - HANDLE_WIDTH));
	}

	private void setValue(double newValue) {
		final double oldValue = value;
		value = Math.min(1, Math.max(0, newValue));
		if (oldValue != value) {
			applyValue2();
		}
		updateMessage2();
	}
}
