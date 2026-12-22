package org.mtr.mapping.impl;

import org.mtr.mapping.holder.TextFormatting;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * An immutable text style. Unlike {@link net.minecraft.util.ChatStyle}, it supports any RGB color and custom fonts.
 *
 * @param color the RGB color or {@code null} for the default color
 * @param font  the font or {@code null} for the default font
 */
public record TextStyle(@Nullable Integer color, boolean bold, boolean italic, boolean underlined, boolean strikethrough, boolean obfuscated, @Nullable ResourceLocation font) {

	public static final TextStyle EMPTY = new TextStyle(null, false, false, false, false, false, null);

	public TextStyle withColor(@Nullable Integer newColor) {
		return new TextStyle(newColor, bold, italic, underlined, strikethrough, obfuscated, font);
	}

	public TextStyle withFont(@Nullable ResourceLocation newFont) {
		return new TextStyle(color, bold, italic, underlined, strikethrough, obfuscated, newFont);
	}

	public TextStyle withFormatting(TextFormatting textFormatting) {
		return switch (textFormatting) {
			case OBFUSCATED -> new TextStyle(color, bold, italic, underlined, strikethrough, true, font);
			case BOLD -> new TextStyle(color, true, italic, underlined, strikethrough, obfuscated, font);
			case STRIKETHROUGH -> new TextStyle(color, bold, italic, underlined, true, obfuscated, font);
			case UNDERLINE -> new TextStyle(color, bold, italic, true, strikethrough, obfuscated, font);
			case ITALIC -> new TextStyle(color, bold, true, underlined, strikethrough, obfuscated, font);
			case RESET -> EMPTY;
			default -> withColor(textFormatting.color);
		};
	}

	/**
	 * @return this style with everything that is not set taken from the parent
	 */
	public TextStyle withParent(TextStyle parent) {
		return new TextStyle(
				color == null ? parent.color : color,
				bold || parent.bold,
				italic || parent.italic,
				underlined || parent.underlined,
				strikethrough || parent.strikethrough,
				obfuscated || parent.obfuscated,
				font == null ? parent.font : font
		);
	}

	/**
	 * @return the closest color that chat messages and tooltips can have
	 */
	@Nullable
	public TextFormatting getClosestColor() {
		if (color == null) {
			return null;
		} else {
			TextFormatting closestColor = TextFormatting.WHITE;
			int closestDifference = Integer.MAX_VALUE;
			for (final TextFormatting textFormatting : TextFormatting.values()) {
				if (textFormatting.color >= 0) {
					final int differenceR = (textFormatting.color >> 16 & 0xFF) - (color >> 16 & 0xFF);
					final int differenceG = (textFormatting.color >> 8 & 0xFF) - (color >> 8 & 0xFF);
					final int differenceB = (textFormatting.color & 0xFF) - (color & 0xFF);
					final int difference = differenceR * differenceR + differenceG * differenceG + differenceB * differenceB;
					if (difference < closestDifference) {
						closestDifference = difference;
						closestColor = textFormatting;
					}
				}
			}
			return closestColor;
		}
	}

	/**
	 * @return the legacy formatting codes for this style
	 */
	public String getFormattingCodes() {
		final StringBuilder stringBuilder = new StringBuilder();
		final TextFormatting closestColor = getClosestColor();
		if (closestColor != null) {
			stringBuilder.append(closestColor.data);
		}
		if (bold) {
			stringBuilder.append(TextFormatting.BOLD.data);
		}
		if (italic) {
			stringBuilder.append(TextFormatting.ITALIC.data);
		}
		if (underlined) {
			stringBuilder.append(TextFormatting.UNDERLINE.data);
		}
		if (strikethrough) {
			stringBuilder.append(TextFormatting.STRIKETHROUGH.data);
		}
		if (obfuscated) {
			stringBuilder.append(TextFormatting.OBFUSCATED.data);
		}
		return stringBuilder.toString();
	}
}
