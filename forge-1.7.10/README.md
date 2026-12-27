# Minecraft Transit Railway for Minecraft 1.7.10

This project builds the mod in this repository (the same code as the Fabric and Forge versions) for Minecraft 1.7.10 with Java 21, on top of the GTNH stack.

## Playing

Put these in the `mods` folder of both the server and the client:

| Mod | Tested version |
| --- | --- |
| Minecraft Transit Railway | the jar built below |
| [lwjgl3ify](https://github.com/GTNewHorizons/lwjgl3ify) | 3.1.2 |
| [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) | 0.12.21 |
| [UniMixins](https://github.com/LegacyModdingMC/UniMixins) | 0.3.1 |
| [Hodgepodge](https://github.com/GTNewHorizons/Hodgepodge) | 2.8.31 (recommended, not required) |
| [EndlessIDs](https://modrinth.com/mod/endlessids) | 1.7.4 (needed if the block IDs run out), with [FalsePatternLib](https://modrinth.com/mod/fplib) 1.12.2 and [ChunkAPI](https://modrinth.com/mod/chunkapi) 0.8.4 |

Minecraft Forge has to be 10.13.4.1614 and the game has to run on Java 21 or newer. lwjgl3ify explains how to start the client and the server with a modern Java version.

The online system map is available at `http://localhost:8888`, as in the other versions.

## Building

Gradle needs Java 21 or newer and downloads the other Java versions that it needs. The website has to be built first because the jar contains it.

```sh
cd forge-1.7.10
./gradlew generateWebsiteEntities
npm ci --prefix ../website
npm run build --prefix ../website
VERSION=4.0.5-1.7.10 ./gradlew assemble
```

The mod is `build/libs/mtr-4.0.5-1.7.10.jar`. Without `VERSION`, the version is taken from Git.

`./gradlew runClient21` and `./gradlew runServer21` start the game for development.

## How It Works

The code in `../fabric/src/main/java` only uses Minecraft through Minecraft Mappings (`org.mtr.mapping`). This project implements that library for 1.7.10, so features and fixes that are made upstream do not have to be ported one by one.

- `src/main/java/org/mtr/mapping`: the implementation of Minecraft Mappings. `holder` has the classes of newer versions, `registry` and `mapper` have the API, `impl` has the logic behind them, `render` has the models and the renderer and `mixin` has the mixins. `mixin/core` has fixes for Transport Simulation Core and the common part of Minecraft Mappings, which are only included as bytecode.
- `src/main/java/org/mtr/mod`: classes that replace an upstream class with the same path, and a few new ones. Keep these as few as possible.
- `buildSrc`: generates the source code and converts the resources (JSON models, translations, sounds, recipes and loot tables) and the bytecode of Transport Simulation Core. `SourceGenerator` also has small patches for upstream classes; the build fails if the patched code has changed upstream.
- `src/main/lang`: translations. A language that is not here uses English.

Mixins have to work next to those of other mods. Do not use `@ModifyConstant`, `@Redirect` or `@Overwrite`: only one mod can use them at the same place, and the game crashes when the other one is required. Use `@Inject`, `@ModifyArg` or `@ModifyExpressionValue` (MixinExtras, included in UniMixins) instead.

A block in 1.7.10 only has 16 metadata values, so a block with more states is registered as several blocks. Only the first of them has an item.

### Solid Vehicles

`org.mtr.mod.solid` lets players walk inside and on top of vehicles.

- `CarShapeBuilder` finds the floor, walls, ceiling, doors and furniture of each car from its model. The shape is made of boxes relative to the car.
- `SolidVehicles` moves all vehicles once at the start of each frame. Everything that needs the position of a vehicle in that frame (rendering, camera, player) gets the same one.
- `PlayerRide` stores where the player is relative to the car. Minecraft still calculates the movement with its usual speed; only the collision of the resulting movement is done against the boxes of the car. Every frame, the player is placed at that position again, so they cannot shake.
- `PassengerPositions` does the same for other players with the positions from `PacketPassengerPosition`.

Minecraft draws all players itself at their real position. Mods that replace the player model, such as Yes Steve Model, ignore other positions.

## Block IDs

Because of this, the 194 blocks of the mod use 625 of the 4096 block IDs of vanilla. Large modpacks need EndlessIDs, which raises the limit. It was tested with all blocks of the mod above ID 4095 in the development client: placing, saving, reloading, block data in items and break particles. NotEnoughIDs was not tested.

## Differences from Newer Versions

- Blocks cannot be waterlogged. A block that is placed into a water source gives the water back when it is removed, but water does not show inside it or flow out of it.
- Vanilla textures and items that do not exist in 1.7.10 are replaced by the closest ones. This also applies to the ingredients of recipes.
- The recipes that dye eight blocks to make station color blocks take priority over recipes of other mods with the same shape, such as the wool dyeing of Et Futurum.
- The text-to-speech option uses the speech program of the operating system because the game has no narrator. On Linux, one of `spd-say` (Speech Dispatcher), `espeak-ng` or `espeak` has to be installed.
- The slope of an escalator is up to 1/16 of a block lower for collisions, because the step height of players is smaller.
- A dimension that another mod creates while the server is running needs a server restart before railways can be used there. A warning is logged.
- Drivers can only use the driver key in the main hand, because there is no off hand.
- A cable car route that repeats indefinitely stops sending out cabins when they fill the loop. Upstream adds one every eight seconds forever.
- The server checks if a player is allowed to change the railway. In adventure mode, this needs a brush, a dashboard, a lift refresher or a rail tool in the hand, and nothing can be deleted.
- The server ignores packets from players that are larger than about 16 MB.
- Vehicles and lifts are solid. Players walk inside them, on their roofs and through their gangways with the usual speed, jumps and sneaking, and doors, walls and seats stop them. Upstream moves passengers itself, with a fixed speed and without jumping.
- Because sneaking works in vehicles, Shift and Space have to be held together to leave a vehicle between stations.
- Only players are carried by vehicles, not items or mobs. Seats below a handrail are solid up to the ceiling.
- The client and the server need the same build of the mod, because the port compresses its own packets.

Shader packs work with [Angelica](https://github.com/GTNewHorizons/Angelica), which is optional. The option to disable shadows needs it.

Joining a server for the first time after it starts sometimes stays on the login screen. This is an issue of Minecraft 1.7.10 and Forge that also happens without this mod; cancel and join again.
