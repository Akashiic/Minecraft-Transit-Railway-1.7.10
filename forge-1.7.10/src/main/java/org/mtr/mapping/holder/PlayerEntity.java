package org.mtr.mapping.holder;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayer;
import org.mtr.mapping.impl.PlayerUtilities;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.impl.PlayerIdentity;
import org.mtr.mapping.tool.HolderBase;

import java.util.UUID;

public final class PlayerEntity extends HolderBase<EntityPlayer> {

	public PlayerEntity(EntityPlayer data) {
		super(data);
	}

	public static PlayerEntity cast(HolderBase<?> holder) {
		return new PlayerEntity((EntityPlayer) holder.data);
	}

	public static boolean isInstance(HolderBase<?> holder) {
		return holder.data instanceof EntityPlayer;
	}

	public BlockPos getBlockPos() {
		return new BlockPos(WorldUtilities.getBlockPosition(data));
	}

	public GameProfile getGameProfile() {
		return data.getGameProfile();
	}

	public ItemStack getMainHandStack() {
		return new ItemStack(data.getHeldItem());
	}

	public UUID getUuid() {
		return PlayerIdentity.getUuid(data);
	}

	public boolean isCreative() {
		return data.capabilities.isCreativeMode;
	}

	public boolean isHolding(Item item) {
		return PlayerUtilities.isHolding(data, item);
	}

	public boolean isSneaking() {
		return data.isSneaking();
	}

	public void sendMessage(Text message, boolean actionBar) {
		PlayerUtilities.sendMessage(data, message, actionBar);
	}
}
