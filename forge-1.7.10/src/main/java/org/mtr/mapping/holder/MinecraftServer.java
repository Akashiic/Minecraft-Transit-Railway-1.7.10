package org.mtr.mapping.holder;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraftforge.common.DimensionManager;
import org.mtr.mapping.impl.MainThreadQueue;
import org.mtr.mapping.tool.HolderBase;

import java.io.File;
import java.nio.file.Path;

public final class MinecraftServer extends HolderBase<net.minecraft.server.MinecraftServer> {

	public MinecraftServer(net.minecraft.server.MinecraftServer data) {
		super(data);
	}

	public void execute(Runnable runnable) {
		MainThreadQueue.executeOnServer(runnable);
	}

	public ServerWorld getOverworld() {
		return new ServerWorld(data.worldServerForDimension(0));
	}

	public PlayerManager getPlayerManager() {
		return new PlayerManager(data.getConfigurationManager());
	}

	public File getRunDirectory() {
		return data.getFile(".");
	}

	public Path getSavePath(WorldSavePath worldSavePath) {
		return DimensionManager.getCurrentSaveRootDirectory().toPath().resolve(worldSavePath.data);
	}

	public boolean isRunning() {
		return data.isServerRunning();
	}

	public void stop(boolean waitForShutdown) {
		data.initiateShutdown();
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof MinecraftServer minecraftServer && data == minecraftServer.data;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(data);
	}
}
