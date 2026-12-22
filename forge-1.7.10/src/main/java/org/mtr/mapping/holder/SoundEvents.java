package org.mtr.mapping.holder;

import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.HolderBase;

public final class SoundEvents extends HolderBase<Object> {

	private SoundEvents(Object data) {
		super(data);
	}

	public static SoundEvent getEntityExperienceOrbPickupMapped() {
		return new SoundEvent(new ResourceLocation("random.orb"));
	}
}
