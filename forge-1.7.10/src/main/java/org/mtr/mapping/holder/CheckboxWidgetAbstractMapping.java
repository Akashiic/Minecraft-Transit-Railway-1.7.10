package org.mtr.mapping.holder;

import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.GuiDrawing;

public abstract class CheckboxWidgetAbstractMapping extends Widget {

	private boolean checked;
	private final boolean showMessage;

	private static final int BOX_SIZE = 17;
	private static final int TEXT_OFFSET = 21;
	private static final int TEXT_COLOR = 0xFFE0E0E0;
	private static final int BORDER_COLOR = 0xFFA0A0A0;
	private static final int HIGHLIGHTED_BORDER_COLOR = 0xFFFFFFFF;
	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int CHECK_COLOR = 0xFFE0E0E0;
	private static final int CHECK_SHADOW_COLOR = 0xFF383838;
	/**
	 * The pixels of the check mark: x, y and height.
	 */
	private static final int[][] CHECK_MARK = {{3, 7, 3}, {4, 8, 3}, {5, 9, 3}, {6, 10, 3}, {7, 9, 3}, {8, 8, 3}, {9, 7, 3}, {10, 6, 3}, {11, 5, 3}, {12, 4, 3}, {13, 3, 3}};

	public CheckboxWidgetAbstractMapping(int x, int y, int width, int height, Text message, boolean checked, boolean showMessage) {
		super(x, y, width, height, message);
		this.checked = checked;
		this.showMessage = showMessage;
	}

	public void onPress2() {
		checked = !checked;
	}

	public boolean isChecked2() {
		return checked;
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

	/**
	 * There is no checkbox texture in this version.
	 */
	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		final GuiDrawing guiDrawing = new GuiDrawing(graphicsHolder);
		guiDrawing.beginDrawingRectangle();
		guiDrawing.drawRectangle(x, y, x + BOX_SIZE, y + BOX_SIZE, isFocused2() ? HIGHLIGHTED_BORDER_COLOR : BORDER_COLOR);
		guiDrawing.drawRectangle(x + 1, y + 1, x + BOX_SIZE - 1, y + BOX_SIZE - 1, BACKGROUND_COLOR);
		if (checked) {
			for (int i = 1; i >= 0; i--) {
				for (final int[] column : CHECK_MARK) {
					guiDrawing.drawRectangle(x + column[0] + i, y + column[1] + i, x + column[0] + i + 1, y + column[1] + column[2] + i, i == 0 ? CHECK_COLOR : CHECK_SHADOW_COLOR);
				}
			}
		}
		guiDrawing.finishDrawingRectangle();

		if (showMessage) {
			graphicsHolder.drawText(new MutableText(getMessage2().data), x + TEXT_OFFSET, y + (height - LABEL_HEIGHT) / 2, TEXT_COLOR, true, GraphicsHolder.getDefaultLight());
		}
	}
}
