package org.mtr.mapping.holder;

import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

/**
 * An empty hand has no item in this version, which is treated like the air item of newer versions.
 */
public final class Item extends HolderBase<net.minecraft.item.Item> {

	public Item(@Nullable net.minecraft.item.Item data) {
		super(data);
	}

	public Item asItem() {
		return this;
	}

	public ItemStack getDefaultStack() {
		return new ItemStack(data == null ? null : new net.minecraft.item.ItemStack(data));
	}

	public Text getName() {
		return new Text(TextData.translatable(getTranslationKey()));
	}

	public String getTranslationKey() {
		return ItemImplementation.getTranslationKey(data);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Item item && data == item.data;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(data);
	}
}
