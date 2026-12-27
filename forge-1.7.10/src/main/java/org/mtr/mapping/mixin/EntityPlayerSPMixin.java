package org.mtr.mapping.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import org.mtr.mod.solid.RideHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPlayerSP.class)
public abstract class EntityPlayerSPMixin {

	/**
	 * Minecraft pushes players out of blocks, but blocks at the edge of a tunnel can be inside of a car.
	 */
	@Inject(method = "func_145771_j", at = @At("HEAD"), cancellable = true)
	private void mtr$doNotPushOutOfBlocks(double x, double y, double z, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
		if (RideHooks.isEnclosed((EntityPlayerSP) (Object) this)) {
			callbackInfoReturnable.setReturnValue(false);
		}
	}
}
