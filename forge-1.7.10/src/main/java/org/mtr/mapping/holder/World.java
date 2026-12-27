package org.mtr.mapping.holder;

import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import org.mtr.mapping.impl.IntPosition;
import org.mtr.mapping.impl.RawId;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class World extends HolderBase<net.minecraft.world.World> {

	private static final int DEFAULT_FLAGS = 3;
	private static final int BLOCK_BREAK_EVENT = 2001;

	public World(net.minecraft.world.World data) {
		super(data);
	}

	public static World cast(HolderBase<?> holder) {
		return new World((net.minecraft.world.World) holder.data);
	}

	public boolean isClient() {
		return data.isRemote;
	}

	public boolean getIsClientMapped() {
		return data.isRemote;
	}

	@Nullable
	public BlockEntity getBlockEntity(BlockPos pos) {
		final TileEntity tileEntity = data.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
		return tileEntity == null ? null : new BlockEntity(tileEntity);
	}

	public BlockState getBlockState(BlockPos pos) {
		return new BlockState(WorldUtilities.getState(data, pos.data));
	}

	public boolean setBlockState(BlockPos pos, BlockState state) {
		return setBlockState(pos, state, DEFAULT_FLAGS);
	}

	public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
		return WorldUtilities.setState(data, pos.data, state.data, flags);
	}

	public FluidState getFluidState(BlockPos pos) {
		if (data.getBlock(pos.getX(), pos.getY(), pos.getZ()).getMaterial() == Material.water) {
			return new FluidState(data.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ()) == 0 ? Blocks.water : Blocks.flowing_water);
		} else {
			return new FluidState(Blocks.air);
		}
	}

	public ChunkManager getChunkManager() {
		return new ChunkManager(data);
	}

	public int getLightLevel(LightType type, BlockPos pos) {
		return data.getSavedLightValue(type.data, pos.getX(), pos.getY(), pos.getZ());
	}

	public Scoreboard getScoreboard() {
		return new Scoreboard(data.getScoreboard());
	}

	@Nullable
	public MinecraftServer getServer() {
		return data.isRemote ? null : new MinecraftServer(net.minecraft.server.MinecraftServer.getServer());
	}

	public int getTopY(HeightMapType heightMapType, int x, int z) {
		return data.getPrecipitationHeight(x, z);
	}

	public boolean isEmittingRedstonePower(BlockPos pos, Direction direction) {
		return data.getIndirectPowerOutput(pos.getX(), pos.getY(), pos.getZ(), direction.ordinal());
	}

	public boolean isRegionLoaded(BlockPos min, BlockPos max) {
		return data.checkChunksExist(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
	}

	public void playSound(@Nullable PlayerEntity player, BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
		WorldUtilities.playSound(data, player == null ? null : player.data, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound.data.toString(), volume, pitch);
	}

	public void syncWorldEvent(@Nullable PlayerEntity player, int eventId, BlockPos pos, int eventData) {
		final int gameEventData = eventId == BLOCK_BREAK_EVENT ? RawId.toParticleData(eventData) : eventData;
		data.playAuxSFXAtEntity(player == null ? null : player.data, eventId, pos.getX(), pos.getY(), pos.getZ(), gameEventData);
	}

	public void updateNeighbors(BlockPos pos, Block block) {
		WorldUtilities.notifyNeighbors(data, new IntPosition(pos.getX(), pos.getY(), pos.getZ()), block.data);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof World world && data == world.data;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(data);
	}
}
