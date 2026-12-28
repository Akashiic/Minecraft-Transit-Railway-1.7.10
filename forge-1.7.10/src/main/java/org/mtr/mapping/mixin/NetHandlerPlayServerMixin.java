package org.mtr.mapping.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;
import org.mtr.mixin.PlayerTeleportationStateAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Players in vehicles may move more than ten blocks between two packets.
 */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerMixin {

	@Shadow
	public EntityPlayerMP playerEntity;

	@Shadow
	public int floatingTickCount;

	/**
	 * There are no blocks below players in vehicles, so the server would kick them for flying.
	 */
	@Inject(method = "processPlayer", at = @At("HEAD"))
	private void mtr$allowFloating(C03PacketPlayer packet, CallbackInfo callbackInfo) {
		if (((PlayerTeleportationStateAccessor) playerEntity).isInTeleportationState()) {
			floatingTickCount = 0;
		}
	}

	@ModifyExpressionValue(method = "processPlayer", at = @At(value = "CONSTANT", args = "doubleValue=100"))
	private double mtr$getMaxSquaredDistance(double maxSquaredDistance) {
		return ((PlayerTeleportationStateAccessor) playerEntity).isInTeleportationState() ? Double.MAX_VALUE : maxSquaredDistance;
	}
}
