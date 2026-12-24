package org.mtr.mapping.holder;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Two worlds are considered equal if they are the same dimension, because Forge replaces the world object when a dimension is unloaded and loaded again.
 */
public final class ServerWorld extends HolderBase<WorldServer> {

	public ServerWorld(WorldServer data) {
		super(data);
	}

	public static ServerWorld cast(HolderBase<?> holder) {
		return new ServerWorld((WorldServer) holder.data);
	}

	@Nullable
	public BlockEntity getBlockEntity(BlockPos pos) {
		loadChunk(pos);
		final TileEntity tileEntity = data.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
		return tileEntity == null ? null : new BlockEntity(tileEntity);
	}

	public BlockState getBlockState(BlockPos pos) {
		loadChunk(pos);
		return new BlockState(WorldUtilities.getState(data, pos.data));
	}

	public boolean setBlockState(BlockPos pos, BlockState state) {
		loadChunk(pos);
		return WorldUtilities.setState(data, pos.data, state.data, 3);
	}

	@Nullable
	public PlayerEntity getPlayerByUuid(UUID uuid) {
		final EntityPlayer player = WorldUtilities.getPlayer(data, uuid);
		return player == null ? null : new PlayerEntity(player);
	}

	public MinecraftServer getServer() {
		return new MinecraftServer(net.minecraft.server.MinecraftServer.getServer());
	}

	public void playSound(@Nullable PlayerEntity player, BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
		new World(data).playSound(player, pos, sound, category, volume, pitch);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof ServerWorld serverWorld && data.provider.dimensionId == serverWorld.data.provider.dimensionId;
	}

	@Override
	public int hashCode() {
		return data.provider.dimensionId;
	}

	/**
	 * Hodgepodge makes the server world look empty in places that have not been generated yet, instead of generating them like usual. Rail actions would then build nothing there.
	 */
	private void loadChunk(BlockPos pos) {
		final int chunkX = pos.getX() >> 4;
		final int chunkZ = pos.getZ() >> 4;
		if (!data.theChunkProviderServer.chunkExists(chunkX, chunkZ)) {
			data.theChunkProviderServer.loadChunk(chunkX, chunkZ);
		}
	}
}
