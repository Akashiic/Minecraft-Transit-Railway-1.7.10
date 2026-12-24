package org.mtr.mapping.holder;

import org.mtr.mapping.impl.BlockSettingsData;
import org.mtr.mapping.tool.HolderBase;

public final class BlockSettings extends HolderBase<BlockSettingsData> {

	public BlockSettings(BlockSettingsData data) {
		super(data);
	}

	public BlockSettings strength(float strength) {
		return new BlockSettings(new BlockSettingsData(data.material(), strength, data.opaque(), data.luminanceFunction()));
	}

	public BlockSettings nonOpaque() {
		return new BlockSettings(new BlockSettingsData(data.material(), data.strength(), false, data.luminanceFunction()));
	}
}
