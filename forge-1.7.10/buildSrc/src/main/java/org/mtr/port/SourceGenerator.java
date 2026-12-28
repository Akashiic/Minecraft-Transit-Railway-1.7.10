package org.mtr.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.io.FileUtils;
import org.gradle.api.Project;
import org.mtr.core.Generator;
import org.mtr.core.WebserverSetup;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Produces the Java sources that the upstream {@code setupFiles} task writes into the source tree. The output goes to a build directory instead, so the shared sources
 * in {@code fabric/} are never modified.
 */
public final class SourceGenerator {

	/**
	 * These are changed by the patches below instead of being compiled as they are.
	 */
	public static final List<String> PATCHED_SOURCES = List.of(
			"org/mtr/mod/Init.java",
			"org/mtr/mod/InitClient.java",
			"org/mtr/mod/block/BlockEscalatorBase.java",
			"org/mtr/mod/client/MinecraftClientData.java",
			"org/mtr/mod/data/ArrivalsCacheServer.java",
			"org/mtr/mod/data/VehicleExtension.java",
			"org/mtr/mod/packet/PacketAddBalance.java",
			"org/mtr/mod/packet/PacketForwardClientRequest.java",
			"org/mtr/mod/render/MainRenderer.java",
			"org/mtr/mod/render/RenderLifts.java",
			"org/mtr/mod/render/RenderVehicles.java",
			"org/mtr/mod/resource/OptimizedModelWrapper.java",
			"org/mtr/mod/resource/VehicleResource.java"
	);

	private final Path mtrRoot;
	private final Path output;

	/**
	 * @param mtrRoot the root of the MTR repository
	 * @param output  an empty directory; Java sources are written to {@code src/main/java} inside of it
	 */
	public SourceGenerator(Path mtrRoot, Path output) {
		this.mtrRoot = mtrRoot;
		this.output = output;
	}

	public void generate(String version) throws IOException {
		final Path javaOutput = output.resolve("src/main/java/org/mtr");
		final Path fabric = mtrRoot.resolve("fabric/src/main");

		write(javaOutput.resolve("mod/Keys.java"), read(fabric.resolve("KeysTemplate.java")).replace("@version@", version).replace("@server@", "false").replace("@debug@", "false"));
		write(javaOutput.resolve("mod/Patreon.java"), "package org.mtr.mod;public class Patreon{public final String name;public final String tierTitle;public final int tierAmount;public final int tierColor;private Patreon(String name,String tierTitle,int tierAmount,int tierColor){this.name=name;this.tierTitle=tierTitle;this.tierAmount=tierAmount;this.tierColor=tierColor;}public static Patreon[]PATREON_LIST={};}");
		generateTranslations(fabric, javaOutput);

		final Project project = createProject(mtrRoot, output);
		Generator.generateJava(project, "schema/config", "mod/generated/config", false, "mod.config");
		Generator.generateJava(project, "schema/resource", "mod/generated/resource", false, "core.data", "mod.resource");
		Generator.generateJava(project, "schema/legacy", "legacy/generated/resource", false);
		generateWebserverResources(javaOutput);
		patchInit(mtrRoot, javaOutput);
		patchEscalator(mtrRoot, javaOutput);
		patchClientReset(mtrRoot, javaOutput);
		patchSolidVehicles(mtrRoot, javaOutput);
		patchVehicleShapes(mtrRoot, javaOutput);
		patchArrivals(mtrRoot, javaOutput);
		patchPackets(mtrRoot, javaOutput);
	}

