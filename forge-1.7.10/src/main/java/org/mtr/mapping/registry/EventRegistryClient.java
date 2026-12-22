package org.mtr.mapping.registry;

import org.mtr.mapping.holder.ClientWorld;
import org.mtr.mapping.holder.WorldChunk;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.tool.DummyClass;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class EventRegistryClient extends DummyClass {

	private final MainEventBusClient mainEventBusClient;

	EventRegistryClient(MainEventBusClient mainEventBusClient) {
		this.mainEventBusClient = mainEventBusClient;
	}

	public void registerStartClientTick(Runnable runnable) {
		mainEventBusClient.startClientTickRunnable = runnable;
	}

	public void registerEndClientTick(Runnable runnable) {
		mainEventBusClient.endClientTickRunnable = runnable;
	}

	public void registerStartWorldTick(Consumer<ClientWorld> consumer) {
		mainEventBusClient.startWorldTickRunnable = consumer;
	}

	public void registerEndWorldTick(Consumer<ClientWorld> consumer) {
		mainEventBusClient.endWorldTickRunnable = consumer;
	}

	public void registerClientJoin(Runnable runnable) {
		mainEventBusClient.clientJoinRunnable = runnable;
	}

	public void registerClientDisconnect(Runnable runnable) {
		mainEventBusClient.clientDisconnectRunnable = runnable;
	}

	public void registerChunkLoad(BiConsumer<ClientWorld, WorldChunk> consumer) {
		mainEventBusClient.chunkLoadConsumer = consumer;
	}

	public void registerChunkUnload(BiConsumer<ClientWorld, WorldChunk> consumer) {
		mainEventBusClient.chunkUnloadConsumer = consumer;
	}

	public void registerGuiRendering(Consumer<GraphicsHolder> consumer) {
		mainEventBusClient.guiRenderingConsumers = consumer;
	}

	public void registerResourceReloadEvent(Runnable runnable) {
		mainEventBusClient.resourceReloadRunnable = runnable;
	}
}
