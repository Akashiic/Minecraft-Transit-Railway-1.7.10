package org.mtr.mapping.impl;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.SoundManager;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.GuiDrawing;

/**
 * An element of a {@link ScreenImplementation}. Works like widgets in newer versions because the ones in Minecraft 1.7.10 do not have events for dragging, scrolling and typing.
 */
public abstract class Widget {

	public boolean active = true;
	public boolean visible = true;
	public int x;
	public int y;
	protected int width;
	protected int height;
	protected boolean hovered;
	private boolean focused;
	private Text message;

	protected static final int LABEL_COLOR = 0xFFFFFFFF;
	protected static final int DISABLED_LABEL_COLOR = 0xFFA0A0A0;
	protected static final int LABEL_HEIGHT = 8;
	private static final int LABEL_MARGIN = 2;
	private static final double SCROLL_SECONDS_PER_PIXEL = 0.5;
	private static final double MIN_SCROLL_SECONDS = 3;
	private static final Identifier WIDGETS_TEXTURE = new Identifier("textures/gui/widgets.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int BUTTON_TEXTURE_WIDTH = 200;
	private static final int BUTTON_TEXTURE_HEIGHT = 20;
	private static final int BUTTON_TEXTURE_BORDER = 3;
	private static final int BUTTON_TEXTURE_V = 46;

	protected Widget(int x, int y, int width, int height, Text message) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.message = message;
	}

	public final void renderWidget(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		if (visible) {
			hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
			render(graphicsHolder, mouseX, mouseY, delta);
		}
	}

