package org.mtr.mapping.mapper;

import net.minecraft.block.material.Material;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.TooltipContext;
import org.mtr.mapping.impl.BlockSettingsData;
import org.mtr.mapping.tool.DummyInterface;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.ToIntFunction;

public interface BlockHelper extends DummyInterface {

	default void addBlockProperties(List<HolderBase<?>> properties) {
	}

	default void addTooltips(ItemStack stack, @Nullable BlockView world, List<MutableText> tooltip, TooltipContext options) {
	}

	/**
	 * @param blockPiston whether the block cannot be pushed by pistons
	 */
	static BlockSettings createBlockSettings(boolean blockPiston, boolean forceSolid) {
		return createBlockSettings(blockPiston, forceSolid, blockState -> 0);
	}

	static BlockSettings createBlockSettings(boolean blockPiston, boolean forceSolid, ToIntFunction<BlockState> luminanceFunction) {
		return new BlockSettings(new BlockSettingsData(blockPiston ? Material.anvil : Material.iron, 0, true, luminanceFunction));
	}
}
