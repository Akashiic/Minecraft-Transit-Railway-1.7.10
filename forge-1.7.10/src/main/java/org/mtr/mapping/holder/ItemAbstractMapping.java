package org.mtr.mapping.holder;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.impl.PlacementData;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.render.ItemModels;

import javax.annotation.Nonnull;
import java.util.List;

public abstract class ItemAbstractMapping extends net.minecraft.item.Item implements ItemImplementation.MappedItem {

	private Identifier identifier;

	public ItemAbstractMapping(ItemSettings itemSettings) {
		setMaxStackSize(itemSettings.data.maxCount());
		setCreativeTab(itemSettings.data.creativeTab());
	}

	@Override
	public final Identifier getIdentifier() {
		return identifier;
	}

	@Override
	public final void setIdentifier(Identifier identifier) {
		this.identifier = identifier;
		setUnlocalizedName(identifier.data.toString().replace(':', '.'));
	}

	@Nonnull
	public ActionResult useOnBlock2(ItemUsageContext context) {
		return ActionResult.PASS;
	}

	public boolean hasGlint2(ItemStack stack) {
		return stack.data != null && stack.data.isItemEnchanted();
	}

	@Override
	public final boolean onItemUse(net.minecraft.item.ItemStack itemStack, EntityPlayer player, net.minecraft.world.World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
		// Adventure mode. canPlayerEdit lets almost every item through in this version.
		if (!player.capabilities.allowEdit) {
			return false;
		}
		return useOnBlock2(new ItemUsageContext(PlacementData.ofClick(world, player, itemStack, x, y, z, side, hitX, hitY, hitZ))).isAccepted();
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
	public final boolean isFull3D() {
		return ItemModels.isHandheld(this);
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
