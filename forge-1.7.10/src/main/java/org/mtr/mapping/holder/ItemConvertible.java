package org.mtr.mapping.holder;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import org.mtr.mapping.tool.HolderBase;

public final class ItemConvertible extends HolderBase<Item> {

	public ItemConvertible(Item data) {
		super(data);
	}

	public ItemConvertible(Block data) {
		super(Item.getItemFromBlock(data));
	}
}