	/**
	 * The few places where 1.7.10 works too differently to hide it behind the mappings.
	 */
	private static void patchInit(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/Init.java"));
		// Forge blocks System.exit. The world has just been replaced, so nothing may be saved after this.
		content = replace(content, "System.exit(0);", "cpw.mods.fml.common.FMLCommonHandler.instance().exitJava(0, true);");
		// Dimensions of other mods are only loaded while someone is in them, but the simulation has to know all of them from the start
		content = replace(content, "\t\t\tConfig.init(minecraftServer.getRunDirectory());", "\t\t\tMinecraftServerHelper.iterateUnloadedWorldIds(identifier -> WORLD_ID_LIST.add(getWorldId(identifier)));\n\n\t\t\tConfig.init(minecraftServer.getRunDirectory());");
		content = replace(content, "\t\tfinal Identifier identifier = MinecraftServerHelper.getWorldId(world);\n", "\t\treturn getWorldId(MinecraftServerHelper.getWorldId(world));\n\t}\n\n\tprivate static String getWorldId(Identifier identifier) {\n");
		content = replace(content, "RAIL_ACTION_MODULES.get(serverWorld)", "RAIL_ACTION_MODULES.compute(serverWorld, (key, module) -> module == null || !module.isInWorld(serverWorld) ? new RailActionModule(serverWorld) : module)");
		// Nothing receives the messages of the simulation while a dimension is not loaded. Without a reply, it would keep sending updates to players that have left.
		content = replace(content, "\t\t\tRIDING_PLAYERS.values().forEach(Runnable::run);\n", "\t\t\tRIDING_PLAYERS.values().forEach(Runnable::run);\n\t\t\tprocessMessagesOfUnloadedWorlds();\n");
		content = replace(content, "\tprivate static void updatePlayer(", """
			\tprivate static void processMessagesOfUnloadedWorlds() {
			\t\tif (main != null) {
			\t\t\tfinal java.util.Set<String> loadedWorldIds = new java.util.HashSet<>();
			\t\t\tMinecraftServerHelper.iterateLoadedWorldIds(identifier -> loadedWorldIds.add(getWorldId(identifier)));
			\t\t\tfor (int i = 0; i < WORLD_ID_LIST.size(); i++) {
			\t\t\t\tif (!loadedWorldIds.contains(WORLD_ID_LIST.get(i))) {
			\t\t\t\t\tmain.processMessagesS2C(i, queueObject -> {
			\t\t\t\t\t\tif (queueObject.data instanceof org.mtr.core.operation.VehicleLiftResponse) {
			\t\t\t\t\t\t\tqueueObject.runCallback(new org.mtr.core.operation.PlayerPresentResponse(""));
			\t\t\t\t\t\t}
			\t\t\t\t\t});
			\t\t\t\t}
			\t\t\t}
			\t\t}
			\t}

			\tprivate static void updatePlayer(""".stripTrailing());
		// Mods can create dimensions at any time in 1.7.10, but the simulation cannot add them later
		content = replace(content, "\t\t\t\tfinal String dimension = getWorldId(new World(serverWorld.data));\n", "\t\t\t\tfinal String dimension = getWorldId(new World(serverWorld.data));\n\t\t\t\tif (!WORLD_ID_LIST.contains(dimension) && UNKNOWN_WORLD_IDS.add(dimension)) {\n\t\t\t\t\tLOGGER.warn(\"The dimension [{}] was created after the server started; restart the server to use railways there\", dimension);\n\t\t\t\t}\n");
		content = replace(content, "\t\t\tWORLD_ID_LIST.clear();\n", "\t\t\tWORLD_ID_LIST.clear();\n\t\t\tUNKNOWN_WORLD_IDS.clear();\n");
		content = replace(content, "\tprivate static final ObjectArrayList<String> WORLD_ID_LIST = new ObjectArrayList<>();\n", "\tprivate static final ObjectArrayList<String> WORLD_ID_LIST = new ObjectArrayList<>();\n\tprivate static final java.util.Set<String> UNKNOWN_WORLD_IDS = new java.util.HashSet<>();\n");
		// Without this, the simulation keeps the last state of a player that has left. After coming back, trains and lifts that do not move are missing, and a player who left inside a train stays in it.
		content = replace(content, "\t\tREGISTRY.setupPackets(new Identifier(MOD_ID, \"packet\"));\n", """
				\t\tREGISTRY.setupPackets(new Identifier(MOD_ID, "packet"));
				\t\tREGISTRY.setServerPacketFilter((packetHandler, serverPlayerEntity) -> {
				\t\t\tif (main != null) {
				\t\t\t\torg.mtr.mod.data.SimulationPlayers.checkDimension(main, serverPlayerEntity);
				\t\t\t}
				\t\t\treturn org.mtr.mod.packet.PacketPermission.isAllowed(packetHandler, serverPlayerEntity);
				\t\t});
				""");
		content = replace(content, "registerPlayerJoin((minecraftServer, serverPlayerEntity) -> updatePlayer(serverPlayerEntity, false));", """
				registerPlayerJoin((minecraftServer, serverPlayerEntity) -> {
				\t\t\tupdatePlayer(serverPlayerEntity, false);
				\t\t\tif (main != null) {
				\t\t\t\torg.mtr.mod.data.SimulationPlayers.join(main, serverPlayerEntity);
				\t\t\t}
				\t\t});""");
		content = replace(content, "registerPlayerDisconnect((minecraftServer, serverPlayerEntity) -> RIDING_PLAYERS.remove(serverPlayerEntity.getUuid()));", """
				registerPlayerDisconnect((minecraftServer, serverPlayerEntity) -> {
				\t\t\tif (!org.mtr.mod.data.SimulationPlayers.isReplaced(serverPlayerEntity)) {
				\t\t\t\tRIDING_PLAYERS.remove(serverPlayerEntity.getUuid());
				\t\t\t\tif (main != null) {
				\t\t\t\t\torg.mtr.mod.data.SimulationPlayers.disconnect(main, serverPlayerEntity);
				\t\t\t\t}
				\t\t\t}
				\t\t});""");
		content = replace(content, "\t\t\tif (main != null) {\n\t\t\t\tif (!Config.getServer().getUseThreadedSimulation()) {\n", "\t\t\tif (main != null) {\n\t\t\t\torg.mtr.mod.data.SimulationPlayers.checkDimensions(main);\n\t\t\t\tif (!Config.getServer().getUseThreadedSimulation()) {\n");
		// The position of a passenger in their car. Solid vehicles hold players, so there still is gravity.
		content = replace(content, "\t\tREGISTRY.registerPacket(PacketAddBalance.class, PacketAddBalance::new);\n", "\t\tREGISTRY.registerPacket(PacketAddBalance.class, PacketAddBalance::new);\n\t\tREGISTRY.registerPacket(PacketPassengerPosition.class, PacketPassengerPosition::new);\n");
		content = replace(content, "\t\tserverPlayerEntity.setNoGravity(isRiding);\n", "\t\tserverPlayerEntity.setNoGravity(false);\n");
		write(javaOutput.resolve("mod/Init.java"), content);
	}

