package org.mtr.init;

import cpw.mods.fml.client.IModGuiFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.mtr.mapping.holder.Screen;
import org.mtr.mod.screen.ConfigScreen;

import java.util.Set;

/**
 * Opens the settings of the mod from the list of mods.
 */
public final class ConfigGuiFactory implements IModGuiFactory {

	@Override
	public void initialize(Minecraft minecraft) {
	}

	@Override
	public Class<? extends GuiScreen> mainConfigGuiClass() {
		return ConfigGui.class;
	}

	@Override
	public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
		return null;
	}

	@Override
	public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
		return null;
	}

	/**
	 * Forge creates an instance of this class by itself, so it is only used to open the real screen.
	 */
	public static final class ConfigGui extends GuiScreen {

		private final GuiScreen parent;

		public ConfigGui(GuiScreen parent) {
			this.parent = parent;
		}

		@Override
		public void updateScreen() {
			mc.displayGuiScreen(new ConfigScreen(new Screen(parent)));
		}
	}
}
