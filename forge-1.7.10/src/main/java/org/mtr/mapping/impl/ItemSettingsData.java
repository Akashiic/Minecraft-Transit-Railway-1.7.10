package org.mtr.mapping.impl;

import net.minecraft.creativetab.CreativeTabs;

import javax.annotation.Nullable;

public record ItemSettingsData(int maxCount, @Nullable CreativeTabs creativeTab) {
}