	/**
	 * Players can only walk up half a block in 1.7.10 (0.6 blocks in newer versions). The first half of a sloped step is 9/16 above the flat step before it.
	 */
	private static void patchEscalator(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/block/BlockEscalatorBase.java"));
		content = replace(content, "Block.createCuboidShape(0, 0, 0, 16, 8, 16), IBlock.getVoxelShapeByDirection(0, 8, 0, 16, 15, 8,", "Block.createCuboidShape(0, 0, 0, 16, 7, 16), IBlock.getVoxelShapeByDirection(0, 7, 0, 16, 15, 8,");
		write(javaOutput.resolve("mod/block/BlockEscalatorBase.java"), content);
	}

	/**
	 * The data of the previous world is only removed once per tick. An update that arrives in the same tick as the new world would be removed as well, and the server does not send it again.
	 */
	private static void patchClientReset(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/InitClient.java"));
		content = replace(content, """
				\t\t\t\t// If world or dimension changed, reset the data
				\t\t\t\tif (lastClientWorld == null || !lastClientWorld.equals(clientWorld)) {
				\t\t\t\t\tlastClientWorld = clientWorld;
				\t\t\t\t\tMinecraftClientData.reset();
				\t\t\t\t}
				""", "\t\t\t\tresetIfWorldChanged();\n");
		content = replace(content, "\tpublic static void init() {\n", """
				\t/**
				\t * If world or dimension changed, reset the data
				\t */
				\tprivate static void resetIfWorldChanged() {
				\t\tfinal ClientWorld clientWorld = MinecraftClient.getInstance().getWorldMapped();
				\t\tif (clientWorld != null && (lastClientWorld == null || !lastClientWorld.equals(clientWorld))) {
				\t\t\tlastClientWorld = clientWorld;
				\t\t\tMinecraftClientData.reset();
				\t\t}
				\t}

				\tpublic static void init() {
				\t\tREGISTRY_CLIENT.setBeforePacket(InitClient::resetIfWorldChanged);
				""");
		write(javaOutput.resolve("mod/InitClient.java"), content);

		// Players that were inside a train in the previous world stayed invisible
		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/client/MinecraftClientData.java"));
		content = replace(content, "\tpublic static void reset() {\n", "\tpublic static void reset() {\n\t\torg.mtr.mapping.mapper.EntityHelper.HIDDEN_PLAYERS.clear();\n");
		write(javaOutput.resolve("mod/client/MinecraftClientData.java"), content);
	}

