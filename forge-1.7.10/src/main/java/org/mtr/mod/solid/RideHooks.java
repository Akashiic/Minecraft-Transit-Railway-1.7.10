package org.mtr.mod.solid;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

import javax.annotation.Nullable;

/**
 * Called from mixins. Players are moved by their own client, so there is no handler on a dedicated server.
 */
public final class RideHooks {

	private static RideHandler handler;

	private RideHooks() {
	}

	static void setHandler(RideHandler newHandler) {
		handler = newHandler;
	}

	public static boolean move(Entity entity, double x, double y, double z) {
		return handler != null && entity.worldObj.isRemote && handler.move(entity, x, y, z);
	}

	public static boolean isRiding(Entity entity) {
		return handler != null && entity.worldObj != null && entity.worldObj.isRemote && handler.isRiding(entity);
	}

	public static boolean isEnclosed(Entity entity) {
		return handler != null && entity.worldObj != null && entity.worldObj.isRemote && handler.isEnclosed(entity);
	}

	public static boolean isLit(Entity entity) {
		return handler != null && entity.worldObj != null && entity.worldObj.isRemote && handler.isLit(entity);
	}

	@Nullable
	public static Vec3 trace(Vec3 start, Vec3 end) {
		return handler == null ? null : handler.trace(start, end);
	}
}
