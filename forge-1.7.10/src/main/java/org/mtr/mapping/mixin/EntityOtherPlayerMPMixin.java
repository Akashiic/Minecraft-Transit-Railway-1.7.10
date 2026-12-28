package org.mtr.mapping.mixin;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import org.mtr.mod.solid.PassengerPositions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @see PassengerPositions
 */
@Mixin(EntityOtherPlayerMP.class)
public abstract class EntityOtherPlayerMPMixin {

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void mtr$beforeUpdate(CallbackInfo callbackInfo) {
		PassengerPositions.INSTANCE.beforeUpdate((EntityOtherPlayerMP) (Object) this);
	}

	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void mtr$afterUpdate(CallbackInfo callbackInfo) {
		PassengerPositions.INSTANCE.afterUpdate((EntityOtherPlayerMP) (Object) this);
	}
}
