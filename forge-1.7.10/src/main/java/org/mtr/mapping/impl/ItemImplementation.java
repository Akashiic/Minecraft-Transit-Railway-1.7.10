package org.mtr.mapping.impl;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.LivingEntity;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.ShapeContext;
import org.mtr.mapping.holder.TooltipContext;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.mapper.ItemHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Code shared by items and block items.
 */
public final class ItemImplementation {

	/**
	 * Same as newer versions: update the neighbors, send the change to clients and render it immediately.
	 */
	private static final int PLACEMENT_FLAGS = 11;

	private ItemImplementation() {
	}

	/**
	 * Implemented by all items of the mod.
	 */
	public interface MappedItem {

		Identifier getIdentifier();

		void setIdentifier(Identifier identifier);
	}

	public static String getTranslationKey(@Nullable Item item) {
		if (item == null) {
			return "";
		} else if (item instanceof ItemBlock itemBlock && itemBlock.field_150939_a instanceof BlockExtension) {
			return new Block(itemBlock.field_150939_a).getTranslationKey();
		} else if (item instanceof MappedItem mappedItem && mappedItem.getIdentifier() != null) {
			return String.format("item.%s.%s", mappedItem.getIdentifier().getNamespace(), mappedItem.getIdentifier().getPath());
		} else {
			return item.getUnlocalizedName() + ".name";
		}
	}

	@SideOnly(Side.CLIENT)
	public static void addTooltips(Item item, ItemStack itemStack, net.minecraft.world.World world, List<String> tooltips, boolean advanced) {
		final List<MutableText> newTooltips = new ArrayList<>();
		if (item instanceof ItemHelper itemHelper) {
			itemHelper.addTooltips(new org.mtr.mapping.holder.ItemStack(itemStack), new World(world), newTooltips, new TooltipContext(advanced));
		}
		if (item instanceof ItemBlock itemBlock && itemBlock.field_150939_a instanceof BlockHelper blockHelper) {
			blockHelper.addTooltips(new org.mtr.mapping.holder.ItemStack(itemStack), new BlockView(world), newTooltips, new TooltipContext(advanced));
		}
		newTooltips.forEach(tooltip -> tooltips.add(tooltip.data.getFormattedString()));
	}

	/**
	 * Places a block the way newer versions do it, so that the block can choose its state depending on the player and the surroundings.
	 *
	 * @param click the click on an existing block
	 */
	public static boolean place(PlacementData click, net.minecraft.block.Block block) {
		return placeAt(click.forPlacement(), block);
	}

	public static boolean placeAt(PlacementData placementData, net.minecraft.block.Block block) {
		final net.minecraft.world.World world = placementData.world();
		final IntPosition position = placementData.position();
		final ItemStack itemStack = placementData.itemStack();

		if (itemStack == null || itemStack.stackSize == 0 || placementData.player() == null || position.y() < 0 || position.y() >= world.getHeight() || !(block instanceof BlockExtension blockExtension)) {
			return false;
		}
		if (!placementData.player().canPlayerEdit(position.x(), position.y(), position.z(), placementData.side().ordinal(), itemStack) || !placementData.canReplaceCurrentBlock()) {
			return false;
		}

		final BlockState state = blockExtension.getPlacementState2(new ItemPlacementContext(placementData));
		if (state == null || !isUnobstructed(world, position, blockExtension, state)) {
			return false;
		}

		if (WorldUtilities.setState(world, position, state.data, PLACEMENT_FLAGS)) {
			final StateData placedState = WorldUtilities.getState(world, position);
			if (placedState.block == block) {
				blockExtension.onPlaced2(new World(world), new BlockPos(position), new BlockState(placedState), new LivingEntity(placementData.player()), new org.mtr.mapping.holder.ItemStack(itemStack));
			}
			world.playSoundEffect(position.x() + 0.5, position.y() + 0.5, position.z() + 0.5, block.stepSound.func_150496_b(), (block.stepSound.getVolume() + 1) / 2, block.stepSound.getPitch() * 0.8F);
			itemStack.stackSize--;
			return true;
		} else {
			return false;
		}
	}

	private static boolean isUnobstructed(net.minecraft.world.World world, IntPosition position, BlockExtension block, BlockState state) {
		return block.getCollisionShape2(state, new BlockView(world), new BlockPos(position), ShapeContext.absent()).data.getBoxes(position.x(), position.y(), position.z()).stream().allMatch(world::checkNoEntityCollision);
	}
}