	public abstract void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta);

	/**
	 * @return whether the mouse is over the widget or the widget has the keyboard focus
	 */
	public final boolean isHovered() {
		return hovered || focused;
	}

	public boolean isFocused2() {
		return focused;
	}

	public void setFocused2(boolean focused) {
		this.focused = focused;
	}

	/**
	 * @return whether the widget can be selected with the tab key
	 */
	public boolean canTakeFocus() {
		return active && visible;
	}

	public boolean isMouseOver2(double mouseX, double mouseY) {
		return active && visible && isWithin(mouseX, mouseY);
	}

	protected final boolean isWithin(double mouseX, double mouseY) {
		return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
	}

	public boolean mouseClicked2(double mouseX, double mouseY, int button) {
		if (active && visible && button == 0 && isWithin(mouseX, mouseY)) {
			playDownSound2(MinecraftClient.getInstance().getSoundManager());
			onClick2(mouseX, mouseY);
			return true;
		} else {
			return false;
		}
	}

	public boolean mouseReleased2(double mouseX, double mouseY, int button) {
		if (button == 0) {
			onRelease2(mouseX, mouseY);
			return true;
		} else {
			return false;
		}
	}

	public boolean mouseDragged2(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (button == 0) {
			onDrag2(mouseX, mouseY, deltaX, deltaY);
			return true;
		} else {
			return false;
		}
	}

	public boolean mouseScrolled2(double mouseX, double mouseY, double amount) {
		return false;
	}

	/**
	 * @param keyCode one of the keys in {@link Keyboard}
	 */
	public boolean keyPressed(char character, int keyCode) {
		return false;
	}

	public void onClick2(double mouseX, double mouseY) {
	}

	public void onRelease2(double mouseX, double mouseY) {
	}

	protected void onDrag2(double mouseX, double mouseY, double deltaX, double deltaY) {
	}

	public void playDownSound2(SoundManager soundManager) {
		Minecraft.getMinecraft().getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.func_147674_a(new net.minecraft.util.ResourceLocation("gui.button.press"), 1));
	}

	public final Text getMessage2() {
		return message;
	}

	public void setMessage2(Text message) {
		this.message = message;
	}

	public final boolean getActiveMapped() {
		return active;
	}

	public final void setActiveMapped(boolean active) {
		this.active = active;
	}

	public final boolean getVisibleMapped() {
		return visible;
	}

	public final void setVisibleMapped(boolean visible) {
		this.visible = visible;
	}

	public int getWidth2() {
		return width;
	}

	public int getHeight2() {
		return height;
	}

	public void setWidth2(int width) {
		this.width = width;
	}

	public final int getX2() {
		return x;
	}

	public final int getY2() {
		return y;
	}

	public void setX2(int x) {
		this.x = x;
	}

	public final void setY2(int y) {
		this.y = y;
	}

	/**
	 * Same as newer versions, text that does not fit scrolls back and forth inside the widget.
	 */
	protected final void drawMessage(GraphicsHolder graphicsHolder) {
		final org.mtr.mapping.holder.MutableText text = new org.mtr.mapping.holder.MutableText(message.data);
		final int color = active ? LABEL_COLOR : DISABLED_LABEL_COLOR;
		final int textWidth = GraphicsHolder.getTextWidth(text);
		final int textY = y + (height - LABEL_HEIGHT) / 2;
		final int hiddenWidth = textWidth - (width - LABEL_MARGIN * 2);

		if (hiddenWidth > 0) {
			final double seconds = System.nanoTime() / 1E9;
			final double duration = Math.max(hiddenWidth * SCROLL_SECONDS_PER_PIXEL, MIN_SCROLL_SECONDS);
			final double progress = Math.sin(Math.PI / 2 * Math.cos(Math.PI * 2 * seconds / duration)) / 2 + 0.5;
			graphicsHolder.drawTextInside(text, x + LABEL_MARGIN - (int) (progress * hiddenWidth), textY, color, x + LABEL_MARGIN, y, x + width - LABEL_MARGIN, y + height);
		} else {
			graphicsHolder.drawText(text, x + (width - textWidth) / 2, textY, color, true, GraphicsHolder.getDefaultLight());
		}
	}

	/**
	 * Draws the texture of a button in any size. The borders are not stretched.
	 */
	protected static void drawButtonTexture(GraphicsHolder graphicsHolder, int x, int y, int width, int height, boolean active, boolean hovered) {
		final int textureV = BUTTON_TEXTURE_V + (active ? hovered ? 2 : 1 : 0) * BUTTON_TEXTURE_HEIGHT;
		final int borderX = Math.min(BUTTON_TEXTURE_BORDER, width / 2);
		final int borderY = Math.min(BUTTON_TEXTURE_BORDER, height / 2);
		final int[] screenX = {x, x + borderX, x + width - borderX, x + width};
		final int[] screenY = {y, y + borderY, y + height - borderY, y + height};
		final int middleWidth = width - borderX * 2;
		final int[] textureY = {textureV, textureV + borderY, textureV + BUTTON_TEXTURE_HEIGHT - borderY, textureV + BUTTON_TEXTURE_HEIGHT};
		final int maxTextureMiddleWidth = BUTTON_TEXTURE_WIDTH - borderX * 2;

		final GuiDrawing guiDrawing = new GuiDrawing(graphicsHolder);
		guiDrawing.beginDrawingTexture(WIDGETS_TEXTURE);
		for (int i = 0; i < 3; i++) {
			drawTexture(guiDrawing, screenX[0], screenY[i], screenX[1], screenY[i + 1], 0, textureY[i], borderX, textureY[i + 1]);
			for (int j = 0; j < middleWidth; j += maxTextureMiddleWidth) {
				final int sectionWidth = Math.min(maxTextureMiddleWidth, middleWidth - j);
				drawTexture(guiDrawing, screenX[1] + j, screenY[i], screenX[1] + j + sectionWidth, screenY[i + 1], borderX, textureY[i], borderX + sectionWidth, textureY[i + 1]);
			}
			drawTexture(guiDrawing, screenX[2], screenY[i], screenX[3], screenY[i + 1], BUTTON_TEXTURE_WIDTH - borderX, textureY[i], BUTTON_TEXTURE_WIDTH, textureY[i + 1]);
		}
		guiDrawing.finishDrawingTexture();
	}

	private static void drawTexture(GuiDrawing guiDrawing, int x1, int y1, int x2, int y2, int u1, int v1, int u2, int v2) {
		guiDrawing.drawTexture(x1, y1, x2, y2, (float) u1 / TEXTURE_SIZE, (float) v1 / TEXTURE_SIZE, (float) u2 / TEXTURE_SIZE, (float) v2 / TEXTURE_SIZE);
	}

	protected static boolean isActivationKey(int keyCode) {
		return keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_SPACE;
	}
}
