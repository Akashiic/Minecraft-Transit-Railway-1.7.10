package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.mtr.mapping.impl.TextInput;
import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.GuiDrawing;
import org.mtr.mapping.render.FrameTimer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Translates the input events of Minecraft 1.7.10 to the ones of newer versions and sends them to the widgets.
 */
public abstract class ScreenAbstractMapping extends GuiScreen {

	private double lastMouseX;
	private double lastMouseY;
	private boolean isDragging;
	@Nullable
	private Widget focusedWidget;
	private final Text title;
	private final List<Widget> widgets = new ArrayList<>();
	private final List<Widget> renderedWidgets = new ArrayList<>();

	private static final int BACKGROUND_COLOR_TOP = 0xC0101010;
	private static final int BACKGROUND_COLOR_BOTTOM = 0xD0101010;
	private static final int BACKGROUND_STEPS = 32;
	private static final Identifier BACKGROUND_TEXTURE = new Identifier("textures/gui/options_background.png");
	private static final int BACKGROUND_TILE_SIZE = 32;
	/**
	 * Darkens the texture to a quarter of its brightness.
	 */
	private static final int BACKGROUND_SHADE = 0xBF000000;
	private static final int SCROLL_UNIT = 120;

	public ScreenAbstractMapping(Text title) {
		this.title = title;
	}

	public final Text getTitle2() {
		return title;
	}

	public final int getWidthMapped() {
		return width;
	}

	public final int getHeightMapped() {
		return height;
	}

	protected final void addWidget(Widget widget, boolean isRendered) {
		widgets.add(widget);
		if (isRendered) {
			renderedWidgets.add(widget);
		}
	}

	protected void init2() {
	}

	public void tick2() {
	}

	/**
	 * Called when the escape key is pressed or the screen closes itself.
	 */
	public void onClose2() {
		Minecraft.getMinecraft().displayGuiScreen(null);
	}

	public void removed2() {
	}

	/**
	 * Called when the size of the window changes, after the screen has been initialized again.
	 */
	public void resize2(MinecraftClient client, int width, int height) {
	}

