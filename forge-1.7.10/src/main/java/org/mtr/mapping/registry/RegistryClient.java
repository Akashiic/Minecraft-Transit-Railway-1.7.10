package org.mtr.mapping.registry;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;
import org.mtr.mapping.holder.BlockColorProvider;
import org.mtr.mapping.holder.ClientWorld;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.ItemColorProvider;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.KeyBinding;
import org.mtr.mapping.holder.LivingEntity;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.RenderLayer;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.EntityExtension;
import org.mtr.mapping.mapper.EntityRenderer;
import org.mtr.mapping.impl.SequentialScheduler;
import org.mtr.mapping.render.BlockEntityRendererDispatcher;
import org.mtr.mapping.render.BlockModelRenderer;
import org.mtr.mapping.render.BlockModels;
import org.mtr.mapping.render.BlockOutlineRenderer;
import org.mtr.mapping.render.EntityRendererDispatcher;
import org.mtr.mapping.render.ItemModelRenderer;
import org.mtr.mapping.render.ItemModels;
import org.mtr.mapping.render.JsonModel;
import org.mtr.mapping.render.VanillaTextures;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.util.function.Function;

public final class RegistryClient extends DummyClass {

	private final MainEventBusClient mainEventBusClient = new MainEventBusClient();
	public final EventRegistryClient eventRegistryClient = new EventRegistryClient(mainEventBusClient);
	private final BlockEntityRendererDispatcher blockEntityRendererDispatcher = new BlockEntityRendererDispatcher();
	private final EntityRendererDispatcher entityRendererDispatcher = new EntityRendererDispatcher();
	private final Registry registry;
	private Runnable beforePacket = () -> {
	};

	@Nullable
	private static RegistryClient instance;

	public RegistryClient(Registry registry) {
		this.registry = registry;
		instance = this;
	}

	public void init() {
		MinecraftForge.EVENT_BUS.register(mainEventBusClient);
		FMLCommonHandler.instance().bus().register(mainEventBusClient);
		ClientRegistry.bindTileEntitySpecialRenderer(BlockEntityExtension.class, blockEntityRendererDispatcher);
		RenderingRegistry.registerEntityRenderingHandler(EntityExtension.class, entityRendererDispatcher);
		RenderingRegistry.registerBlockHandler(new BlockModelRenderer());
		MinecraftForge.EVENT_BUS.register(new BlockOutlineRenderer());
		final ItemModelRenderer itemModelRenderer = new ItemModelRenderer();
		Registry.getItems().values().forEach(item -> MinecraftForgeClient.registerItemRenderer(item, itemModelRenderer));

		VanillaTextures.register();
		// This is the first listener, so the models are read again before the textures are loaded
		((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(resourceManager -> JsonModel.clear());
	}

	/**
	 * Minecraft has to be able to load textures at this time, so this has to be called after the pre-initialization stage. The resources are loaded immediately and whenever they are reloaded.
	 */
	public static void loadResources() {
		if (instance != null) {
			((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(instance.mainEventBusClient);
		}
	}

	public <T extends BlockEntityTypeRegistryObject<U>, U extends BlockEntityExtension> void registerBlockEntityRenderer(T blockEntityType, Function<BlockEntityRenderer.Argument, BlockEntityRenderer<U>> rendererInstance) {
		blockEntityRendererDispatcher.register(blockEntityType.get().data, rendererInstance.apply(new BlockEntityRenderer.Argument()));
	}

	public <T extends EntityTypeRegistryObject<U>, U extends EntityExtension> void registerEntityRenderer(T entityType, Function<EntityRenderer.Argument, EntityRenderer<U>> rendererInstance) {
		entityRendererDispatcher.register(entityType.get().data, rendererInstance.apply(new EntityRenderer.Argument()));
	}

	public void registerBlockRenderType(RenderLayer renderLayer, BlockRegistryObject block) {
		BlockModels.registerRenderLayer(block.get().data, renderLayer.data);
	}

	/**
	 * @param key a key code of GLFW, same as newer versions
	 */
	public KeyBinding registerKeyBinding(String translationKey, int key, String categoryKey) {
		final net.minecraft.client.settings.KeyBinding keyBinding = new net.minecraft.client.settings.KeyBinding(translationKey, KeyCodes.fromGlfw(key), categoryKey);
		ClientRegistry.registerKeyBinding(keyBinding);
		return new KeyBinding(keyBinding);
	}

	public void registerBlockColors(BlockColorProvider blockColorProvider, BlockRegistryObject... blocks) {
		for (final BlockRegistryObject block : blocks) {
			BlockModels.registerColor(block.get().data, blockColorProvider);
		}
	}

	public void registerItemColors(ItemColorProvider itemColorProvider, ItemRegistryObject... items) {
		for (final ItemRegistryObject item : items) {
			ItemModels.registerColor(item.get().data, itemColorProvider);
		}
	}

	public void registerItemModelPredicate(ItemRegistryObject item, Identifier identifier, ModelPredicateProvider modelPredicateProvider) {
		ItemModels.registerPredicate(item.get().data, identifier.data, modelPredicateProvider);
	}

	/**
	 * The channel is shared with the server side.
	 */
	public void setupPackets(Identifier identifier) {
		if (registry.channel != null) {
			registry.channel.register(this);
		}
	}

	/**
	 * @param beforePacket called on the client thread before a packet from the server is handled
	 */
	public void setBeforePacket(Runnable beforePacket) {
		this.beforePacket = beforePacket;
	}

	public <T extends PacketHandler> void sendPacketToServer(T data) {
		final NetHandlerPlayClient netHandler = Minecraft.getMinecraft().getNetHandler();
		if (registry.channel != null && netHandler != null) {
			Registry.createPacket(data).send(byteBuf -> registry.channel.sendToServer(registry.wrapPacket(byteBuf, netHandler.getNetworkManager())), new SequentialScheduler(MinecraftClient.getInstance()::execute));
		}
	}

	/**
	 * Called from the network thread.
	 */
	@SubscribeEvent
	public void receivePacketFromServer(FMLNetworkEvent.ClientCustomPacketEvent event) {
		registry.receivePacket(event.manager, Registry.MAX_PARTS_FROM_SERVER, event.packet.payload(), packetHandler -> {
			beforePacket.run();
			packetHandler.runClient();
		}, MinecraftClient.getInstance()::execute);
	}

	@FunctionalInterface
	public interface ModelPredicateProvider {

		float call(ItemStack itemStack, @Nullable ClientWorld clientWorld, @Nullable LivingEntity livingEntity);
	}
}
