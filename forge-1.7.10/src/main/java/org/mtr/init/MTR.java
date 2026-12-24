package org.mtr.init;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import net.minecraft.server.MinecraftServer;
import org.mtr.mapping.impl.Recipes;
import org.mtr.mapping.impl.WorldTicket;
import org.mtr.mapping.registry.Registry;
import org.mtr.mod.Init;

@Mod(modid = Init.MOD_ID, name = "Minecraft Transit Railway", version = Tags.VERSION, acceptedMinecraftVersions = "[1.7.10]", dependencies = "required-after:gtnhlib@[0.7,);required-after:lwjgl3ify", guiFactory = "org.mtr.init.ConfigGuiFactory")
public final class MTR {

	@SidedProxy(clientSide = "org.mtr.init.ClientProxy", serverSide = "org.mtr.init.CommonProxy")
	public static CommonProxy proxy;

	private MinecraftServer minecraftServer;

	/**
	 * Blocks and items have to be registered before Minecraft loads the textures, which happens right after this stage.
	 */
	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event) {
		Init.init();
		WorldTicket.init(this);
		proxy.preInit();
	}

	@Mod.EventHandler
	public void init(FMLInitializationEvent event) {
		proxy.init();
	}

	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event) {
		Recipes.register();
	}

	@Mod.EventHandler
	public void serverStarting(FMLServerStartingEvent event) {
		minecraftServer = event.getServer();
		Registry.onServerStarting(minecraftServer);
	}

	@Mod.EventHandler
	public void serverStarted(FMLServerStartedEvent event) {
		Registry.onServerStarted(minecraftServer);
	}

	@Mod.EventHandler
	public void serverStopping(FMLServerStoppingEvent event) {
		Registry.onServerStopping(minecraftServer);
	}

	@Mod.EventHandler
	public void serverStopped(FMLServerStoppedEvent event) {
		Registry.onServerStopped(minecraftServer);
		minecraftServer = null;
	}
}
