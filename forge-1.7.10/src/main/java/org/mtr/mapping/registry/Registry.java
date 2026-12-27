package org.mtr.mapping.registry;

import com.gtnewhorizon.gtnhlib.brigadier.BrigadierApi;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.registry.GameRegistry;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.common.MinecraftForge;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockAbstractMapping;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.EntityType;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.Item;
import org.mtr.mapping.holder.ItemSettings;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.impl.ItemSettingsData;
import org.mtr.mapping.impl.MainThreadQueue;
import org.mtr.mapping.impl.PacketActionBarMessage;
import org.mtr.mapping.impl.PacketAssembler;
import org.mtr.mapping.impl.PacketCompression;
import org.mtr.mapping.impl.PacketNoGravity;
import org.mtr.mapping.impl.SequentialScheduler;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockItemExtension;
import org.mtr.mapping.mapper.EntityExtension;
import org.mtr.mapping.tool.DummyClass;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * There is only one instance of this class. Registration has to happen before the pre-initialization stage of Forge has finished.
 */
public final class Registry extends DummyClass {

	@Nullable
	FMLEventChannel channel;
	@Nullable
	private String channelName;
	private final MainEventBus mainEventBus = new MainEventBus();
	final Map<String, Function<PacketBufferReceiver, ? extends PacketHandler>> packets = new HashMap<>();
	public final EventRegistry eventRegistry = new EventRegistry(mainEventBus);
	private BiPredicate<PacketHandler, ServerPlayerEntity> serverPacketFilter = (packetHandler, serverPlayerEntity) -> true;
	private final List<Runnable> blocksToRegister = new ArrayList<>();
	private final List<Runnable> itemsToRegister = new ArrayList<>();
	private final List<Runnable> commandsToRegister = new ArrayList<>();

	@Nullable
	private static Registry instance;
	private static boolean serverStarted;
	private static final Map<String, BiFunction<BlockPos, BlockState, ? extends BlockEntityExtension>> BLOCK_ENTITY_FACTORIES = new HashMap<>();
	private static final Map<Identifier, BlockAbstractMapping> BLOCKS = new LinkedHashMap<>();
	private static final Map<Identifier, net.minecraft.item.Item> ITEMS = new LinkedHashMap<>();
	/**
	 * {@link PacketBufferReceiver} keeps packets in one map while it reads them, but the client and the integrated server receive packets on different threads.
	 */
	private static final Object RECEIVE_LOCK = new Object();
	/**
	 * About 16 MB, players only send single stations, routes and depots.
	 */
	private static final int MAX_PARTS_FROM_CLIENT = 512;
	/**
	 * Only against wrong data, the server is trusted.
	 */
	static final int MAX_PARTS_FROM_SERVER = 0x10000;

	public Registry() {
		instance = this;
	}

	public void init() {
		MinecraftForge.EVENT_BUS.register(mainEventBus);
		FMLCommonHandler.instance().bus().register(mainEventBus);
		blocksToRegister.forEach(Runnable::run);
		itemsToRegister.forEach(Runnable::run);
		blocksToRegister.clear();
		itemsToRegister.clear();
	}

	public BlockRegistryObject registerBlock(Identifier identifier, Supplier<Block> supplier) {
		final BlockRegistryObject blockRegistryObject = new BlockRegistryObject(identifier);
		blocksToRegister.add(() -> {
			final Block block = supplier.get();
			final BlockAbstractMapping primaryBlock = (BlockAbstractMapping) block.data;
			GameRegistry.registerBlock(primaryBlock, null, identifier.getPath());
			for (int i = 1; i < primaryBlock.getStateDefinition().getBlockCount(); i++) {
				final BlockAbstractMapping secondaryBlock = (BlockAbstractMapping) supplier.get().data;
				secondaryBlock.linkToPrimaryBlock(primaryBlock, i);
				GameRegistry.registerBlock(secondaryBlock, null, String.format("%s.states_%s", identifier.getPath(), i));
			}
			primaryBlock.finishRegistration(identifier);
			BLOCKS.put(identifier, primaryBlock);
			blockRegistryObject.set(block);
		});
		return blockRegistryObject;
	}

	public BlockRegistryObject registerBlockWithBlockItem(Identifier identifier, Supplier<Block> supplier, CreativeModeTabHolder... creativeModeTabHolders) {
		return registerBlockWithBlockItem(identifier, supplier, BlockItemExtension::new, creativeModeTabHolders);
	}

	public BlockRegistryObject registerBlockWithBlockItem(Identifier identifier, Supplier<Block> supplier, BiFunction<Block, ItemSettings, BlockItemExtension> function, CreativeModeTabHolder... creativeModeTabHolders) {
		final BlockRegistryObject blockRegistryObject = registerBlock(identifier, supplier);
		itemsToRegister.add(() -> registerItem(identifier, function.apply(blockRegistryObject.get(), getItemSettings(creativeModeTabHolders))));
		return blockRegistryObject;
	}

