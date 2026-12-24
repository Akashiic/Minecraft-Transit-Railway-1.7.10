package org.mtr.mapping.holder;

import net.minecraft.nbt.NBTTagCompound;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

/**
 * An empty stack is {@code null} in this version.
 */
public final class ItemStack extends HolderBase<net.minecraft.item.ItemStack> {

	private static final ItemStack EMPTY = new ItemStack((net.minecraft.item.ItemStack) null);

	public ItemStack(@Nullable net.minecraft.item.ItemStack data) {
		super(data);
	}

	public ItemStack(ItemConvertible item) {
		this(new net.minecraft.item.ItemStack(item.data));
	}

	public static ItemStack getEmptyMapped() {
		return EMPTY;
	}

	public boolean isEmpty() {
		return data == null || data.getItem() == null || data.stackSize <= 0;
	}

	public Item getItem() {
		return new Item(data == null ? null : data.getItem());
	}

	public int getCount() {
		return data == null ? 0 : data.stackSize;
	}

	public void decrement(int amount) {
		if (data != null) {
			data.stackSize -= amount;
		}
	}

	public CompoundTag getOrCreateTag() {
		if (data == null) {
			return new CompoundTag();
		} else {
			if (data.stackTagCompound == null) {
				data.setTagCompound(new NBTTagCompound());
			}
			return new CompoundTag(data.stackTagCompound);
		}
	}

	public ItemStack setCustomName(Text text) {
		if (data != null) {
			data.setStackDisplayName(text.data.getFormattedString());
		}
		return this;
	}
}
