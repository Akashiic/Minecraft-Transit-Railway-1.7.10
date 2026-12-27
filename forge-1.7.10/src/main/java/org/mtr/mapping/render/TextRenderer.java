package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.impl.TextSegment;
import org.mtr.mapping.impl.TextStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws text with any color and font.
 */
public final class TextRenderer {

	private static final int OPAQUE = 0xFF000000;
	private static final int ALPHA_THRESHOLD = 0xFC000000;

	private TextRenderer() {
	}

	/**
	 * @return the horizontal position after the text
	 */
	public static float draw(List<TextSegment> segments, float x, float y, int color, boolean shadow) {
		final FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
		// Same as in all versions of Minecraft: colors without an alpha channel are opaque
		final int newColor = (color & ALPHA_THRESHOLD) == 0 ? color | OPAQUE : color;
		float currentX = x;

		for (final TextSegment segment : segments) {
			final TextStyle style = segment.style();
			final int segmentColor = style.color() == null ? newColor : newColor & OPAQUE | style.color();
			final TrueTypeFont trueTypeFont = style.font() == null ? null : TrueTypeFont.get(style.font());
			if (trueTypeFont == null) {
				final String text = style.withColor(null).getFormattingCodes() + segment.text();
				DrawState.pushMatrix();
				GL11.glTranslatef(currentX, y, 0);
				fontRenderer.drawString(text, 0, 0, segmentColor, shadow);
				DrawState.popMatrix();
				currentX += fontRenderer.getStringWidth(text);
			} else {
				currentX = trueTypeFont.draw(segment.text(), style, currentX, y, segmentColor, shadow);
			}
		}
		GL11.glColor4f(1, 1, 1, 1);
		return currentX;
	}

	public static float getWidth(List<TextSegment> segments) {
		float width = 0;
		for (final TextSegment segment : segments) {
			width += getWidth(segment.text(), segment.style());
		}
		return width;
	}

	private static float getWidth(String text, TextStyle style) {
		final TrueTypeFont trueTypeFont = style.font() == null ? null : TrueTypeFont.get(style.font());
		return trueTypeFont == null ? Minecraft.getMinecraft().fontRenderer.getStringWidth(style.withColor(null).getFormattingCodes() + text) : trueTypeFont.getWidth(text, style);
	}

	/**
	 * Splits text into lines at spaces if possible.
	 */
	public static List<List<TextSegment>> wrap(List<TextSegment> segments, int maxWidth) {
		final List<List<TextSegment>> lines = new ArrayList<>();
		final Line line = new Line();

		for (final TextSegment segment : segments) {
			segment.text().codePoints().forEach(codePoint -> {
				if (codePoint == '\n') {
					lines.add(line.split(line.characters.size(), line.characters.size()));
				} else {
					final StyledCharacter character = new StyledCharacter(new String(Character.toChars(codePoint)), segment.style());
					if (codePoint != ' ' && !line.characters.isEmpty() && line.width + character.width > maxWidth) {
						final int lastSpace = line.findLastSpace();
						lines.add(lastSpace < 0 ? line.split(line.characters.size(), line.characters.size()) : line.split(lastSpace, lastSpace + 1));
					}
					line.add(character);
				}
			});
		}

		if (!line.characters.isEmpty() || lines.isEmpty()) {
			lines.add(line.split(line.characters.size(), line.characters.size()));
		}
		return lines;
	}

	private static final class StyledCharacter {

		private final String text;
		private final TextStyle style;
		private final float width;

		private StyledCharacter(String text, TextStyle style) {
			this.text = text;
			this.style = style;
			width = getWidth(text, style);
		}
	}

	private static final class Line {

		private float width;
		private final List<StyledCharacter> characters = new ArrayList<>();

		private void add(StyledCharacter character) {
			characters.add(character);
			width += character.width;
		}

		private int findLastSpace() {
			for (int i = characters.size() - 1; i >= 0; i--) {
				if (characters.get(i).text.equals(" ")) {
					return i;
				}
			}
			return -1;
		}

		/**
		 * @return everything before {@code end}; everything starting at {@code nextStart} stays in this line
		 */
		private List<TextSegment> split(int end, int nextStart) {
			final List<TextSegment> segments = new ArrayList<>();
			final StringBuilder stringBuilder = new StringBuilder();
			for (int i = 0; i < end; i++) {
				final StyledCharacter character = characters.get(i);
				stringBuilder.append(character.text);
				if (i + 1 == end || !characters.get(i + 1).style.equals(character.style)) {
					segments.add(new TextSegment(stringBuilder.toString(), character.style));
					stringBuilder.setLength(0);
				}
			}

			final List<StyledCharacter> remainingCharacters = new ArrayList<>(characters.subList(nextStart, characters.size()));
			characters.clear();
			width = 0;
			remainingCharacters.forEach(this::add);
			return segments;
		}
	}
}
