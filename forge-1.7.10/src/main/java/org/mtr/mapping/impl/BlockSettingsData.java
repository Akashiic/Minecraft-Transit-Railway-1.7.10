package org.mtr.mapping.impl;

import net.minecraft.block.material.Material;
import org.mtr.mapping.holder.BlockState;

import java.util.function.ToIntFunction;

public record BlockSettingsData(Material material, float strength, boolean opaque, ToIntFunction<BlockState> luminanceFunction) {
}
