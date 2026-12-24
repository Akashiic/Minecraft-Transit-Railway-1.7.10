package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class Items extends HolderBase<Object> {

	private Items(Object data) {
		super(data);
	}

	public static Item getEmeraldMapped() {
		return new Item(net.minecraft.init.Items.emerald);
	}

	public static Item getShearsMapped() {
		return new Item(net.minecraft.init.Items.shears);
	}
}
