package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.EntityAbstractMapping;
import org.mtr.mapping.holder.EntityType;
import org.mtr.mapping.holder.World;

public abstract class EntityExtension extends EntityAbstractMapping {

	public EntityExtension(EntityType<?> type, World world) {
		super(type, world);
		// Entities are always rendered, the renderers decide what is visible
		ignoreFrustumCheck = true;
		noClip = true;
	}

	public void setPosition2(double x, double y, double z) {
		super.setPosition(x, y, z);
	}

	/**
	 * Not affected by the render distance of entities.
	 */
	@Override
	public final boolean isInRangeToRender3d(double x, double y, double z) {
		return true;
	}

	@Override
	public final boolean isInRangeToRenderDist(double distance) {
		return true;
	}
}
