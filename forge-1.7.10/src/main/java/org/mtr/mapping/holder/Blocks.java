package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class Blocks extends HolderBase<Object> {

	private Blocks(Object data) {
		super(data);
	}

	public static Block getAirMapped() {
		return new Block(net.minecraft.init.Blocks.air);
	}
}
