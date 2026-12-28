package org.mtr.mod.solid;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import org.mtr.mapping.holder.ClientPlayerEntity;
import org.mtr.mod.KeyBindings;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.client.VehicleRidingMovement;
import org.mtr.mod.generated.lang.TranslationProvider;

/**
 * Runs everything about solid vehicles on the client in the right order.
 */
public final class SolidVehicles {

	private World world;

	private SolidVehicles() {
	}

	public static void init() {
		final SolidVehicles solidVehicles = new SolidVehicles();
		FMLCommonHandler.instance().bus().register(solidVehicles);
		MinecraftForge.EVENT_BUS.register(solidVehicles);
		RideHooks.setHandler(PlayerRide.INSTANCE);
	}

	/**
	 * Vehicles have to be moved before anything uses the position of the player in this frame. In newer versions, this happens while the world is drawn.
	 * The priority is low because {@link org.mtr.mapping.render.FrameTimer} has to be first.
	 */
	@SubscribeEvent(priority = EventPriority.LOW)
	public void renderTick(TickEvent.RenderTickEvent event) {
		final Minecraft minecraft = Minecraft.getMinecraft();
		if (event.phase != TickEvent.Phase.START) {
			return;
		}
		if (minecraft.theWorld != world) {
			world = minecraft.theWorld;
			SolidCars.clear();
			PassengerPositions.INSTANCE.clear();
		}
		if (minecraft.theWorld != null && minecraft.thePlayer != null) {
			FrameClock.nextFrame();
			simulate(FrameClock.getMillisElapsed());
			final long ridingVehicleId = PlayerRide.INSTANCE.getVehicleId();
			SolidCars.update(minecraft.thePlayer, vehicleId -> vehicleId == ridingVehicleId || PassengerPositions.INSTANCE.isNeeded(vehicleId));
			PlayerRide.INSTANCE.onFrame(minecraft.thePlayer, event.renderTickTime);
			PassengerPositions.INSTANCE.onFrame(event.renderTickTime);
		}
	}

	/**
	 * Same as in {@link org.mtr.mod.render.MainRenderer} upstream
	 */
	private static void simulate(long millisElapsed) {
		final MinecraftClientData minecraftClientData = MinecraftClientData.getInstance();
		minecraftClientData.blockedRailIds.clear();
		minecraftClientData.vehicles.forEach(vehicle -> {
			vehicle.simulate(millisElapsed);
			vehicle.smoothRailProgress(millisElapsed);
		});
		minecraftClientData.lifts.forEach(lift -> {
			lift.tick(millisElapsed);
			if (VehicleRidingMovement.isRiding(lift.getId()) && VehicleRidingMovement.showShiftProgressBar()) {
				new ClientPlayerEntity(Minecraft.getMinecraft().thePlayer).sendMessage(TranslationProvider.GUI_MTR_PRESS_TO_SELECT_FLOOR.getText(KeyBindings.LIFT_MENU.getBoundKeyLocalizedText().getString()), true);
			}
		});
	}

	@SubscribeEvent
	public void clientTick(TickEvent.ClientTickEvent event) {
		final Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld != null && minecraft.thePlayer != null && minecraft.theWorld == world && !minecraft.isGamePaused()) {
			if (event.phase == TickEvent.Phase.START) {
				PlayerRide.INSTANCE.onTickStart();
				PassengerPositions.INSTANCE.onTickStart();
			} else {
				PlayerRide.INSTANCE.onTickEnd();
				PassengerPositions.INSTANCE.send(minecraft.thePlayer, PlayerRide.INSTANCE.getCar(), PlayerRide.INSTANCE.getLocalPosition());
			}
		}
	}

	/**
	 * Blocks can be inside of a car, for example at the edge of a tunnel.
	 */
	@SubscribeEvent
	public void renderBlockOverlay(RenderBlockOverlayEvent event) {
		if (RideHooks.isEnclosed(event.player)) {
			event.setCanceled(true);
		}
	}
}