	public ItemRegistryObject registerItem(Identifier identifier, Function<ItemSettings, Item> function, CreativeModeTabHolder... creativeModeTabHolders) {
		final ItemRegistryObject itemRegistryObject = new ItemRegistryObject(identifier);
		itemsToRegister.add(() -> {
			final Item item = function.apply(getItemSettings(creativeModeTabHolders));
			registerItem(identifier, item.data);
			itemRegistryObject.set(item);
		});
		return itemRegistryObject;
	}

	private static void registerItem(Identifier identifier, net.minecraft.item.Item item) {
		if (item instanceof ItemImplementation.MappedItem mappedItem) {
			mappedItem.setIdentifier(identifier);
		}
		GameRegistry.registerItem(item, identifier.getPath());
		ITEMS.put(identifier, item);
	}

	@SafeVarargs
	public final <T extends BlockEntityExtension> BlockEntityTypeRegistryObject<T> registerBlockEntityType(Identifier identifier, BiFunction<BlockPos, BlockState, T> function, Supplier<Block>... blockSuppliers) {
		BLOCK_ENTITY_FACTORIES.put(identifier.data.toString(), function);
		return new BlockEntityTypeRegistryObject<>(identifier);
	}

	/**
	 * The entities are not known to Minecraft, so they cannot be saved or sent to clients. The only entity in the mod just exists for rendering.
	 */
	public <T extends EntityExtension> EntityTypeRegistryObject<T> registerEntityType(Identifier identifier, BiFunction<EntityType<?>, World, T> function, float width, float height) {
		return new EntityTypeRegistryObject<>(identifier);
	}

	public CreativeModeTabHolder createCreativeModeTabHolder(Identifier identifier, Supplier<ItemStack> iconSupplier) {
		return new CreativeModeTabHolder(identifier, iconSupplier);
	}

	public SoundEventRegistryObject registerSoundEvent(Identifier identifier) {
		return new SoundEventRegistryObject(identifier);
	}

	public void registerCommand(String command, Consumer<CommandBuilder<?>> buildCommand, String... redirects) {
		// There is a new dispatcher every time a server starts
		commandsToRegister.add(() -> {
			final CommandBuilder<LiteralArgumentBuilder<ICommandSender>> commandBuilder = new CommandBuilder<>(LiteralArgumentBuilder.literal(command), command);
			buildCommand.accept(commandBuilder);
			final LiteralCommandNode<ICommandSender> literalCommandNode = BrigadierApi.getCommandDispatcher().register(commandBuilder.argumentBuilder);
			for (final String redirect : redirects) {
				BrigadierApi.getCommandDispatcher().register(LiteralArgumentBuilder.<ICommandSender>literal(redirect).redirect(literalCommandNode));
			}
		});
	}

	public void setupPackets(Identifier identifier) {
		channelName = String.format("%s:%s", identifier.getNamespace(), identifier.getPath());
		channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(channelName);
		channel.register(this);
		registerPacket(PacketActionBarMessage.class, PacketActionBarMessage::new);
		registerPacket(PacketNoGravity.class, PacketNoGravity::new);
	}

	public <T extends PacketHandler> void registerPacket(Class<T> classObject, Function<PacketBufferReceiver, T> getInstance) {
		packets.put(classObject.getName(), getInstance);
	}

	/**
	 * @param serverPacketFilter called on the server thread before a packet from a player is handled, returns if the player is allowed to do that
	 */
	public void setServerPacketFilter(BiPredicate<PacketHandler, ServerPlayerEntity> serverPacketFilter) {
		this.serverPacketFilter = serverPacketFilter;
	}

	public <T extends PacketHandler> void sendPacketToClient(ServerPlayerEntity serverPlayerEntity, T data) {
		if (channel != null && serverPlayerEntity.data.playerNetServerHandler != null) {
			createPacket(data).send(byteBuf -> channel.sendTo(wrapPacket(byteBuf, serverPlayerEntity.data.playerNetServerHandler.netManager), serverPlayerEntity.data), new SequentialScheduler(MainThreadQueue::executeOnServer));
		}
	}

	/**
	 * Called from the network thread.
	 */
	@SubscribeEvent
	public void receivePacketFromClient(FMLNetworkEvent.ServerCustomPacketEvent event) {
		final EntityPlayerMP player = ((NetHandlerPlayServer) event.handler).playerEntity;
		receivePacket(event.manager, MAX_PARTS_FROM_CLIENT, event.packet.payload(), packetHandler -> {
			final ServerPlayerEntity serverPlayerEntity = new ServerPlayerEntity(player);
			if (serverPacketFilter.test(packetHandler, serverPlayerEntity)) {
				packetHandler.runServer(new MinecraftServer(player.mcServer), serverPlayerEntity);
			} else if (PacketAssembler.get(event.manager, MAX_PARTS_FROM_CLIENT).shouldLogProblem()) {
				logInfo(String.format("%s is not allowed to use %s", player.getCommandSenderName(), packetHandler.getClass().getSimpleName()));
			}
		}, MainThreadQueue::executeOnServer);
	}

