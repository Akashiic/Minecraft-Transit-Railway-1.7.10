package org.mtr.mapping.mapper;

import net.minecraft.entity.item.EntityItem;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.Entity;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.tool.DummyClass;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class EntityHelper extends DummyClass {

	/**
	 * Only here because upstream fills it. Passengers are drawn by Minecraft at their real position, see {@code org.mtr.mod.solid}.
	 */
	public static final List<UUID> HIDDEN_PLAYERS = new ArrayList<>();

	public static float getPitch(Entity entity) {
		return entity.data.rotationPitch;
	}

	public static float getYaw(Entity entity) {
		return entity.data.rotationYaw;
	}

	public static void setPitch(Entity entity, float pitch) {
		entity.data.rotationPitch = pitch;
	}

	public static void setYaw(Entity entity, float yaw) {
		entity.data.rotationYaw = yaw;
	}

	public static void spawnItem(ServerWorld serverWorld, BlockPos blockPos, ItemStack itemStack) {
		if (itemStack.data != null) {
			serverWorld.data.spawnEntityInWorld(new EntityItem(serverWorld.data, blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5, itemStack.data));
		}
	}
}
