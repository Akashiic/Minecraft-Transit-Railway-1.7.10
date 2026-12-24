package org.mtr.mapping.holder;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.HolderBase;

public final class Screen extends HolderBase<GuiScreen> {

	public Screen(GuiScreen data) {
		super(data);
	}

	public Text getTitle() {
		if (data instanceof ScreenAbstractMapping screenAbstractMapping) {
			return screenAbstractMapping.getTitle2();
		} else {
			// The mod finds these screens by their translation keys in newer versions
			return new Text(data instanceof GuiMainMenu ? TextData.translatable("narrator.screen.title") : data instanceof GuiChat ? TextData.translatable("chat_screen.title") : TextData.literal(""));
		}
	}

	public static boolean hasShiftDown() {
		return GuiScreen.isShiftKeyDown();
	}

	public static boolean hasControlDown() {
		return GuiScreen.isCtrlKeyDown();
	}
}
