package org.mtr.mapping.holder;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.mtr.mapping.impl.TextInput;
import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.GuiDrawing;

import java.util.function.Consumer;

/**
 * A text field with the behavior of newer versions.
 */
public abstract class TextFieldWidgetAbstractMapping extends Widget {

	private String text = "";
	private int maxLength = DEFAULT_MAX_LENGTH;
	private int cursor;
	private int selectionEnd;
	private int firstCharacterIndex;
	private int focusedTicks;
	private String suggestion = "";
	private Consumer<String> changedListener = text -> {
	};

	private static final int DEFAULT_MAX_LENGTH = 32;
	private static final int BORDER_COLOR = 0xFFA0A0A0;
	private static final int FOCUSED_BORDER_COLOR = 0xFFFFFFFF;
	private static final int BACKGROUND_COLOR = 0xFF000000;
	private static final int EDITABLE_TEXT_COLOR = 0xFFE0E0E0;
	private static final int DISABLED_COLOR = 0xFF707070;
	private static final int SUGGESTION_COLOR = 0xFF808080;
	private static final int CURSOR_COLOR = 0xFFD0D0D0;
	private static final int SELECTION_COLOR = 0xFF0000FF;
	private static final int PADDING = 4;
	private static final int CURSOR_BLINK_TICKS = 6;

	public TextFieldWidgetAbstractMapping(int x, int y, int width, int height, Text message) {
		super(x, y, width, height, message);
	}

	public void tick2() {
		focusedTicks++;
	}

	public String getText2() {
		return text;
	}

	public void setText2(String newText) {
		text = newText.substring(0, Math.min(maxLength, newText.length()));
		moveCursor(text.length(), false);
		changedListener.accept(text);
	}

	public void setChangedListener2(Consumer<String> changedListener) {
		this.changedListener = changedListener;
	}

	public void setSuggestion2(String suggestion) {
		this.suggestion = suggestion;
	}

	public void setMaxLength2(int maxLength) {
		this.maxLength = maxLength;
		if (text.length() > maxLength) {
			text = text.substring(0, maxLength);
			changedListener.accept(text);
		}
	}

	public boolean isVisible2() {
		return visible;
	}

	public void setTextFieldFocused2(boolean focused) {
		setFocused2(focused);
	}

	@Override
	public void setFocused2(boolean focused) {
		if (focused && !isFocused2()) {
			focusedTicks = 0;
		}
		super.setFocused2(focused);
	}

	@Override
	public boolean mouseClicked2(double mouseX, double mouseY, int button) {
		if (!visible) {
			return false;
		}
		final boolean isWithin = isWithin(mouseX, mouseY);
		setFocused2(isWithin && active);
		if (isFocused2() && button == 0) {
			moveCursor(firstCharacterIndex + trimToWidth(text.substring(firstCharacterIndex), (int) Math.floor(mouseX) - x - PADDING).length(), GuiScreen.isShiftKeyDown());
			return true;
		} else {
			return false;
		}
	}

	@Override
	public boolean keyPressed(char character, int keyCode) {
		if (!canType()) {
			return false;
		}

		final boolean isShift = GuiScreen.isShiftKeyDown();
		final boolean isControl = GuiScreen.isCtrlKeyDown();
		final char shortcut = getShortcut(character, isControl, isShift);

		if (shortcut == 'a') {
			cursor = text.length();
			selectionEnd = 0;
			updateFirstCharacter(cursor);
			return true;
		} else if (shortcut == 'c') {
			GuiScreen.setClipboardString(getSelectedText());
			return true;
		} else if (shortcut == 'x') {
			GuiScreen.setClipboardString(getSelectedText());
			write("");
			return true;
		} else if (shortcut == 'v') {
			write(GuiScreen.getClipboardString());
			return true;
		}

		switch (keyCode) {
			case Keyboard.KEY_BACK:
				erase(isControl ? findWord(-1) : offsetCursor(-1));
				return true;
			case Keyboard.KEY_DELETE:
				erase(isControl ? findWord(1) : offsetCursor(1));
				return true;
			case Keyboard.KEY_LEFT:
				moveCursor(isControl ? findWord(-1) : offsetCursor(-1), isShift);
				return true;
			case Keyboard.KEY_RIGHT:
				moveCursor(isControl ? findWord(1) : offsetCursor(1), isShift);
				return true;
			case Keyboard.KEY_HOME:
				moveCursor(0, isShift);
				return true;
			case Keyboard.KEY_END:
				moveCursor(text.length(), isShift);
				return true;
			default:
				if (ChatAllowedCharacters.isAllowedCharacter(character)) {
					if (TextInput.isTypedText(keyCode)) {
						write(String.valueOf(character));
					}
					return true;
				} else {
					return false;
				}
		}
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float delta) {
		final GuiDrawing guiDrawing = new GuiDrawing(graphicsHolder);
		guiDrawing.beginDrawingRectangle();
		guiDrawing.drawRectangle(x - 1, y - 1, x + width + 1, y + height + 1, isFocused2() ? FOCUSED_BORDER_COLOR : BORDER_COLOR);
		guiDrawing.drawRectangle(x, y, x + width, y + height, BACKGROUND_COLOR);

		final String visibleText = trimToWidth(text.substring(firstCharacterIndex), getInnerWidth());
		final int textX = x + PADDING;
		final int textY = y + (height - LABEL_HEIGHT) / 2;
		final int cursorX = textX + getVisibleWidth(visibleText, cursor);

		if (cursor != selectionEnd) {
			final int selectionX = textX + getVisibleWidth(visibleText, selectionEnd);
			guiDrawing.drawRectangle(Math.min(cursorX, selectionX), textY - 1, Math.max(cursorX, selectionX), textY + LABEL_HEIGHT + 1, SELECTION_COLOR);
		}

		final boolean isCursorVisible = isFocused2() && focusedTicks / CURSOR_BLINK_TICKS % 2 == 0 && cursor >= firstCharacterIndex && cursor <= firstCharacterIndex + visibleText.length();
		if (isCursorVisible && cursor < text.length()) {
			guiDrawing.drawRectangle(cursorX - 1, textY - 1, cursorX, textY + LABEL_HEIGHT + 1, CURSOR_COLOR);
		}
		guiDrawing.finishDrawingRectangle();

		graphicsHolder.drawText(visibleText, textX, textY, active ? EDITABLE_TEXT_COLOR : DISABLED_COLOR, true, GraphicsHolder.getDefaultLight());
		if (!suggestion.isEmpty() && cursor == text.length()) {
			graphicsHolder.drawText(suggestion, textX + GraphicsHolder.getTextWidth(visibleText), textY, SUGGESTION_COLOR, true, GraphicsHolder.getDefaultLight());
		}
		if (isCursorVisible && cursor == text.length()) {
			graphicsHolder.drawText("_", cursorX, textY, EDITABLE_TEXT_COLOR, true, GraphicsHolder.getDefaultLight());
		}
	}

