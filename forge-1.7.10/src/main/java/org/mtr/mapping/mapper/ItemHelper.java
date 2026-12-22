package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.TooltipContext;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.tool.DummyInterface;

import javax.annotation.Nullable;
import java.util.List;

public interface ItemHelper extends DummyInterface {

	default void addTooltips(ItemStack stack, @Nullable World world, List<MutableText> tooltip, TooltipContext options) {
	}
}
