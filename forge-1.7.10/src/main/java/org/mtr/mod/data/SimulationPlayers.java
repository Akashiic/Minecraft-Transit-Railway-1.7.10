package org.mtr.mod.data;

import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import org.mtr.core.Main;
import org.mtr.core.operation.DepotOperationByName;
import org.mtr.core.serializer.SerializedDataBase;
import org.mtr.core.servlet.QueueObject;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.mixin.core.MainAccessor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The simulation only sends changes to players. It has to start from the beginning when a client has lost everything because the player joined or went to another dimension.
 * Everything here has to be called from the server thread.
 */
public final class SimulationPlayers {

	private static final Map<UUID, Integer> DIMENSIONS = new HashMap<>();

	private SimulationPlayers() {
	}

	public static void join(Main main, ServerPlayerEntity serverPlayerEntity) {
		reset(main, serverPlayerEntity.getUuid());
		DIMENSIONS.put(serverPlayerEntity.getUuid(), serverPlayerEntity.data.dimension);
	}

	public static void disconnect(Main main, ServerPlayerEntity serverPlayerEntity) {
		reset(main, serverPlayerEntity.getUuid());
		DIMENSIONS.remove(serverPlayerEntity.getUuid());
	}

	/**
	 * If a player joins from somewhere else, the old connection may be closed after the new one has started.
	 */
	public static boolean isReplaced(ServerPlayerEntity serverPlayerEntity) {
		final UUID uuid = serverPlayerEntity.getUuid();
		return getPlayers().stream().anyMatch(player -> player.playerNetServerHandler != serverPlayerEntity.data.playerNetServerHandler && new ServerPlayerEntity(player).getUuid().equals(uuid));
	}

	/**
	 * There is no event for every way to change the dimension, such as respawning. This has to be called before anything that the player sends from the new dimension is processed.
	 */
	public static void checkDimension(Main main, ServerPlayerEntity serverPlayerEntity) {
		final Integer oldDimension = DIMENSIONS.get(serverPlayerEntity.getUuid());
		if (oldDimension != null && oldDimension != serverPlayerEntity.data.dimension) {
			join(main, serverPlayerEntity);
		}
	}

	public static void checkDimensions(Main main) {
		getPlayers().forEach(player -> checkDimension(main, new ServerPlayerEntity(player)));
	}

	/**
	 * Uses the same queue as the requests of players because the order matters. The operation does not exist, so only the callback runs.
	 */
	private static void reset(Main main, UUID uuid) {
		((MainAccessor) main).mtr$getSimulators().forEach(simulator -> simulator.sendMessageC2S(new QueueObject("", new DepotOperationByName(), response -> {
			simulator.clients.removeIf(client -> client.uuid.equals(uuid));
			simulator.stopRiding(uuid);
		}, SerializedDataBase.class)));
	}

	@SuppressWarnings("unchecked")
	private static List<EntityPlayerMP> getPlayers() {
		final MinecraftServer minecraftServer = FMLCommonHandler.instance().getMinecraftServerInstance();
		return minecraftServer == null || minecraftServer.getConfigurationManager() == null ? List.of() : minecraftServer.getConfigurationManager().playerEntityList;
	}
}
