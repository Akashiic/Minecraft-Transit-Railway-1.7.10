package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.util.UUID;

public final class ClientWorld extends HolderBase<WorldClient> {

	public ClientWorld(WorldClient data) {
		super(data);
	}

	@Nullable
	public BlockEntity getBlockEntity(BlockPos pos) {
		final TileEntity tileEntity = data.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
		return tileEntity == null ? null : new BlockEntity(tileEntity);
	}

	public BlockState getBlockState(BlockPos pos) {
		return new BlockState(WorldUtilities.getState(data, pos.data));
	}

	public int getLightLevel(LightType type, BlockPos pos) {
		return data.getSavedLightValue(type.data, pos.getX(), pos.getY(), pos.getZ());
	}

	@Nullable
	public PlayerEntity getPlayerByUuid(UUID uuid) {
		final EntityPlayer player = WorldUtilities.getPlayer(data, uuid);
		return player == null ? null : new PlayerEntity(player);
	}

	public void playSoundAtBlockCenter(BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch, boolean useDistance) {
		if (SoundManager.canPlay(Minecraft.getMinecraft().getSoundHandler(), sound.data)) {
			data.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound.data.toString(), volume, pitch, useDistance);
		}
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof ClientWorld clientWorld && data == clientWorld.data;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(data);
	}
}
