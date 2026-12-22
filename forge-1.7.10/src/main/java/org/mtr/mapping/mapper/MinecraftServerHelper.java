package org.mtr.mapping.mapper;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.tool.DummyClass;

import java.util.ArrayList;
import java.util.function.Consumer;

public final class MinecraftServerHelper extends DummyClass {

	public static void iterateWorlds(MinecraftServer minecraftServer, Consumer<ServerWorld> consumer) {
		for (final WorldServer world : DimensionManager.getWorlds()) {
			consumer.accept(new ServerWorld(world));
		}
	}

	public static void iteratePlayers(MinecraftServer minecraftServer, Consumer<ServerPlayerEntity> consumer) {
		new ArrayList<>(minecraftServer.data.getConfigurationManager().playerEntityList).forEach(player -> consumer.accept(new ServerPlayerEntity((EntityPlayerMP) player)));
	}

	public static void iteratePlayers(ServerWorld serverWorld, Consumer<ServerPlayerEntity> consumer) {
		// The world may have been replaced since the holder was created
		final WorldServer world = DimensionManager.getWorld(serverWorld.data.provider.dimensionId);
		new ArrayList<>((world == null ? serverWorld.data : world).playerEntities).forEach(player -> {
			if (player instanceof EntityPlayerMP playerMP) {
				consumer.accept(new ServerPlayerEntity(playerMP));
			}
		});
	}

	/**
	 * The vanilla dimensions have the same names as in newer versions.
	 */
	public static Identifier getWorldId(World world) {
		return switch (world.data.provider.dimensionId) {
			case 0 -> new Identifier("minecraft", "overworld");
			case -1 -> new Identifier("minecraft", "the_nether");
			case 1 -> new Identifier("minecraft", "the_end");
			default -> new Identifier("forge", "dimension_" + world.data.provider.dimensionId);
		};
	}
}
