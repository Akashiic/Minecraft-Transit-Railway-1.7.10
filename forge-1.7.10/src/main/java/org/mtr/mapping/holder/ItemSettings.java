package org.mtr.mapping.holder;

import org.mtr.mapping.impl.ItemSettingsData;
import org.mtr.mapping.tool.HolderBase;

public final class ItemSettings extends HolderBase<ItemSettingsData> {

	public ItemSettings() {
		this(new ItemSettingsData(64, null));
	}

	public ItemSettings(ItemSettingsData data) {
		super(data);
	}

	public ItemSettings maxCount(int maxCount) {
		return new ItemSettings(new ItemSettingsData(maxCount, data.creativeTab()));
	}
}
