package org.mtr.mapping.holder;

import net.minecraft.entity.player.InventoryPlayer;
import org.mtr.mapping.tool.HolderBase;

public final class PlayerInventory extends HolderBase<InventoryPlayer> {

	public PlayerInventory(InventoryPlayer data) {
		super(data);
	}

	public int count(Item item) {
		int count = 0;
		for (int i = 0; i < data.getSizeInventory(); i++) {
			final net.minecraft.item.ItemStack itemStack = data.getStackInSlot(i);
			if (itemStack != null && itemStack.getItem() == item.data) {
				count += itemStack.stackSize;
			}
		}
		return count;
	}
}
