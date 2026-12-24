package org.mtr.mapping.registry;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.sound.SoundSetupEvent;
import net.minecraftforge.event.world.ChunkEvent;
import org.mtr.mapping.holder.ClientWorld;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.SoundManager;
import org.mtr.mapping.holder.WorldChunk;
import org.mtr.mapping.mapper.EntityHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.render.FrameTimer;
import org.mtr.mapping.render.SoundDistances;
import org.mtr.mapping.render.TrueTypeFont;
import org.mtr.mapping.tool.DummyClass;
import paulscode.sound.SoundSystemConfig;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Has to be registered to both the Forge and the FML event bus.
 */
public final class MainEventBusClient implements IResourceManagerReloadListener {

	/**
	 * Vehicles play many sounds at the same time. The total is close to the number of sounds that newer versions can play, and most sound cards support at least 255.
	 */
	private static final int NORMAL_SOUND_CHANNELS = 224;
	private static final int STREAMING_SOUND_CHANNELS = 16;

	Runnable startClientTickRunnable = () -> {
	};
	Runnable endClientTickRunnable = () -> {
	};
	Runnable clientJoinRunnable = () -> {
	};
	Runnable clientDisconnectRunnable = () -> {
	};
	Runnable resourceReloadRunnable = () -> {
	};
	Consumer<ClientWorld> startWorldTickRunnable = world -> {
	};
	Consumer<ClientWorld> endWorldTickRunnable = world -> {
	};
	BiConsumer<ClientWorld, WorldChunk> chunkLoadConsumer = (world, chunk) -> {
	};
	BiConsumer<ClientWorld, WorldChunk> chunkUnloadConsumer = (world, chunk) -> {
	};
	Consumer<GraphicsHolder> guiRenderingConsumers = graphicsHolder -> {
	};

	/**
	 * There is no event for the ticks of the client world in this version.
	 */
	@SubscribeEvent
	public void clientTick(TickEvent.ClientTickEvent event) {
		final Minecraft minecraft = Minecraft.getMinecraft();
		final boolean isWorldTicking = minecraft.theWorld != null && !minecraft.isGamePaused();
		if (event.phase == TickEvent.Phase.START) {
			SoundManager.tick();
			startClientTickRunnable.run();
			if (isWorldTicking) {
				startWorldTickRunnable.accept(new ClientWorld(minecraft.theWorld));
			}
		} else {
			if (isWorldTicking) {
				endWorldTickRunnable.accept(new ClientWorld(minecraft.theWorld));
			}
			endClientTickRunnable.run();
		}
	}

	@SubscribeEvent
	public void renderTick(TickEvent.RenderTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			FrameTimer.onFrame();
		}
	}

	/**
	 * Without enough channels, sounds stop each other. Other mods may have set a higher number already.
	 */
	@SubscribeEvent
	public void soundSetup(SoundSetupEvent event) {
		SoundSystemConfig.setNumberNormalChannels(Math.max(NORMAL_SOUND_CHANNELS, SoundSystemConfig.getNumberNormalChannels()));
		SoundSystemConfig.setNumberStreamingChannels(Math.max(STREAMING_SOUND_CHANNELS, SoundSystemConfig.getNumberStreamingChannels()));
	}

	/**
	 * Called from the network thread, before any packets are handled.
	 */
	@SubscribeEvent
	public void clientJoin(FMLNetworkEvent.ClientConnectedToServerEvent event) {
		MinecraftClient.getInstance().execute(clientJoinRunnable);
	}

	/**
	 * Called from the network thread.
	 */
	@SubscribeEvent
	public void clientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
		MinecraftClient.getInstance().execute(clientDisconnectRunnable);
	}

	@SubscribeEvent
	public void chunkLoad(ChunkEvent.Load event) {
		if (event.world instanceof WorldClient worldClient) {
			chunkLoadConsumer.accept(new ClientWorld(worldClient), new WorldChunk(event.getChunk()));
		}
	}

	@SubscribeEvent
	public void chunkUnload(ChunkEvent.Unload event) {
		if (event.world instanceof WorldClient worldClient) {
			chunkUnloadConsumer.accept(new ClientWorld(worldClient), new WorldChunk(event.getChunk()));
		}
	}

	@SubscribeEvent
	public void guiRendering(RenderGameOverlayEvent.Post event) {
		if (event.type == RenderGameOverlayEvent.ElementType.ALL) {
			GraphicsHolder.createForGui(guiRenderingConsumers);
		}
	}

	@SubscribeEvent
	public void renderPlayer(RenderPlayerEvent.Pre event) {
		if (EntityHelper.shouldCancelRendering(event.entityPlayer)) {
			event.setCanceled(true);
		}
	}

	@Override
	public void onResourceManagerReload(IResourceManager resourceManager) {
		TrueTypeFont.clear();
		SoundDistances.reload();
		try {
			resourceReloadRunnable.run();
		} catch (Exception e) {
			DummyClass.logException(e);
		}
	}
}
