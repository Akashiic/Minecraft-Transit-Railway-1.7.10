package org.mtr.mapping.holder;

import org.lwjgl.input.Keyboard;
import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.GuiDrawing;

public abstract class SliderWidgetAbstractMapping extends Widget {

	/**
	 * From 0 to 1.
	 */
	protected double value;

	/**
	 * Whether the arrow keys change the value instead of selecting another widget
	 */
	private boolean isActivated;

	/**
	 * Same as newer versions: a slider that is selected with the arrow keys has to be activated with the enter key first.
	 */
	static boolean canActivateOnFocus;
	private static final int HANDLE_WIDTH = 8;
	private static final int HIGHLIGHT_COLOR = 0xFFFFFFFF;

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
	public void setFocused2(boolean focused) {
		super.setFocused2(focused);
		if (!focused) {
			isActivated = false;
		} else if (canActivateOnFocus) {
			isActivated = true;
		}
	}

	@Override
	public boolean keyPressed(char character, int keyCode) {
		if (isActivationKey(keyCode)) {
			isActivated = !isActivated;
			return true;
		} else if (isActivated && (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT)) {
			setValue(value + (keyCode == Keyboard.KEY_LEFT ? -1D : 1D) / Math.max(1, width - HANDLE_WIDTH));
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		drawButtonTexture(graphicsHolder, x, y, width, height, false, false);
		if (isFocused2() && !isActivated) {
			// There is no texture for this in this version
			final GuiDrawing guiDrawing = new GuiDrawing(graphicsHolder);
			guiDrawing.beginDrawingRectangle();
			guiDrawing.drawRectangle(x, y, x + width, y + 1, HIGHLIGHT_COLOR);
			guiDrawing.drawRectangle(x, y + height - 1, x + width, y + height, HIGHLIGHT_COLOR);
			guiDrawing.drawRectangle(x, y + 1, x + 1, y + height - 1, HIGHLIGHT_COLOR);
			guiDrawing.drawRectangle(x + width - 1, y + 1, x + width, y + height - 1, HIGHLIGHT_COLOR);
			guiDrawing.finishDrawingRectangle();
		}
		drawButtonTexture(graphicsHolder, x + (int) (value * (width - HANDLE_WIDTH)), y, HANDLE_WIDTH, height, true, hovered || isActivated);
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
