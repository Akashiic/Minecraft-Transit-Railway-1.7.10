package org.mtr.mapping.impl;

/**
 * Newer versions have this attribute for all entities.
 */
public interface NoGravityAccessor {

	void mtr$setNoGravity(boolean noGravity);

	boolean mtr$hasNoGravity();
}
