package org.mtr.mapping.holder;

import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.HolderBase;

public final class BlockEntityType<T> extends HolderBase<ResourceLocation> {

	public BlockEntityType(ResourceLocation data) {
		super(data);
	}
}
