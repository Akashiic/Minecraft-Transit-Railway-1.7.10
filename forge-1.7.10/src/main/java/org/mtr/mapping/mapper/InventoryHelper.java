package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.Inventory;
import org.mtr.mapping.holder.ItemStack;

import java.util.function.Predicate;

public final class InventoryHelper {

	private InventoryHelper() {
	}

	/**
	 * @param maxCount the number of items to remove or a negative number to remove all matching items
	 * @param dryRun   only count the items
	 * @return the number of items that were removed
	 */
	public static int remove(Inventory inventory, Predicate<ItemStack> shouldRemove, int maxCount, boolean dryRun) {
		int count = 0;
		for (int i = 0; i < inventory.data.getSizeInventory(); i++) {
			final net.minecraft.item.ItemStack itemStack = inventory.data.getStackInSlot(i);
			if (itemStack != null && shouldRemove.test(new ItemStack(itemStack))) {
				final int removeCount = maxCount < 0 ? itemStack.stackSize : Math.min(maxCount - count, itemStack.stackSize);
				count += removeCount;
				if (!dryRun && removeCount > 0) {
					inventory.data.decrStackSize(i, removeCount);
				}
				if (maxCount > 0 && count >= maxCount) {
					break;
				}
			}
		}
		if (!dryRun && count > 0) {
			inventory.data.markDirty();
		}
		return count;
	}
}
