package org.mtr.mapping.mixin;

import net.minecraft.server.MinecraftServer;
import org.mtr.mapping.impl.MainThreadQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Newer versions run tasks of other threads while waiting for the next tick. Without this, they would just run a bit later, so it does not matter if another mod already replaces this.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

	@Redirect(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V"), remap = false, require = 0)
	private void mtr$runTasksWhileWaiting(long millis) throws InterruptedException {
		MainThreadQueue.waitAndRunServerTasks(millis);
	}
}
