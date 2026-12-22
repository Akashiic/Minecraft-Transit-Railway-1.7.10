package org.mtr.mixin;

/**
 * The mod casts players on the server to this interface.
 */
public interface PlayerTeleportationStateAccessor {

	void setInTeleportationState(boolean inTeleportationState);

	boolean isInTeleportationState();
}
