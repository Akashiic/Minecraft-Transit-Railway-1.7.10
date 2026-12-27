package org.mtr.mod.packet;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.world.WorldSettings;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.item.ItemBrush;
import org.mtr.mod.item.ItemDashboard;
import org.mtr.mod.item.ItemLiftRefresher;
import org.mtr.mod.item.ItemNodeModifierBase;

import java.util.Set;

/**
 * The screens already hide what a player is not allowed to do, but a modified client can still send the packets.
 */
public final class PacketPermission {

	/**
	 * The buttons for these are hidden by {@link MinecraftClientData#hasPermission()}.
	 */
	private static final Set<Class<? extends PacketHandler>> BUILDER_PACKETS = Set.of(
			PacketDeleteData.class,
			PacketDeleteRailAction.class
	);
	/**
	 * In adventure mode, the screens for these can still be opened with an item.
	 */
	private static final Set<Class<? extends PacketHandler>> BUILDER_OR_TOOL_PACKETS = Set.of(
			PacketDepotClear.class,
			PacketDepotGenerate.class,
			PacketDepotInstantDeploy.class,
			PacketSetRouteIdHasDisabledAnnouncements.class,
			PacketUpdateData.class,
			PacketUpdateEyeCandyConfig.class,
			PacketUpdateKeyDispenserConfig.class,
			PacketUpdateLiftTrackFloorConfig.class,
			PacketUpdatePIDSConfig.class,
			PacketUpdateRailwaySignConfig.class,
			PacketUpdateSignalConfig.class,
			PacketUpdateTrainAnnouncerConfig.class,
			PacketUpdateTrainScheduleSensorConfig.class,
			PacketUpdateTrainSensorConfig.class
	);

	private PacketPermission() {
	}

	public static boolean isAllowed(PacketHandler packetHandler, ServerPlayerEntity serverPlayerEntity) {
		if (BUILDER_PACKETS.contains(packetHandler.getClass())) {
			return isBuilder(serverPlayerEntity.data);
		} else if (BUILDER_OR_TOOL_PACKETS.contains(packetHandler.getClass())) {
			return isBuilder(serverPlayerEntity.data) || isHoldingTool(serverPlayerEntity.data);
		} else {
			return true;
		}
	}

	private static boolean isBuilder(EntityPlayerMP player) {
		final WorldSettings.GameType gameType = player.theItemInWorldManager.getGameType();
		return gameType == WorldSettings.GameType.CREATIVE || gameType == WorldSettings.GameType.SURVIVAL;
	}

	private static boolean isHoldingTool(EntityPlayerMP player) {
		final Item item = player.getHeldItem() == null ? null : player.getHeldItem().getItem();
		return item instanceof ItemBrush || item instanceof ItemDashboard || item instanceof ItemLiftRefresher || item instanceof ItemNodeModifierBase;
	}
}
