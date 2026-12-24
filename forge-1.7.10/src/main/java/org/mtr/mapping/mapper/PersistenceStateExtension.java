package org.mtr.mapping.mapper;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.MapStorage;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.holder.PersistentStateAbstractMapping;
import org.mtr.mapping.holder.ServerWorld;

import java.util.function.Supplier;

public abstract class PersistenceStateExtension extends PersistentStateAbstractMapping {

	public PersistenceStateExtension(String key) {
		super(key);
	}

	public abstract void readNbt(CompoundTag compoundTag);

	@Override
	public final void readFromNBT(NBTTagCompound nbt) {
		readNbt(new CompoundTag(nbt));
	}

	/**
	 * @return the data saved with the dimension; new data if there is none
	 */
	public static PersistenceStateExtension register(ServerWorld serverWorld, Supplier<PersistenceStateExtension> supplier, String modId) {
		final PersistenceStateExtension newData = supplier.get();
		final MapStorage mapStorage = serverWorld.data.perWorldStorage;
		// The storage can only create objects of classes with a specific constructor, so the raw data is loaded first
		final net.minecraft.world.WorldSavedData existingData = mapStorage.loadData(RawData.class, newData.mapName);
		if (existingData instanceof PersistenceStateExtension persistenceStateExtension) {
			return persistenceStateExtension;
		} else {
			if (existingData instanceof RawData rawData) {
				newData.readFromNBT(rawData.nbt);
			}
			mapStorage.setData(newData.mapName, newData);
			return newData;
		}
	}

	/**
	 * Only public because Minecraft creates it with reflection.
	 */
	public static final class RawData extends net.minecraft.world.WorldSavedData {

		private NBTTagCompound nbt = new NBTTagCompound();

		public RawData(String key) {
			super(key);
		}

		@Override
		public void readFromNBT(NBTTagCompound nbt) {
			this.nbt = nbt;
		}

		@Override
		public void writeToNBT(NBTTagCompound nbt) {
		}
	}
}
