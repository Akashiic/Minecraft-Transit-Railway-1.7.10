package org.mtr.mapping.mapper;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.mtr.mapping.holder.Hand;
import org.mtr.mapping.holder.ItemAbstractMapping;
import org.mtr.mapping.holder.ItemSettings;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.World;

public class ItemExtension extends ItemAbstractMapping implements ItemHelper {

	public ItemExtension(ItemSettings itemSettings) {
		super(itemSettings);
	}

	@Override
	public final ItemStack onItemRightClick(ItemStack itemStack, net.minecraft.world.World world, EntityPlayer player) {
		useWithoutResult(new World(world), new PlayerEntity(player), Hand.MAIN_HAND);
		return itemStack;
	}

	public void useWithoutResult(World world, PlayerEntity user, Hand hand) {
	}
}
