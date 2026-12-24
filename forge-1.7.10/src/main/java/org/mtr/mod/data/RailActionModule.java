package org.mtr.mod.data;

import org.mtr.core.data.Rail;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.impl.WorldTicket;
import org.mtr.mapping.mapper.MinecraftServerHelper;
import org.mtr.mod.Init;
import org.mtr.mod.packet.PacketBroadcastRailActions;

public class RailActionModule {

	private final ServerWorld serverWorld;
	private final ObjectArrayList<RailAction> railActions = new ObjectArrayList<>();
	private final WorldTicket worldTicket = new WorldTicket();

	public RailActionModule(ServerWorld serverWorld) {
		this.serverWorld = serverWorld;
	}

	/**
	 * Forge creates a new world object when a dimension is loaded again. Actions of the previous one cannot be continued. This only happens if the dimension could not be kept loaded.
	 */
	public boolean isInWorld(ServerWorld serverWorld) {
		return this.serverWorld.data == serverWorld.data;
	}

	public void tick() {
		if (!railActions.isEmpty() && railActions.get(0).build()) {
			railActions.remove(0);
			broadcastUpdate();
		}
	}

	public void markRailForBridge(Rail rail, ServerPlayerEntity serverPlayerEntity, int radius, BlockState blockState) {
		addRailAction(serverPlayerEntity, new RailAction(serverWorld, serverPlayerEntity, RailActionType.BRIDGE, rail, radius, 0, blockState));
	}

	public void markRailForTunnel(Rail rail, ServerPlayerEntity serverPlayerEntity, int radius, int height) {
		addRailAction(serverPlayerEntity, new RailAction(serverWorld, serverPlayerEntity, RailActionType.TUNNEL, rail, radius, height, null));
	}

	public void markRailForTunnelWall(Rail rail, ServerPlayerEntity serverPlayerEntity, int radius, int height, BlockState blockState) {
		addRailAction(serverPlayerEntity, new RailAction(serverWorld, serverPlayerEntity, RailActionType.TUNNEL_WALL, rail, radius + 1, height + 1, blockState));
	}

	public void removeRailAction(long id) {
		railActions.removeIf(railAction -> railAction.id == id);
		broadcastUpdate();
	}

	private void addRailAction(ServerPlayerEntity serverPlayerEntity, RailAction railAction) {
		railActions.add(railAction);
		worldTicket.acquire(serverWorld.data, serverPlayerEntity.getBlockPos().getX(), serverPlayerEntity.getBlockPos().getZ());
		broadcastUpdate();
	}

	private void broadcastUpdate() {
		if (railActions.isEmpty()) {
			worldTicket.release();
		}
		MinecraftServerHelper.iteratePlayers(serverWorld, serverPlayerEntity -> Init.REGISTRY.sendPacketToClient(serverPlayerEntity, new PacketBroadcastRailActions(railActions)));
	}
}
