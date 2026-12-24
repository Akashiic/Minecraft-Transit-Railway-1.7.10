package org.mtr.mapping.holder;

import net.minecraft.util.EnumChatFormatting;

public enum TextFormatting {
	BLACK(0x000000), DARK_BLUE(0x0000AA), DARK_GREEN(0x00AA00), DARK_AQUA(0x00AAAA), DARK_RED(0xAA0000), DARK_PURPLE(0xAA00AA), GOLD(0xFFAA00), GRAY(0xAAAAAA), DARK_GRAY(0x555555), BLUE(0x5555FF), GREEN(0x55FF55), AQUA(0x55FFFF), RED(0xFF5555), LIGHT_PURPLE(0xFF55FF), YELLOW(0xFFFF55), WHITE(0xFFFFFF),
	OBFUSCATED(-1), BOLD(-1), STRIKETHROUGH(-1), UNDERLINE(-1), ITALIC(-1), RESET(-1);

	public final EnumChatFormatting data;
	/**
	 * the RGB color or -1 if this is not a color
	 */
	public final int color;

	TextFormatting(int color) {
		this.data = EnumChatFormatting.valueOf(name());
		this.color = color;
	}

	public static TextFormatting getWhiteMapped() {
		return WHITE;
	}
}