	/**
	 * Vehicles are solid, see {@code org.mtr.mod.solid}. They have to be moved before the player, so this no longer happens while they are drawn.
	 */
	private static void patchSolidVehicles(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/data/VehicleExtension.java"));
		// All cars have to be at the same position until the next frame
		content = replace(content, "getSmoothedVehicleCarsAndPositions(long millisElapsed) {\n\t\tfinal double oldRailProgress = railProgress;\n\t\trailProgress = persistentVehicleData.getSmoothedRailProgress(railProgress, persistentVehicleData.getDoorValue() > 0 ? 0 : millisElapsed * (speed == 0 ? Integer.MAX_VALUE : speed / 10));\n", """
				getSmoothedVehicleCarsAndPositions(long millisElapsed) {
				\t\tif (cachedVehicleCarsAndPositions != null && cachedFrame == org.mtr.mod.solid.FrameClock.getFrame()) {
				\t\t\treturn cachedVehicleCarsAndPositions;
				\t\t}
				\t\tfinal double oldRailProgress = railProgress;
				\t\trailProgress = persistentVehicleData.getSmoothedRailProgress(railProgress, 0) + speed * org.mtr.mod.solid.FrameClock.getRemainingMillis();
				""");
		content = replace(content, "\t\trailProgress = oldRailProgress;\n\t\treturn vehicleCarsAndPositions;\n\t}\n", """
				\t\trailProgress = oldRailProgress;
				\t\tcachedVehicleCarsAndPositions = vehicleCarsAndPositions;
				\t\tcachedFrame = org.mtr.mod.solid.FrameClock.getFrame();
				\t\treturn vehicleCarsAndPositions;
				\t}

				\tpublic void smoothRailProgress(long millisElapsed) {
				\t\tpersistentVehicleData.getSmoothedRailProgress(railProgress, persistentVehicleData.getDoorValue() > 0 ? 0 : millisElapsed * (speed == 0 ? Integer.MAX_VALUE : speed / 10));
				\t}
				""");
		content = replace(content, "\tprivate double oldSpeed;\n", "\tprivate double oldSpeed;\n\t@Nullable\n\tprivate ObjectArrayList<ObjectObjectImmutablePair<VehicleCar, ObjectArrayList<ObjectObjectImmutablePair<Vector, Vector>>>> cachedVehicleCarsAndPositions;\n\tprivate int cachedFrame;\n");
		write(javaOutput.resolve("mod/data/VehicleExtension.java"), content);

		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/render/MainRenderer.java"));
		content = replace(content, "\t\t\tmillisElapsed = getMillisElapsed();\n", "\t\t\tmillisElapsed = org.mtr.mod.solid.FrameClock.getMillisElapsed();\n");
		content = remove(content, "\t\t\tMinecraftClientData.getInstance().blockedRailIds.clear();\n", "\t\t\tWORKER_THREAD.start();\n");
		content = remove(content, "\tprivate static long getMillisElapsed() {\n", "\n}\n");
		content = replace(content, "\tprivate static long lastRenderedMillis;\n", "");
		write(javaOutput.resolve("mod/render/MainRenderer.java"), content);

		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/render/RenderVehicles.java"));
		content = replace(content, "\t\t\t\t\t\t\tif (ridingCarNumber == carNumber && offsetVector != null) {\n\t\t\t\t\t\t\t\tdoorHoldingPlayerOffsetPositions.add(offsetVector);\n", "\t\t\t\t\t\t\tfinal Vector3d positionInCar = VehicleRidingMovement.getPositionInCar(vehicle.getId(), carNumber);\n\t\t\t\t\t\t\tif (positionInCar != null) {\n\t\t\t\t\t\t\t\tdoorHoldingPlayerOffsetPositions.add(positionInCar);\n");
		content = replace(content, "doorHoldingPlayerOffset == offsetVector", "doorHoldingPlayerOffset == positionInCar");
		// Minecraft draws all passengers because they are where the vehicle is
		content = remove(content, "\t\t\t\t\t\t// Render the current riding player\n", "\t\t\t\t\t\tif (canRide) {\n\t\t\t\t\t\t\t// Main logic for player movement inside the car\n");
		write(javaOutput.resolve("mod/render/RenderVehicles.java"), content);

		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/render/RenderLifts.java"));
		content = replace(content, "\tprivate static PositionAndRotation getLiftPositionAndRotation(", "\tpublic static PositionAndRotation getLiftPositionAndRotation(");
		write(javaOutput.resolve("mod/render/RenderLifts.java"), content);
	}

