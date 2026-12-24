package org.mtr.mapping.registry;

import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.holder.WorldChunk;
import org.mtr.mapping.tool.DummyClass;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class EventRegistry extends DummyClass {

	private final MainEventBus mainEventBus;

	EventRegistry(MainEventBus mainEventBus) {
		this.mainEventBus = mainEventBus;
	}

	public void registerServerStarting(Consumer<MinecraftServer> consumer) {
		mainEventBus.serverStartingConsumer = consumer;
	}

	public void registerServerStarted(Consumer<MinecraftServer> consumer) {
		mainEventBus.serverStartedConsumer = consumer;
	}

	public void registerServerStopping(Consumer<MinecraftServer> consumer) {
		mainEventBus.serverStoppingConsumer = consumer;
	}

	public void registerServerStopped(Consumer<MinecraftServer> consumer) {
		mainEventBus.serverStoppedConsumer = consumer;
	}

	public void registerStartServerTick(Runnable runnable) {
		mainEventBus.startServerTickRunnable = runnable;
	}

	public void registerEndServerTick(Runnable runnable) {
		mainEventBus.endServerTickRunnable = runnable;
	}

	public void registerStartWorldTick(Consumer<ServerWorld> consumer) {
		mainEventBus.startWorldTickRunnable = consumer;
	}

	public void registerEndWorldTick(Consumer<ServerWorld> consumer) {
		mainEventBus.endWorldTickRunnable = consumer;
	}

	public void registerPlayerJoin(BiConsumer<MinecraftServer, ServerPlayerEntity> consumer) {
		mainEventBus.playerJoinRunnable = consumer;
	}

	public void registerPlayerDisconnect(BiConsumer<MinecraftServer, ServerPlayerEntity> consumer) {
		mainEventBus.playerDisconnectRunnable = consumer;
	}

	public void registerChunkLoad(BiConsumer<ServerWorld, WorldChunk> consumer) {
		mainEventBus.chunkLoadConsumer = consumer;
	}

	public void registerChunkUnload(BiConsumer<ServerWorld, WorldChunk> consumer) {
		mainEventBus.chunkUnloadConsumer = consumer;
	}
}
