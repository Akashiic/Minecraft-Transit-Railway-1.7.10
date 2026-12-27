package org.mtr.mapping.holder;

import net.minecraft.nbt.NBTTagCompound;
import org.mtr.mapping.impl.NbtLimits;
import org.mtr.mapping.tool.HolderBase;

import java.util.List;

public final class CompoundTag extends HolderBase<NBTTagCompound> {

	public CompoundTag() {
		this(new NBTTagCompound());
	}

	public CompoundTag(NBTTagCompound data) {
		super(data);
	}

	public boolean contains(String key) {
		return data.hasKey(key);
	}

	public void remove(String key) {
		data.removeTag(key);
	}

	public boolean getBoolean(String key) {
		return data.getBoolean(key);
	}

	public void putBoolean(String key, boolean value) {
		data.setBoolean(key, value);
	}

	public int getInt(String key) {
		return data.getInteger(key);
	}

	public void putInt(String key, int value) {
		data.setInteger(key, value);
	}

	public long getLong(String key) {
		return data.getLong(key);
	}

	public void putLong(String key, long value) {
		data.setLong(key, value);
	}

	public float getFloat(String key) {
		return data.getFloat(key);
	}

	public void putFloat(String key, float value) {
		data.setFloat(key, value);
	}

	public double getDouble(String key) {
		return data.getDouble(key);
	}

	public void putDouble(String key, double value) {
		data.setDouble(key, value);
	}

	public String getString(String key) {
		return data.getString(key);
	}

	public void putString(String key, String value) {
		data.setString(key, NbtLimits.limitString(value));
	}

	public int[] getIntArray(String key) {
		return data.getIntArray(key);
	}

	public void putIntArray(String key, int[] value) {
		data.setIntArray(key, value);
	}

	public void putIntArray(String key, List<Integer> value) {
		putIntArray(key, value.stream().mapToInt(Integer::intValue).toArray());
	}

	/**
	 * There are no long arrays in this version, so every number is stored as two integers.
	 */
	public long[] getLongArray(String key) {
		final int[] intArray = data.getIntArray(key);
		final long[] longArray = new long[intArray.length / 2];
		for (int i = 0; i < longArray.length; i++) {
			longArray[i] = (long) intArray[i * 2] << 32 | intArray[i * 2 + 1] & 0xFFFFFFFFL;
		}
		return longArray;
	}

	public void putLongArray(String key, long[] value) {
		final int[] intArray = new int[value.length * 2];
		for (int i = 0; i < value.length; i++) {
			intArray[i * 2] = (int) (value[i] >> 32);
			intArray[i * 2 + 1] = (int) value[i];
		}
		data.setIntArray(key, intArray);
	}

	public void putLongArray(String key, List<Long> value) {
		putLongArray(key, value.stream().mapToLong(Long::longValue).toArray());
	}
}
