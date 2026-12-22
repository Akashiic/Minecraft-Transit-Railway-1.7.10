package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.mtr.mapping.tool.HolderBase;

public final class Window extends HolderBase<ScaledResolution> {

	public Window(Minecraft minecraft) {
		super(new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight));
	}

	public int getScaledWidth() {
		return data.getScaledWidth();
	}

	public int getScaledHeight() {
		return data.getScaledHeight();
	}
}
