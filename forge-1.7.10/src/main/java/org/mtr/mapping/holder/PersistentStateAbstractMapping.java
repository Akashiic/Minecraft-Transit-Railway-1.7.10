package org.mtr.mapping.holder;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSavedData;

public abstract class PersistentStateAbstractMapping extends WorldSavedData {

	public PersistentStateAbstractMapping(String key) {
		super(key);
	}

	public void markDirty2() {
		super.markDirty();
	}

	public abstract CompoundTag writeNbt2(CompoundTag compoundTag);

	@Override
	public final void writeToNBT(NBTTagCompound nbt) {
		writeNbt2(new CompoundTag(nbt));
	}
}
