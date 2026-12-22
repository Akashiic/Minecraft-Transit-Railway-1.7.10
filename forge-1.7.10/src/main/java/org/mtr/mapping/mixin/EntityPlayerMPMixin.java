package org.mtr.mapping.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import org.mtr.mixin.PlayerTeleportationStateAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Newer versions have this field already, it is {@code true} while the player is allowed to move without any limits.
 */
@Mixin(EntityPlayerMP.class)
public abstract class EntityPlayerMPMixin implements PlayerTeleportationStateAccessor {

	@Unique
	private boolean mtr$inTeleportationState;

	@Override
	public void setInTeleportationState(boolean inTeleportationState) {
		mtr$inTeleportationState = inTeleportationState;
	}

	@Override
	public boolean isInTeleportationState() {
		return mtr$inTeleportationState;
	}
}
