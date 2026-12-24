package org.mtr.mapping.impl;

import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import org.mtr.mapping.holder.SlabType;

import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft 1.7.10 has no waterlogged blocks. Positions where a block that can be waterlogged has replaced a water source are saved with the world, so that the
 * water comes back when the block is removed.
 */
public final class WaterRestorer {

	private static final String NAME = "mtr_water";

	private WaterRestorer() {
	}

	/**
	 * Called on the server before a block of the mod is set.
	 */
	static void beforeSetBlock(World world, IntPosition position, StateData state) {
		if (state.definition == null || !state.definition.isWaterloggable()) {
			return;
		}

		final int x = position.x();
		final int y = position.y();
		final int z = position.z();
		final boolean isDoubleSlab = state.contains(StateProperties.TYPE) && state.getValue(StateProperties.TYPE) == SlabType.DOUBLE;

		if (!isDoubleSlab && world.getBlock(x, y, z).getMaterial() == Material.water && world.getBlockMetadata(x, y, z) == 0) {
			final Data data = getData(world);
			data.positions.add(toLong(x, y, z));
			data.markDirty();
		} else if (isDoubleSlab || !isWaterloggable(world, x, y, z)) {
			remove(world, x, y, z);
		}
	}

	/**
	 * Called when a block of the mod is replaced by a different block.
	 */
	public static void onBlockRemoved(World world, int x, int y, int z) {
		if (world.isRemote || !getData(world).positions.contains(toLong(x, y, z))) {
			return;
		}

		if (world.isAirBlock(x, y, z)) {
			// The block is still being changed, so the water has to wait
			MainThreadQueue.executeNextTick(() -> {
				if (world.isAirBlock(x, y, z) && remove(world, x, y, z)) {
					world.setBlock(x, y, z, Blocks.flowing_water, 0, 3);
				}
			});
		} else if (!isWaterloggable(world, x, y, z)) {
			remove(world, x, y, z);
		}
	}

	private static boolean isWaterloggable(World world, int x, int y, int z) {
		return world.getBlock(x, y, z) instanceof StatefulBlock statefulBlock && statefulBlock.getStateDefinition().isWaterloggable();
	}

	private static boolean remove(World world, int x, int y, int z) {
		final Data data = getData(world);
		final boolean removed = data.positions.remove(toLong(x, y, z));
		if (removed) {
			data.markDirty();
		}
		return removed;
	}

	private static long toLong(int x, int y, int z) {
		return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFF;
	}

	private static Data getData(World world) {
		Data data = (Data) world.perWorldStorage.loadData(Data.class, NAME);
		if (data == null) {
			data = new Data(NAME);
			world.perWorldStorage.setData(NAME, data);
		}
		return data;
	}

	/**
	 * Minecraft creates this with reflection.
	 */
	public static final class Data extends WorldSavedData {

		private final Set<Long> positions = new HashSet<>();

		private static final String KEY = "positions";

		public Data(String name) {
			super(name);
		}

		@Override
		public void readFromNBT(NBTTagCompound nbt) {
			positions.clear();
			final NBTTagList list = (NBTTagList) nbt.getTag(KEY);
			if (list != null) {
				for (int i = 0; i < list.tagCount(); i++) {
					positions.add(Long.parseLong(list.getStringTagAt(i)));
				}
			}
		}

		@Override
		public void writeToNBT(NBTTagCompound nbt) {
			final NBTTagList list = new NBTTagList();
			positions.forEach(position -> list.appendTag(new NBTTagString(Long.toString(position))));
			nbt.setTag(KEY, list);
		}
	}
}
