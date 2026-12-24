package org.mtr.mapping.mixin;

import net.minecraft.client.renderer.EntityRenderer;
import org.mtr.mapping.impl.CameraTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @see CameraTrace
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

	@Inject(method = "orientCamera", at = @At("HEAD"))
	private void mtr$beforeOrientCamera(float partialTicks, CallbackInfo callbackInfo) {
		CameraTrace.setActive(true);
	}

	@Inject(method = "orientCamera", at = @At("RETURN"))
	private void mtr$afterOrientCamera(float partialTicks, CallbackInfo callbackInfo) {
		CameraTrace.setActive(false);
	}
}
