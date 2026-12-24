package org.mtr.mapping.holder;

import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.HolderBase;

public final class SoundEvent extends HolderBase<ResourceLocation> {

	public SoundEvent(ResourceLocation data) {
		super(data);
	}

	public Identifier getId() {
		return new Identifier(data);
	}
}