	void receivePacket(NetworkManager networkManager, int maxParts, ByteBuf byteBuf, Consumer<PacketHandler> consumer, Consumer<Runnable> scheduler) {
		final PacketAssembler packetAssembler = PacketAssembler.get(networkManager, maxParts);
		final ByteBuf completeByteBuf;
		try {
			completeByteBuf = packetAssembler.receive(PacketCompression.decompress(byteBuf));
		} catch (IllegalArgumentException e) {
			if (packetAssembler.shouldLogProblem()) {
				logInfo(String.format("Ignoring a packet from %s: %s", networkManager.getSocketAddress(), e.getMessage()));
			}
			return;
		}

		if (completeByteBuf != null) {
			PacketBufferReceiver.receive(completeByteBuf, packetBufferReceiver -> handlePacket(packetBufferReceiver, packetAssembler, consumer), runnable -> scheduler.accept(() -> {
				synchronized (RECEIVE_LOCK) {
					runnable.run();
				}
			}));
		}
	}

	/**
	 * An exception must not leave this method, otherwise {@link PacketBufferReceiver} would keep the packet forever.
	 */
	private void handlePacket(PacketBufferReceiver packetBufferReceiver, PacketAssembler packetAssembler, Consumer<PacketHandler> consumer) {
		try {
			final Function<PacketBufferReceiver, ? extends PacketHandler> getPacketInstance = packets.get(packetBufferReceiver.readString());
			if (getPacketInstance != null) {
				consumer.accept(getPacketInstance.apply(packetBufferReceiver));
			}
		} catch (Exception e) {
			if (packetAssembler.shouldLogProblem()) {
				logException(e);
			}
		}
	}

	static PacketBufferSender createPacket(PacketHandler data) {
		final PacketBufferSender packetBufferSender = new PacketBufferSender(Unpooled::buffer);
		packetBufferSender.writeString(data.getClass().getName());
		data.write(packetBufferSender);
		return packetBufferSender;
	}

	/**
	 * Minecraft 1.7.10 sends the whole array behind the buffer, so it must not be longer than the data. Otherwise, there would be additional bytes in the middle of data that is split into multiple packets.
	 * Newer versions compress all packets, except in singleplayer.
	 */
	FMLProxyPacket wrapPacket(ByteBuf byteBuf, NetworkManager networkManager) {
		final byte[] data = new byte[byteBuf.readableBytes()];
		byteBuf.readBytes(data);
		return new FMLProxyPacket(Unpooled.wrappedBuffer(networkManager.isLocalChannel() ? data : PacketCompression.compress(data)), channelName);
	}

	/**
	 * For features of newer versions that need a packet in this version.
	 */
	public static void sendInternalPacketToClient(ServerPlayerEntity serverPlayerEntity, PacketHandler data) {
		if (instance != null) {
			instance.sendPacketToClient(serverPlayerEntity, data);
		}
	}

	@Nullable
	public static BlockEntityExtension createBlockEntity(String id, BlockPos blockPos) {
		final BiFunction<BlockPos, BlockState, ? extends BlockEntityExtension> function = BLOCK_ENTITY_FACTORIES.get(id);
		return function == null ? null : function.apply(blockPos, null);
	}

	public static Map<Identifier, BlockAbstractMapping> getBlocks() {
		return Collections.unmodifiableMap(BLOCKS);
	}

	public static Map<Identifier, net.minecraft.item.Item> getItems() {
		return Collections.unmodifiableMap(ITEMS);
	}

	// These events are only available in the main class of the mod

	public static void onServerStarting(net.minecraft.server.MinecraftServer minecraftServer) {
		MainThreadQueue.runServerTasks();
		if (instance != null) {
			instance.commandsToRegister.forEach(Runnable::run);
			instance.mainEventBus.serverStartingConsumer.accept(new MinecraftServer(minecraftServer));
		}
	}

	public static void onServerStarted(net.minecraft.server.MinecraftServer minecraftServer) {
		if (instance != null) {
			serverStarted = true;
			instance.mainEventBus.serverStartedConsumer.accept(new MinecraftServer(minecraftServer));
		}
	}

	public static void onServerStopping(net.minecraft.server.MinecraftServer minecraftServer) {
		if (instance != null && serverStarted) {
			serverStarted = false;
			instance.mainEventBus.serverStoppingConsumer.accept(new MinecraftServer(minecraftServer));
		}
	}

	public static void onServerStopped(net.minecraft.server.MinecraftServer minecraftServer) {
		// Forge does not send the previous event if the server crashes
		onServerStopping(minecraftServer);
		if (instance != null) {
			instance.mainEventBus.serverStoppedConsumer.accept(new MinecraftServer(minecraftServer));
		}
		MainThreadQueue.reset();
	}

	private static ItemSettings getItemSettings(CreativeModeTabHolder... creativeModeTabHolders) {
		final ItemSettings itemSettings = new ItemSettings();
		return creativeModeTabHolders.length == 0 ? itemSettings : new ItemSettings(new ItemSettingsData(itemSettings.data.maxCount(), creativeModeTabHolders[0].creativeModeTab));
	}
}