	/**
	 * Finds the walls of a vehicle as soon as its model has been loaded.
	 */
	private static void patchVehicleShapes(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/resource/VehicleResource.java"));
		content = replace(content, "modelPropertiesPart.mapDoors(doorways)), force);\n", """
				modelPropertiesPart.mapDoors(doorways)), force);
				\t\t\t\tif (!solidShapes.contains(carNumber, totalCars)) {
				\t\t\t\t\tsolidShapes.create(
				\t\t\t\t\t\t\tcarNumber, totalCars, floors, doorways,
				\t\t\t\t\t\t\tjava.util.stream.Stream.of(PartCondition.NORMAL, PartCondition.DOORS_CLOSED).map(materialGroupsModel::get).filter(java.util.Objects::nonNull).flatMap(ObjectArrayList::stream).map(materialGroup -> materialGroup.materialGroup).filter(java.util.Objects::nonNull),
				\t\t\t\t\t\t\tjava.util.stream.Stream.of(PartCondition.NORMAL, PartCondition.DOORS_CLOSED).map(objModelsModel::get).filter(java.util.Objects::nonNull).flatMap(ObjectArrayList::stream).map(objModel -> objModel.objModel).filter(java.util.Objects::nonNull),
				\t\t\t\t\t\t\thasGangway1, hasGangway2, width, length, id
				\t\t\t\t\t);
				\t\t\t\t}
				""");
		content = replace(content, "\tpublic void queue(StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, int carNumber, int totalCars, int light, boolean noOpenDoorways) {\n", """
				\t/**
				\t * @param wait whether to load the model now if needed
				\t */
				\t@Nullable
				\tpublic org.mtr.mod.solid.CarShape getSolidShape(int carNumber, int totalCars, boolean wait) {
				\t\tfinal int newCarNumber = extraModelsSupplier == null ? 0 : carNumber;
				\t\tfinal int newTotalCars = extraModelsSupplier == null ? 0 : totalCars;
				\t\tif (!solidShapes.contains(newCarNumber, newTotalCars)) {
				\t\t\tgetCachedVehicleResource(carNumber, totalCars, wait);
				\t\t\tif (wait && !solidShapes.contains(newCarNumber, newTotalCars)) {
				\t\t\t\tgetAllModels(newCarNumber, newTotalCars).forEach(vehicleModel -> vehicleModel.cachedModel.getData(true));
				\t\t\t\tbogie1Models.forEach(vehicleModel -> vehicleModel.cachedModel.getData(true));
				\t\t\t\tbogie2Models.forEach(vehicleModel -> vehicleModel.cachedModel.getData(true));
				\t\t\t\tgetCachedVehicleResource(carNumber, totalCars, true);
				\t\t\t}
				\t\t}
				\t\treturn solidShapes.get(newCarNumber, newTotalCars, wait);
				\t}

				\tpublic void queue(StoredMatrixTransformations storedMatrixTransformations, VehicleExtension vehicle, int carNumber, int totalCars, int light, boolean noOpenDoorways) {
				""");
		content = replace(content, "\tprivate static final boolean[][] CHRISTMAS_LIGHT_STAGES = {\n", "\tprivate final org.mtr.mod.solid.CarShapeCache solidShapes = new org.mtr.mod.solid.CarShapeCache();\n\n\tprivate static final boolean[][] CHRISTMAS_LIGHT_STAGES = {\n");
		write(javaOutput.resolve("mod/resource/VehicleResource.java"), content);

		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/resource/OptimizedModelWrapper.java"));
		content = replace(content, "\t\tprivate final OptimizedModel.MaterialGroup materialGroup;\n", "\t\tfinal OptimizedModel.MaterialGroup materialGroup;\n");
		write(javaOutput.resolve("mod/resource/OptimizedModelWrapper.java"), content);
	}

