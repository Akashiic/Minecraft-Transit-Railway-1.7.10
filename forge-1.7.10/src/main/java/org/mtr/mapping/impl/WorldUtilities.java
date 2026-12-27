package org.mtr.mapping.impl;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.WorldAccess;
import org.mtr.mapping.mapper.BlockExtension;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Block state operations with the behaviour of newer versions of Minecraft.
 */
public final class WorldUtilities {

	/**
	 * Greater than 0 while a block is being set by {@link #setState} or neighbors are being notified by {@link #notifyNeighbors}. Only used by the server thread.
	 */
	private static int settingState = 0;

	private static final int UPDATE_NEIGHBORS = 1;
	private static final int NO_SHAPE_UPDATES = 16;
	private static final int NO_DROPS = 32;
	private static final int VANILLA_FLAGS = 7;
	private static final int DEFAULT_SOUND_RADIUS = 16;
	/**
	 * Player positions are derived from the eye height in this version, so they can be off by a rounding error.
	 */
	private static final double POSITION_EPSILON = 1E-6;

	private WorldUtilities() {
	}

	public static StateData getState(IBlockAccess world, IntPosition position) {
		return getState(world, position.x(), position.y(), position.z());
	}

	public static StateData getState(IBlockAccess world, int x, int y, int z) {
		return StateData.get(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z));
	}

	/**
	 * Besides setting the block, this lets the surrounding blocks adapt to the change in the direction it came from. Minecraft 1.7.10 only has undirected neighbor updates.
	 */
	public static boolean setState(World world, IntPosition position, StateData state, int flags) {
		final boolean changed;
		if (world.isRemote) {
			changed = world.setBlock(position.x(), position.y(), position.z(), state.getStoredBlock(), state.getStoredMetadata(), flags & VANILLA_FLAGS);
		} else {
			WaterRestorer.beforeSetBlock(world, position, state);
			settingState++;
			try {
				changed = world.setBlock(position.x(), position.y(), position.z(), state.getStoredBlock(), state.getStoredMetadata(), flags & VANILLA_FLAGS);
			} finally {
				settingState--;
			}
		}

		if (changed && !world.isRemote && (flags & NO_SHAPE_UPDATES) == 0) {
			updateNeighborShapes(world, position, state, flags & ~(UPDATE_NEIGHBORS | NO_DROPS));
		}

		return changed;
	}

	/**
	 * Sends neighbor updates without letting any block adapt its state, which is what {@code World.updateNeighbors} does in newer versions.
	 * The mod calls it while a multi-block structure is only partly placed, so adapting at that moment would remove the placed parts.
	 */
	public static void notifyNeighbors(World world, IntPosition position, Block block) {
		if (world.isRemote) {
			world.notifyBlocksOfNeighborChange(position.x(), position.y(), position.z(), block);
		} else {
			settingState++;
			try {
				world.notifyBlocksOfNeighborChange(position.x(), position.y(), position.z(), block);
			} finally {
				settingState--;
			}
		}
	}

	/**
	 * Lets the six surrounding blocks adapt to a block.
	 */
	public static void updateNeighborShapes(World world, IntPosition position, StateData state, int flags) {
		for (final Direction direction : Direction.values()) {
			updateShape(world, position.add(direction.getOffsetX(), direction.getOffsetY(), direction.getOffsetZ()), direction.getOpposite(), position, state, flags);
		}
	}

	/**
	 * Called when an unknown neighbor of the block has changed.
	 */
	public static void updateOwnShape(World world, IntPosition position) {
		if (!world.isRemote && settingState == 0) {
			for (final Direction direction : Direction.values()) {
				final IntPosition neighborPosition = position.add(direction.getOffsetX(), direction.getOffsetY(), direction.getOffsetZ());
				if (world.blockExists(neighborPosition.x(), neighborPosition.y(), neighborPosition.z())) {
					updateShape(world, position, direction, neighborPosition, getState(world, neighborPosition), 3);
				}
			}
		}
	}

	private static void updateShape(World world, IntPosition position, Direction direction, IntPosition neighborPosition, StateData neighborState, int flags) {
		if (position.y() >= 0 && position.y() < world.getHeight() && world.blockExists(position.x(), position.y(), position.z()) && world.getBlock(position.x(), position.y(), position.z()) instanceof BlockExtension) {
			final StateData state = getState(world, position);
			final StateData newState = ((BlockExtension) state.block).getStateForNeighborUpdate2(new BlockState(state), direction, new BlockState(neighborState), new WorldAccess(world), new BlockPos(position), new BlockPos(neighborPosition)).data;
			if (!newState.equals(state)) {
				if (newState.block.getMaterial() == Material.air) {
					world.func_147480_a(position.x(), position.y(), position.z(), (flags & NO_DROPS) == 0);
				} else {
					setState(world, position, newState, flags & ~NO_DROPS);
				}
			}
		}
	}

	/**
	 * The raw ID is used in item data and in particle events, so it has the format that Minecraft expects.
	 */
	public static int getRawId(StateData state) {
		return RawId.encode(Block.getIdFromBlock(state.getStoredBlock()), state.getStoredMetadata());
	}

	public static StateData getStateFromRawId(int id) {
		return StateData.get(Block.getBlockById(RawId.getBlockId(id)), RawId.getMetadata(id));
	}

	/**
	 * @param player the player that already hears the sound because of the clientside call
	 */
	public static void playSound(World world, @Nullable EntityPlayer player, double x, double y, double z, String sound, float volume, float pitch) {
		if (world.isRemote) {
			if (player != null) {
				world.playSound(x, y, z, sound, volume, pitch, false);
			}
		} else {
			MinecraftServer.getServer().getConfigurationManager().sendToAllNearExcept(player, x, y, z, volume > 1 ? DEFAULT_SOUND_RADIUS * volume : DEFAULT_SOUND_RADIUS, world.provider.dimensionId, new S29PacketSoundEffect(sound, x, y, z, volume, pitch));
		}
	}

	/**
	 * @return the Y position of the feet. {@link Entity#posY} is at the eyes for the client player.
	 */
	public static double getFeetY(Entity entity) {
		return entity.boundingBox.minY;
	}

	public static IntPosition getBlockPosition(Entity entity) {
		return new IntPosition(MathHelper.floor_double(entity.posX), MathHelper.floor_double(getFeetY(entity) + POSITION_EPSILON), MathHelper.floor_double(entity.posZ));
	}

	@Nullable
	public static EntityPlayer getPlayer(World world, UUID uuid) {
		for (final Object player : world.playerEntities) {
			if (PlayerIdentity.getUuid((EntityPlayer) player).equals(uuid)) {
				return (EntityPlayer) player;
			}
		}
		return null;
	}

	@Nullable
	public static EntityPlayerMP getPlayer(MinecraftServer minecraftServer, UUID uuid) {
		for (final Object player : minecraftServer.getConfigurationManager().playerEntityList) {
			if (((EntityPlayerMP) player).getUniqueID().equals(uuid)) {
				return (EntityPlayerMP) player;
			}
		}
		return null;
	}
}
