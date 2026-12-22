package org.mtr.mapping.mixin;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import org.mtr.mixin.PlayerTeleportationStateAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Players in vehicles may move more than ten blocks between two packets.
 */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerMixin {

	@Shadow
	public EntityPlayerMP playerEntity;

	@ModifyConstant(method = "processPlayer", constant = @Constant(doubleValue = 100))
	private double mtr$getMaxSquaredDistance(double maxSquaredDistance) {
		return ((PlayerTeleportationStateAccessor) playerEntity).isInTeleportationState() ? Double.MAX_VALUE : maxSquaredDistance;
	}
}
