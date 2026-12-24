package org.mtr.mapping.registry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.creativetab.CreativeTabs;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public final class CreativeModeTabHolder {

	public final CreativeTabs creativeModeTab;

	public CreativeModeTabHolder(Identifier identifier, Supplier<ItemStack> iconSupplier) {
		creativeModeTab = new CreativeModeTabImplementation(String.format("%s.%s", identifier.getNamespace(), identifier.getPath()), iconSupplier);
	}

	private static final class CreativeModeTabImplementation extends CreativeTabs {

		private final Supplier<ItemStack> iconSupplier;

		private CreativeModeTabImplementation(String label, Supplier<ItemStack> iconSupplier) {
			super(label);
			this.iconSupplier = iconSupplier;
		}

		/**
		 * Newer versions show the items in the order of registration instead of the order of their IDs.
		 */
		@SideOnly(Side.CLIENT)
		@Override
		public void displayAllReleventItems(List list) {
			Registry.getItems().values().forEach(item -> {
				if (item.getCreativeTab() == this) {
					item.getSubItems(item, this, list);
				}
			});
		}

		@SideOnly(Side.CLIENT)
		@Override
		public net.minecraft.item.ItemStack getIconItemStack() {
			return iconSupplier.get().data;
		}

		@SideOnly(Side.CLIENT)
		@Override
		public net.minecraft.item.Item getTabIconItem() {
			return iconSupplier.get().data.getItem();
		}
	}
}