	/**
	 * The cache kept the first world with that name, even after another save was opened or the dimension was unloaded and loaded again.
	 */
	private static void patchArrivals(Path mtrRoot, Path javaOutput) throws IOException {
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/data/ArrivalsCacheServer.java"));
		content = replace(content, "\tprivate final World world;\n", "\tprivate World world;\n");
		content = replace(content, "\t\treturn INSTANCES.computeIfAbsent(MinecraftServerHelper.getWorldId(world).data.toString(), worldId -> new ArrivalsCacheServer(world));\n", """
				\t\tfinal ArrivalsCacheServer instance = INSTANCES.computeIfAbsent(MinecraftServerHelper.getWorldId(world).data.toString(), worldId -> new ArrivalsCacheServer(world));
				\t\tinstance.world = world;
				\t\treturn instance;
				""");
		write(javaOutput.resolve("mod/data/ArrivalsCacheServer.java"), content);
	}

	/**
	 * Packets can come from a modified client, so the server has to check them.
	 */
	private static void patchPackets(Path mtrRoot, Path javaOutput) throws IOException {
		// The same condition as for the buttons in TicketMachineScreen
		String content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/packet/PacketAddBalance.java"));
		content = replace(content, "\t\tfinal ServerWorld serverWorld = serverPlayerEntity.getServerWorld();\n", """
				\t\tif (index < 0 || index >= BUTTON_COUNT || PlayerHelper.getPlayerInventory(new PlayerEntity(serverPlayerEntity.data)).count(Items.getEmeraldMapped()) < Math.pow(2, index)) {
				\t\t\treturn;
				\t\t}
				\t\tfinal ServerWorld serverWorld = serverPlayerEntity.getServerWorld();
				""");
		content = replace(content, "\tprivate static final int EMERALD_TO_DOLLAR = 10;\n", "\tprivate static final int EMERALD_TO_DOLLAR = 10;\n\tprivate static final int BUTTON_COUNT = 10;\n");
		write(javaOutput.resolve("mod/packet/PacketAddBalance.java"), content);

		// Without the slash, the endpoint could contain another host. Without a port, the request cannot be sent.
		content = read(mtrRoot.resolve("fabric/src/main/java/org/mtr/mod/packet/PacketForwardClientRequest.java"));
		content = replace(content, "\t\tInit.REQUEST_HELPER.sendRequest(\n", """
				\t\tif (Init.getServerPort() <= 0 || !endpoint.startsWith("/")) {
				\t\t\tInit.REGISTRY.sendPacketToClient(serverPlayerEntity, new PacketForwardClientRequest("The online system map is disabled on this server.", endpoint, callbackId));
				\t\t\treturn;
				\t\t}
				\t\tInit.REQUEST_HELPER.sendRequest(
				""");
		write(javaOutput.resolve("mod/packet/PacketForwardClientRequest.java"), content);
	}

