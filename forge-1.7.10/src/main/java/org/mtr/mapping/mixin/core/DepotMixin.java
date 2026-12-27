package org.mtr.mapping.mixin.core;

import org.mtr.core.data.Depot;
import org.mtr.mapping.impl.PathVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * @see FileLoaderMixin
 */
@Mixin(value = Depot.class, remap = false)
public abstract class DepotMixin implements PathVersion {

	@Unique
	private int mtr$pathVersion;

	@Override
	public int mtr$getPathVersion() {
		return mtr$pathVersion;
	}

	@Override
	public void mtr$increasePathVersion() {
		mtr$pathVersion++;
	}
}
