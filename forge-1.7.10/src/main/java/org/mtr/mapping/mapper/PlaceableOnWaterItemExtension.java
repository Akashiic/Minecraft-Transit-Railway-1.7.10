package org.mtr.mapping.mapper;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.ItemSettings;
import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.impl.PlacementData;

/**
 * An item for a block that is placed on top of the water surface, similar to a lily pad.
 */
public class PlaceableOnWaterItemExtension extends BlockItemExtension implements ItemHelper {

	public PlaceableOnWaterItemExtension(Block block, ItemSettings itemSettings) {
		super(block, itemSettings);
	}

	@Override
	public final boolean onItemUse(ItemStack itemStack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
		return false;
	}

	@Override
	public final ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
		final MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
		if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
			// In newer versions, the position above the clicked one is treated as the clicked position
			final PlacementData click = PlacementData.ofClick(world, player, itemStack, hit.blockX, hit.blockY + 1, hit.blockZ, hit.sideHit, 0.5F, 0, 0.5F);
			final int oldStackSize = itemStack.stackSize;
			if (ItemImplementation.place(click, field_150939_a) && player.capabilities.isCreativeMode) {
				itemStack.stackSize = oldStackSize;
			}
		}
		return itemStack;
	}
}
