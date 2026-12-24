package org.mtr.mapping.registry;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.ChunkEvent;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.holder.WorldChunk;
import org.mtr.mapping.impl.MainThreadQueue;
import org.mtr.mapping.impl.PlayerUtilities;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Has to be registered to both the Forge and the FML event bus. The server lifecycle events are only sent to the main class of a mod in this version.
 */
public final class MainEventBus {

	Consumer<MinecraftServer> serverStartingConsumer = minecraftServer -> {
	};
	Consumer<MinecraftServer> serverStartedConsumer = minecraftServer -> {
	};
	Consumer<MinecraftServer> serverStoppingConsumer = minecraftServer -> {
	};
	Consumer<MinecraftServer> serverStoppedConsumer = minecraftServer -> {
	};
	Runnable startServerTickRunnable = () -> {
	};
	Runnable endServerTickRunnable = () -> {
	};
	Consumer<ServerWorld> startWorldTickRunnable = world -> {
	};
	Consumer<ServerWorld> endWorldTickRunnable = world -> {
	};
	BiConsumer<MinecraftServer, ServerPlayerEntity> playerJoinRunnable = (minecraftServer, serverPlayerEntity) -> {
	};
	BiConsumer<MinecraftServer, ServerPlayerEntity> playerDisconnectRunnable = (minecraftServer, serverPlayerEntity) -> {
	};
	BiConsumer<ServerWorld, WorldChunk> chunkLoadConsumer = (world, chunk) -> {
	};
	BiConsumer<ServerWorld, WorldChunk> chunkUnloadConsumer = (world, chunk) -> {
	};

	@SubscribeEvent
	public void serverTick(TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			MainThreadQueue.runServerTasks();
			startServerTickRunnable.run();
		} else {
			endServerTickRunnable.run();
		}
	}

	@SubscribeEvent
	public void worldTick(TickEvent.WorldTickEvent event) {
		if (event.side == Side.SERVER && event.world instanceof WorldServer worldServer) {
			(event.phase == TickEvent.Phase.START ? startWorldTickRunnable : endWorldTickRunnable).accept(new ServerWorld(worldServer));
		}
	}

	@SubscribeEvent
	public void playerJoin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.player instanceof EntityPlayerMP player) {
			playerJoinRunnable.accept(new MinecraftServer(player.mcServer), new ServerPlayerEntity(player));
		}
	}

	@SubscribeEvent
	public void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.player instanceof EntityPlayerMP player) {
			PlayerUtilities.resendNoGravity(player);
		}
	}

	@SubscribeEvent
	public void playerDisconnect(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.player instanceof EntityPlayerMP player) {
			playerDisconnectRunnable.accept(new MinecraftServer(player.mcServer), new ServerPlayerEntity(player));
		}
	}

	@SubscribeEvent
	public void chunkLoad(ChunkEvent.Load event) {
		if (event.world instanceof WorldServer worldServer) {
			chunkLoadConsumer.accept(new ServerWorld(worldServer), new WorldChunk(event.getChunk()));
		}
	}

	@SubscribeEvent
	public void chunkUnload(ChunkEvent.Unload event) {
		if (event.world instanceof WorldServer worldServer) {
			chunkUnloadConsumer.accept(new ServerWorld(worldServer), new WorldChunk(event.getChunk()));
		}
	}
}
