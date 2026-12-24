package org.mtr.mapping.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import org.mtr.mixin.PlayerTeleportationStateAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Newer versions have this field already, it is {@code true} while the player is allowed to move without any limits. The player also cannot be hurt during that time.
 */
@Mixin(EntityPlayerMP.class)
public abstract class EntityPlayerMPMixin implements PlayerTeleportationStateAccessor {

	@Unique
	private boolean mtr$inTeleportationState;

	@Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
	private void mtr$preventDamage(DamageSource damageSource, float amount, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
		if (mtr$inTeleportationState) {
			callbackInfoReturnable.setReturnValue(false);
		}
	}

	@Override
	public void setInTeleportationState(boolean inTeleportationState) {
		mtr$inTeleportationState = inTeleportationState;
	}

	@Override
	public boolean isInTeleportationState() {
		return mtr$inTeleportationState;
	}
}