	public boolean isPauseScreen2() {
		return true;
	}

	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		renderedWidgets.forEach(widget -> widget.renderWidget(graphicsHolder, mouseX, mouseY, delta));
	}

	public final void renderBackground(GraphicsHolder graphicsHolder) {
		final GuiDrawing guiDrawing = new GuiDrawing(graphicsHolder);
		if (Minecraft.getMinecraft().theWorld == null) {
			guiDrawing.beginDrawingTexture(BACKGROUND_TEXTURE);
			guiDrawing.drawTexture(0, 0, width, height, 0, 0, (float) width / BACKGROUND_TILE_SIZE, (float) height / BACKGROUND_TILE_SIZE);
			guiDrawing.finishDrawingTexture();
			guiDrawing.beginDrawingRectangle();
			guiDrawing.drawRectangle(0, 0, width, height, BACKGROUND_SHADE);
			guiDrawing.finishDrawingRectangle();
		} else {
			guiDrawing.beginDrawingRectangle();
			for (int i = 0; i < BACKGROUND_STEPS; i++) {
				final int alpha = (BACKGROUND_COLOR_TOP >>> 24) + ((BACKGROUND_COLOR_BOTTOM >>> 24) - (BACKGROUND_COLOR_TOP >>> 24)) * i / (BACKGROUND_STEPS - 1);
				guiDrawing.drawRectangle(0, (double) height * i / BACKGROUND_STEPS, width, (double) height * (i + 1) / BACKGROUND_STEPS, alpha << 24 | BACKGROUND_COLOR_TOP & 0xFFFFFF);
			}
			guiDrawing.finishDrawingRectangle();
		}
	}

	public void mouseMoved2(double mouseX, double mouseY) {
	}

	public boolean mouseClicked2(double mouseX, double mouseY, int button) {
		for (final Widget widget : new ArrayList<>(widgets)) {
			if (widget.mouseClicked2(mouseX, mouseY, button)) {
				setFocusedWidget(widget);
				if (button == 0) {
					isDragging = true;
				}
				return true;
			}
		}
		return false;
	}

	public boolean mouseReleased2(double mouseX, double mouseY, int button) {
		isDragging = false;
		final Widget widget = findWidget(mouseX, mouseY);
		return widget != null && widget.mouseReleased2(mouseX, mouseY, button);
	}

	public boolean mouseDragged2(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		return focusedWidget != null && isDragging && button == 0 && focusedWidget.mouseDragged2(mouseX, mouseY, button, deltaX, deltaY);
	}

	public boolean mouseScrolled2(double mouseX, double mouseY, double amount) {
		final Widget widget = findWidget(mouseX, mouseY);
		return widget != null && widget.mouseScrolled2(mouseX, mouseY, amount);
	}

	@Nullable
	private Widget findWidget(double mouseX, double mouseY) {
		for (final Widget widget : widgets) {
			if (widget.isMouseOver2(mouseX, mouseY)) {
				return widget;
			}
		}
		return null;
	}

	private void setFocusedWidget(@Nullable Widget widget) {
		if (focusedWidget != null && focusedWidget != widget) {
			focusedWidget.setFocused2(false);
		}
		focusedWidget = widget;
		if (widget != null) {
			widget.setFocused2(true);
		}
		updateTextInput();
	}

	private void updateTextInput() {
		TextInput.setActive(focusedWidget instanceof TextFieldWidgetAbstractMapping textField && textField.canType());
	}

	/**
	 * Selects the closest widget in a direction.
	 */
	private void changeFocus(int directionX, int directionY) {
		if (focusedWidget == null) {
			changeFocus(directionX > 0 || directionY > 0);
			return;
		}

		Widget closestWidget = null;
		long closestDistance = Long.MAX_VALUE;
		for (final Widget widget : widgets) {
			if (widget != focusedWidget && widget.canTakeFocus()) {
				final int gapX = getGap(focusedWidget.getX2(), focusedWidget.getWidth2(), widget.getX2(), widget.getWidth2());
				final int gapY = getGap(focusedWidget.getY2(), focusedWidget.getHeight2(), widget.getY2(), widget.getHeight2());
				final int gapForwards = directionX == 0 ? gapY * directionY : gapX * directionX;
				final int gapSideways = directionX == 0 ? gapX : gapY;
				// Widgets in the same row or column are always preferred
				final long distance = (long) Math.abs(gapSideways) * Short.MAX_VALUE + gapForwards;
				if (gapForwards > 0 && distance < closestDistance) {
					closestDistance = distance;
					closestWidget = widget;
				}
			}
		}
		if (closestWidget != null) {
			setFocusedWidget(closestWidget);
		}
	}

	/**
	 * @return the signed distance between two ranges, which is at least 1 if they only touch each other, or 0 if they overlap
	 */
	private static int getGap(int start1, int length1, int start2, int length2) {
		if (start2 >= start1 + length1) {
			return start2 - start1 - length1 + 1;
		} else if (start1 >= start2 + length2) {
			return start2 + length2 - start1 - 1;
		} else {
			return 0;
		}
	}

	private void changeFocus(boolean forward) {
		final int count = widgets.size();
		final int startIndex = focusedWidget == null ? forward ? -1 : count : widgets.indexOf(focusedWidget);
		for (int i = 1; i <= count; i++) {
			final Widget widget = widgets.get(Math.floorMod(startIndex + (forward ? i : -i), count));
			if (widget.canTakeFocus()) {
				setFocusedWidget(widget);
				return;
			}
		}
	}

	// Methods of Minecraft 1.7.10

	@Override
	public final void initGui() {
		Keyboard.enableRepeatEvents(true);
		widgets.clear();
		renderedWidgets.clear();
		focusedWidget = null;
		isDragging = false;
		lastMouseX = getMouseX();
		lastMouseY = getMouseY();
		init2();
		updateTextInput();
	}

	@Override
	public final void setWorldAndResolution(Minecraft minecraft, int width, int height) {
		// This is also called for a screen that is already open if the size of the window changes
		if (minecraft.currentScreen == this && this.width > 0 && (this.width != width || this.height != height)) {
			initialize(minecraft, width, height);
			resize2(new MinecraftClient(minecraft), width, height);
		} else {
			initialize(minecraft, width, height);
		}
	}

	private void initialize(Minecraft minecraft, int width, int height) {
		super.setWorldAndResolution(minecraft, width, height);
	}

	@Override
	public final void updateScreen() {
		tick2();
		// Screens can also disable or hide text fields
		if (Minecraft.getMinecraft().currentScreen == this) {
			updateTextInput();
		}
	}

	/**
	 * @param partialTick the position between two ticks, but newer versions use the time since the last frame
	 */
	@Override
	public final void drawScreen(int mouseX, int mouseY, float partialTick) {
		GraphicsHolder.createForGui(graphicsHolder -> render(graphicsHolder, mouseX, mouseY, FrameTimer.getLastFrameDuration()));
	}

	@Override
	public final void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		TextInput.setActive(false);
		removed2();
	}

	@Override
	public final boolean doesGuiPauseGame() {
		return isPauseScreen2();
	}

	@Override
	public final void handleMouseInput() {
		final double mouseX = getMouseX();
		final double mouseY = getMouseY();
		final int button = Mouse.getEventButton();
		final double deltaX = mouseX - lastMouseX;
		final double deltaY = mouseY - lastMouseY;
		lastMouseX = mouseX;
		lastMouseY = mouseY;

		if (deltaX != 0 || deltaY != 0) {
			mouseMoved2(mouseX, mouseY);
			for (int i = 0; i < Mouse.getButtonCount(); i++) {
				if (Mouse.isButtonDown(i)) {
					mouseDragged2(mouseX, mouseY, i, deltaX, deltaY);
					break;
				}
			}
		}

		if (button >= 0) {
			if (Mouse.getEventButtonState()) {
				SliderWidgetAbstractMapping.canActivateOnFocus = true;
				mouseClicked2(mouseX, mouseY, button);
			} else {
				mouseReleased2(mouseX, mouseY, button);
			}
		}

		final int scroll = Mouse.getEventDWheel();
		if (scroll != 0) {
			mouseScrolled2(mouseX, mouseY, Math.abs(scroll) < SCROLL_UNIT ? Math.signum(scroll) : (double) scroll / SCROLL_UNIT);
		}
	}

	@Override
	protected final void keyTyped(char character, int keyCode) {
		if (keyCode == Keyboard.KEY_TAB) {
			SliderWidgetAbstractMapping.canActivateOnFocus = true;
		} else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN || keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
			SliderWidgetAbstractMapping.canActivateOnFocus = false;
		}

		if (keyCode == Keyboard.KEY_ESCAPE) {
			onClose2();
		} else if (keyCode == Keyboard.KEY_TAB) {
			changeFocus(!isShiftKeyDown());
		} else if (focusedWidget == null || !focusedWidget.keyPressed(character, keyCode)) {
			switch (keyCode) {
				case Keyboard.KEY_UP -> changeFocus(0, -1);
				case Keyboard.KEY_DOWN -> changeFocus(0, 1);
				case Keyboard.KEY_LEFT -> changeFocus(-1, 0);
				case Keyboard.KEY_RIGHT -> changeFocus(1, 0);
				default -> {
				}
			}
		}
	}

	private double getMouseX() {
		return (double) Mouse.getEventX() * width / Minecraft.getMinecraft().displayWidth;
	}

	private double getMouseY() {
		return height - (double) Mouse.getEventY() * height / Minecraft.getMinecraft().displayHeight - 1;
	}
}