	private static String replace(String content, String target, String replacement) {
		if (!content.contains(target)) {
			throw new IllegalStateException(String.format("The original source has changed, cannot find: %s", target));
		}
		return content.replace(target, replacement);
	}

	/**
	 * Removes everything from the start text until the end text, which is kept.
	 */
	private static String remove(String content, String start, String end) {
		final int startIndex = content.indexOf(start);
		final int endIndex = startIndex < 0 ? -1 : content.indexOf(end, startIndex);
		if (endIndex < 0) {
			throw new IllegalStateException(String.format("The original source has changed, cannot find: %s ... %s", start, end));
		}
		return content.substring(0, startIndex) + content.substring(endIndex);
	}

	/**
	 * Writes the TypeScript entities that the resource pack creator website is compiled with.
	 */
	public static void generateWebsiteEntities(Path mtrRoot) {
		Generator.generateTypeScript(createProject(mtrRoot, mtrRoot), "schema/resource", "website/src/app/entity/generated");
	}

	/**
	 * Same output as {@code BuildTools.generateTranslations} upstream.
	 */
	private static void generateTranslations(Path fabric, Path javaOutput) throws IOException {
		final StringBuilder stringBuilder = new StringBuilder("package org.mtr.mod.generated.lang;import org.mtr.mapping.holder.MutableText;import org.mtr.mapping.holder.Text;import org.mtr.mapping.mapper.GraphicsHolder;import org.mtr.mapping.mapper.TextHelper;public interface TranslationProvider{\n");
		JsonParser.parseString(read(fabric.resolve("resources/assets/mtr/lang/en_us.json"))).getAsJsonObject().entrySet().forEach(entry -> {
			final String key = entry.getKey();
			stringBuilder.append(String.format("TranslationHolder %s=new TranslationHolder(\"%s\");\n", key.replace(".", "_").toUpperCase(Locale.ENGLISH), key));
		});
		stringBuilder.append("class TranslationHolder{public final String key;private TranslationHolder(String key){this.key=key;}\n");
		stringBuilder.append("public MutableText getMutableText(Object...arguments){return TextHelper.translatable(key,arguments);}\n");
		stringBuilder.append("public Text getText(Object...arguments){return new Text(TextHelper.translatable(key,arguments).data);}\n");
		stringBuilder.append("public String getString(Object...arguments){return getMutableText(arguments).getString();}\n");
		stringBuilder.append("public int width(Object...arguments){return GraphicsHolder.getTextWidth(getMutableText(arguments));}\n");
		stringBuilder.append("}}");
		write(javaOutput.resolve("mod/generated/lang/TranslationProvider.java"), stringBuilder.toString());
	}

	/**
	 * Embeds the resource pack creator website. It has to be built beforehand (see the README); without it the mod works, but the creator page is empty.
	 */
	private void generateWebserverResources(Path javaOutput) throws IOException {
		if (Files.isDirectory(mtrRoot.resolve("website/dist/website/browser"))) {
			final Path websiteCopy = output.resolve("website/dist/website/browser");
			FileUtils.copyDirectory(mtrRoot.resolve("website/dist/website/browser").toFile(), websiteCopy.toFile());
			WebserverSetup.setup(output.toFile(), "", "mod");
		}
		final Path webserverResources = javaOutput.resolve("mod/generated/WebserverResources.java");
		if (!Files.exists(webserverResources)) {
			write(webserverResources, "package org.mtr.mod.generated;public final class WebserverResources{public static String get(String resource){return null;}}");
		}
	}

