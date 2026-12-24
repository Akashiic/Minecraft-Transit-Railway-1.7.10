package org.mtr.mapping.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerLoginClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.login.server.S02PacketLoginSuccess;
import org.mtr.mapping.impl.PlayerIdentity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @see PlayerIdentity
 */
@Mixin(NetHandlerLoginClient.class)
public abstract class NetHandlerLoginClientMixin {

	@Inject(method = "handleLoginSuccess", at = @At("HEAD"))
	private void mtr$setClientPlayer(S02PacketLoginSuccess packet, CallbackInfo callbackInfo) {
		PlayerIdentity.setClientPlayer(EntityPlayer.func_146094_a(Minecraft.getMinecraft().getSession().func_148256_e()), ((LoginSuccessAccessor) packet).mtr$getProfile().getId());
	}
}