	/**
	 * Letters that are pressed together with the control key have the character codes 1 to 26.
	 *
	 * @return the letter or 0 if the keys are not a shortcut
	 */
	private static char getShortcut(char character, boolean isControl, boolean isShift) {
		// AltGr counts as control and alt on some systems and types a character
		if (isShift || Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) {
			return 0;
		} else if (character >= 1 && character <= 'z' - 'a' + 1) {
			return (char) (character + 'a' - 1);
		} else {
			return isControl ? Character.toLowerCase(character) : 0;
		}
	}

	boolean canType() {
		return visible && active && isFocused2();
	}

	private void write(String newText) {
		final int start = Math.min(cursor, selectionEnd);
		final int end = Math.max(cursor, selectionEnd);
		final String filteredText = ChatAllowedCharacters.filerAllowedCharacters(newText);
		final String insertedText = filteredText.substring(0, Math.max(0, Math.min(filteredText.length(), maxLength - text.length() + end - start)));
		text = text.substring(0, start) + insertedText + text.substring(end);
		moveCursor(start + insertedText.length(), false);
		changedListener.accept(text);
	}

	private void erase(int newCursor) {
		if (cursor == selectionEnd) {
			selectionEnd = newCursor;
		}
		if (cursor != selectionEnd) {
			write("");
		}
	}

	private String getSelectedText() {
		return text.substring(Math.min(cursor, selectionEnd), Math.max(cursor, selectionEnd));
	}

	private void moveCursor(int newCursor, boolean select) {
		cursor = Math.max(0, Math.min(text.length(), newCursor));
		if (!select) {
			selectionEnd = cursor;
		}
		selectionEnd = Math.min(selectionEnd, text.length());
		updateFirstCharacter(cursor);
	}

	/**
	 * Does not split characters that consist of two code units.
	 */
	private int offsetCursor(int amount) {
		return cursor + amount < 0 || cursor + amount > text.length() ? cursor : text.offsetByCodePoints(cursor, amount);
	}

	private int findWord(int direction) {
		int index = cursor;
		if (direction > 0) {
			while (index < text.length() && text.charAt(index) != ' ') {
				index++;
			}
			while (index < text.length() && text.charAt(index) == ' ') {
				index++;
			}
		} else {
			while (index > 0 && text.charAt(index - 1) == ' ') {
				index--;
			}
			while (index > 0 && text.charAt(index - 1) != ' ') {
				index--;
			}
		}
		return index;
	}

	/**
	 * Scrolls the text to make a position visible.
	 */
	private void updateFirstCharacter(int position) {
		firstCharacterIndex = Math.min(firstCharacterIndex, position);
		while (firstCharacterIndex < position && GraphicsHolder.getTextWidth(text.substring(firstCharacterIndex, position)) > getInnerWidth()) {
			firstCharacterIndex++;
		}
		while (firstCharacterIndex > 0 && GraphicsHolder.getTextWidth(text.substring(firstCharacterIndex - 1)) <= getInnerWidth()) {
			firstCharacterIndex--;
		}
	}

	private int getVisibleWidth(String visibleText, int position) {
		return GraphicsHolder.getTextWidth(visibleText.substring(0, Math.max(0, Math.min(visibleText.length(), position - firstCharacterIndex))));
	}

	private int getInnerWidth() {
		return Math.max(0, width - PADDING * 2);
	}

	private static String trimToWidth(String text, int maxWidth) {
		int length = text.length();
		while (length > 0 && GraphicsHolder.getTextWidth(text.substring(0, length)) > maxWidth) {
			length--;
		}
		return text.substring(0, length);
	}
}
