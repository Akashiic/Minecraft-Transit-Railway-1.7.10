package org.mtr.mapping.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.mtr.mapping.impl.CameraTrace;
import org.mtr.mod.solid.RideHooks;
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

	/**
	 * The camera behind the player stops at the walls of vehicles as well.
	 */
	@WrapOperation(method = "orientCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;rayTraceBlocks(Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;)Lnet/minecraft/util/MovingObjectPosition;"), require = 0)
	private MovingObjectPosition mtr$stopAtVehicles(WorldClient world, Vec3 start, Vec3 end, Operation<MovingObjectPosition> original) {
		final Vec3 hit = RideHooks.trace(start, end);
		if (hit == null) {
			return original.call(world, start, end);
		}
		// Blocks behind the wall do not matter
		final MovingObjectPosition result = original.call(world, start, hit);
		return result == null ? new MovingObjectPosition(0, 0, 0, 0, hit) : result;
	}
}
