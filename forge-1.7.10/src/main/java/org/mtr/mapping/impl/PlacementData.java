package org.mtr.mapping.impl;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.ItemPlacementContext;

import javax.annotation.Nullable;

/**
 * Describes a click on a block with an item.
 *
 * @param position         the clicked position or the position to place a block at
 * @param hitPosition      where the block was clicked, in world coordinates
 * @param replacingClicked whether the block is placed into the clicked position
 */
public record PlacementData(World world, @Nullable EntityPlayer player, @Nullable ItemStack itemStack, IntPosition position, Direction side, Vec3 hitPosition, boolean replacingClicked) {

	public static PlacementData ofClick(World world, @Nullable EntityPlayer player, @Nullable ItemStack itemStack, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
		return new PlacementData(world, player, itemStack, new IntPosition(x, y, z), Direction.fromSide(side), Vec3.createVectorHelper(x + hitX, y + hitY, z + hitZ), false);
	}

	/**
	 * Finds the position to place a block at: the clicked position if that block can be replaced or the one next to it otherwise.
	 */
	public PlacementData forPlacement() {
		final PlacementData placementData = new PlacementData(world, player, itemStack, position, side, hitPosition, true);
		return placementData.canReplaceCurrentBlock() ? placementData : new PlacementData(world, player, itemStack, position.add(side.getOffsetX(), side.getOffsetY(), side.getOffsetZ()), side, hitPosition, false);
	}

	public boolean canReplaceCurrentBlock() {
		return new BlockState(WorldUtilities.getState(world, position)).canReplace(new ItemPlacementContext(this));
	}

	public float getPlayerYaw() {
		return player == null ? 0 : player.rotationYaw;
	}

	public Direction getPlayerFacing() {
		return Direction.fromRotation(getPlayerYaw());
	}
}
