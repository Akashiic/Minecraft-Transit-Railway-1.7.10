package org.mtr.mapping.mixin;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import org.mtr.mod.solid.RideHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vehicles are solid for players. Inside of a vehicle, the blocks and the water at the same place do not matter.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

	@Inject(method = "moveEntity", at = @At("HEAD"), cancellable = true)
	private void mtr$moveInVehicle(double x, double y, double z, CallbackInfo callbackInfo) {
		if (RideHooks.move((Entity) (Object) this, x, y, z)) {
			callbackInfo.cancel();
		}
	}

	@Inject(method = "handleWaterMovement", at = @At("HEAD"), cancellable = true)
	private void mtr$ignoreWater(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
		if (RideHooks.isEnclosed((Entity) (Object) this)) {
			callbackInfoReturnable.setReturnValue(false);
		}
	}

	@Inject(method = "handleLavaMovement", at = @At("HEAD"), cancellable = true)
	private void mtr$ignoreLava(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
		if (RideHooks.isEnclosed((Entity) (Object) this)) {
			callbackInfoReturnable.setReturnValue(false);
		}
	}

	@Inject(method = "isInsideOfMaterial", at = @At("HEAD"), cancellable = true)
	private void mtr$ignoreMaterial(Material material, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
		if (RideHooks.isEnclosed((Entity) (Object) this)) {
			callbackInfoReturnable.setReturnValue(false);
		}
	}

	/**
	 * Passengers are as bright as the inside of the vehicle.
	 */
	@Inject(method = "getBrightnessForRender", at = @At("HEAD"), cancellable = true)
	private void mtr$getBrightnessInVehicle(float partialTicks, CallbackInfoReturnable<Integer> callbackInfoReturnable) {
		if (RideHooks.isLit((Entity) (Object) this)) {
			callbackInfoReturnable.setReturnValue(0xF000F0);
		}
	}
}
