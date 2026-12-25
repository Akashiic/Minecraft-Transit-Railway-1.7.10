package org.mtr.mapping.mixin;

import net.minecraft.server.MinecraftServer;
import org.mtr.mapping.impl.MainThreadQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Newer versions run tasks of other threads while waiting for the next tick. Without this, they would just run a bit later.
 * The wait happens here, so nothing is left to sleep. Unlike a redirect, this does not stop other mods from changing the same call.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

	@ModifyArg(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V"), remap = false, require = 0)
	private long mtr$runTasksWhileWaiting(long millis) throws InterruptedException {
		MainThreadQueue.waitAndRunServerTasks(millis);
		return 0;
	}
}
