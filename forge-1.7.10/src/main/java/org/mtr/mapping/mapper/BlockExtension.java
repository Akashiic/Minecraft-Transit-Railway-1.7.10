package org.mtr.mapping.mapper;

import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.WorldServer;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockAbstractMapping;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mapping.holder.Fluid;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.tool.HolderBase;

import java.util.List;

public class BlockExtension extends BlockAbstractMapping implements BlockHelper {

	public BlockExtension(BlockSettings blockSettings) {
		super(blockSettings);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
	}

	public static void scheduleBlockTick(World world, BlockPos pos, Block block, int ticks) {
		world.data.scheduleBlockUpdate(pos.getX(), pos.getY(), pos.getZ(), world.data.getBlock(pos.getX(), pos.getY(), pos.getZ()), ticks);
	}

	public static boolean hasScheduledBlockTick(World world, BlockPos pos, Block block) {
		return world.data instanceof WorldServer worldServer && worldServer.pendingTickListEntriesHashSet.contains(new NextTickListEntry(pos.getX(), pos.getY(), pos.getZ(), block.data));
	}

	/**
	 * Does nothing because blocks cannot contain water in this version.
	 */
	public static void scheduleFluidTick(World world, BlockPos pos, Fluid fluid, int ticks) {
	}
}