	/**
	 * Same output as {@code BuildTools.copyVehicleTemplates} upstream.
	 */
	public static String generateCustomResources(Path fabric) throws IOException {
		final List<String> vehicles = new ArrayList<>();
		final List<Path> templates;
		try (final Stream<Path> stream = Files.list(fabric.resolve("vehicle_templates"))) {
			templates = stream.sorted().toList();
		}

		for (final Path template : templates) {
			final JsonObject fileObject = JsonParser.parseString(read(template)).getAsJsonObject();
			final JsonObject replacementObject = fileObject.getAsJsonObject("replacements");
			final int variationCount = replacementObject.entrySet().stream().map(Map.Entry::getValue).findFirst().orElse(new JsonArray()).getAsJsonArray().size();

			for (final JsonElement vehicleElement : fileObject.getAsJsonArray("vehicles")) {
				for (int i = 0; i < variationCount; i++) {
					final JsonObject vehicleObject = vehicleElement.getAsJsonObject();
					final double length = replacementObject.getAsJsonArray("lengths").get(i).getAsDouble();
					if (length > 0) {
						final String id = vehicleObject.get("id").getAsString();
						final String replacements = replacementObject.toString();
						vehicleObject.addProperty("length", length);

						if (replacements.contains("boat_small") && replacements.contains("boat_medium")) {
							setBogies(vehicleObject, -1, 1);
						} else if (replacements.contains("a320")) {
							setBogies(vehicleObject, -14.25, -2);
						} else if (replacements.contains("br_423")) {
							setBogies(vehicleObject, -6, 6);
						} else if (length <= 4 || length <= 14 && id.contains("cab_3")) {
							setBogies(vehicleObject, 0, 0);
						} else {
							setBogies(
									vehicleObject,
									-length / 2 + (length <= 14 && (id.contains("trailer") || id.contains("cab_2")) ? 0 : 4),
									length / 2 - (length <= 14 && (id.contains("trailer") || id.contains("cab_1")) ? 0 : 4)
							);
						}
					}

					String vehicle = vehicleObject.toString();
					for (final Map.Entry<String, JsonElement> entry : replacementObject.entrySet()) {
						vehicle = vehicle.replace(String.format("@%s@", entry.getKey()), entry.getValue().getAsJsonArray().get(i).getAsString());
					}
					vehicles.add(vehicle);
				}
			}
		}

		return read(fabric.resolve("mtr_custom_resources_template.json")).replace("\"@token@\"", String.join(",", vehicles));
	}

	private static void setBogies(JsonObject vehicleObject, double bogie1Position, double bogie2Position) {
		vehicleObject.addProperty("bogie1Position", bogie1Position);
		vehicleObject.addProperty("bogie2Position", bogie2Position);
	}

	/**
	 * {@link Generator} only asks the project for its two directories: the root (schemas) and the project directory (output).
	 */
	private static Project createProject(Path root, Path projectDirectory) {
		return (Project) Proxy.newProxyInstance(Project.class.getClassLoader(), new Class<?>[]{Project.class}, (proxy, method, arguments) -> switch (method.getName()) {
			case "getRootDir" -> root.toFile();
			case "getProjectDir" -> projectDirectory.toFile();
			default -> throw new UnsupportedOperationException(method.getName());
		});
	}

	static String read(Path path) throws IOException {
		return Files.readString(path, StandardCharsets.UTF_8);
	}

	static void write(Path path, String content) throws IOException {
		Files.createDirectories(path.getParent());
		Files.writeString(path, content, StandardCharsets.UTF_8);
	}
}
