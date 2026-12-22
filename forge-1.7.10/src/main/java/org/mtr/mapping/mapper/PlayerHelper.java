package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.Item;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.PlayerInventory;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.util.function.Predicate;

public final class PlayerHelper extends DummyClass {

	@Nullable
	public static PlayerInventory getPlayerInventory(@Nullable PlayerEntity playerEntity) {
		return playerEntity == null ? null : new PlayerInventory(playerEntity.data.inventory);
	}

	public static boolean isHolding(@Nullable PlayerEntity playerEntity, Predicate<Item> predicate) {
		return playerEntity != null && predicate.test(new ItemStack(playerEntity.data.getHeldItem()).getItem());
	}
}
