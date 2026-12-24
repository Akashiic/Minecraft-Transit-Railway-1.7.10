package org.mtr.mapping.holder;

import org.mtr.mapping.impl.IntPosition;
import org.mtr.mapping.tool.HolderBase;

public class Vector3i extends HolderBase<IntPosition> {

	public Vector3i(IntPosition data) {
		super(data);
	}

	public Vector3i(int x, int y, int z) {
		this(new IntPosition(x, y, z));
	}

	public int getX() {
		return data.x();
	}

	public int getY() {
		return data.y();
	}

	public int getZ() {
		return data.z();
	}

	public int getManhattanDistance(Vector3i vector) {
		return Math.abs(getX() - vector.getX()) + Math.abs(getY() - vector.getY()) + Math.abs(getZ() - vector.getZ());
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Vector3i vector3i && data.equals(vector3i.data);
	}

	@Override
	public int hashCode() {
		return data.hashCode();
	}

	@Override
	public String toString() {
		return data.toString();
	}
}
