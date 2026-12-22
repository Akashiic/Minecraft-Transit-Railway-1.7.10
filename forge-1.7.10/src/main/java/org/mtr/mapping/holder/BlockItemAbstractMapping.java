package org.mtr.mapping.holder;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.IIcon;
import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.render.ItemModels;

import java.util.List;

public abstract class BlockItemAbstractMapping extends ItemBlock implements ItemImplementation.MappedItem {

	private Identifier identifier;
	private final CreativeTabs creativeTab;

	public BlockItemAbstractMapping(Block block, ItemSettings itemSettings) {
		super(block.data);
		setMaxStackSize(itemSettings.data.maxCount());
		creativeTab = itemSettings.data.creativeTab();
	}

	/**
	 * Vanilla uses the creative tab of the block, but blocks of this mod don't have one.
	 */
	@SideOnly(Side.CLIENT)
	@Override
	public final CreativeTabs getCreativeTab() {
		return creativeTab;
	}

	@Override
	public final Identifier getIdentifier() {
		return identifier;
	}

	@Override
	public final void setIdentifier(Identifier identifier) {
		this.identifier = identifier;
	}

	public boolean hasGlint2(ItemStack stack) {
		return stack.data != null && stack.data.isItemEnchanted();
	}

	@Override
	public boolean onItemUse(net.minecraft.item.ItemStack itemStack, EntityPlayer player, net.minecraft.world.World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
		return ItemImplementation.place(PlacementData.ofClick(world, player, itemStack, x, y, z, side, hitX, hitY, hitZ), field_150939_a);
	}

	/**
	 * Used by other mods, for example building tools.
	 */
	@Override
	public final boolean placeBlockAt(net.minecraft.item.ItemStack itemStack, EntityPlayer player, net.minecraft.world.World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int metadata) {
		final int oldStackSize = itemStack.stackSize;
		final boolean result = ItemImplementation.placeAt(PlacementData.ofClick(world, player, itemStack, x, y, z, side, hitX, hitY, hitZ), field_150939_a);
		// The caller decreases the stack size
		itemStack.stackSize = oldStackSize;
		return result;
	}

	/**
	 * Whether the block can be placed is checked in {@link #onItemUse}.
	 */
	@SideOnly(Side.CLIENT)
	@Override
	public final boolean func_150936_a(net.minecraft.world.World world, int x, int y, int z, int side, EntityPlayer player, net.minecraft.item.ItemStack itemStack) {
		return true;
	}

	@Override
	public final String getItemStackDisplayName(net.minecraft.item.ItemStack itemStack) {
		return TextData.translate(ItemImplementation.getTranslationKey(this));
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final void addInformation(net.minecraft.item.ItemStack itemStack, EntityPlayer player, List<String> tooltips, boolean advanced) {
		ItemImplementation.addTooltips(this, itemStack, player.worldObj, tooltips, advanced);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final boolean hasEffect(net.minecraft.item.ItemStack itemStack, int pass) {
		return hasGlint2(new ItemStack(itemStack));
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final int getSpriteNumber() {
		return ItemModels.isFlat(this) ? 1 : 0;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final void registerIcons(IIconRegister iconRegister) {
		ItemModels.registerIcons(this, identifier, iconRegister);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final boolean requiresMultipleRenderPasses() {
		return ItemModels.getPassCount(this) > 1;
	}

	@Override
	public final int getRenderPasses(int metadata) {
		return ItemModels.getPassCount(this);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final IIcon getIconFromDamage(int metadata) {
		return ItemModels.getIcon(this, null, 0);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final IIcon getIconIndex(net.minecraft.item.ItemStack itemStack) {
		return ItemModels.getIcon(this, itemStack, 0);
	}

	@Override
	public final IIcon getIcon(net.minecraft.item.ItemStack itemStack, int pass) {
		return ItemModels.getIcon(this, itemStack, pass);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final int getColorFromItemStack(net.minecraft.item.ItemStack itemStack, int pass) {
		return ItemModels.getColor(this, itemStack, pass);
	}
}
