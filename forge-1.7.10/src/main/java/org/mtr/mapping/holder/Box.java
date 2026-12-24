package org.mtr.mapping.holder;

import net.minecraft.util.AxisAlignedBB;
import org.mtr.mapping.tool.HolderBase;

public final class Box extends HolderBase<AxisAlignedBB> {

	public Box(AxisAlignedBB data) {
		super(data);
	}

	public Box(double x1, double y1, double z1, double x2, double y2, double z2) {
		this(AxisAlignedBB.getBoundingBox(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2)));
	}

	public double getMinXMapped() {
		return data.minX;
	}

	public double getMinYMapped() {
		return data.minY;
	}

	public double getMinZMapped() {
		return data.minZ;
	}

	public double getMaxXMapped() {
		return data.maxX;
	}

	public double getMaxYMapped() {
		return data.maxY;
	}

	public double getMaxZMapped() {
		return data.maxZ;
	}

	public boolean intersects(Box box) {
		return data.intersectsWith(box.data);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Box box && box.data.minX == data.minX && box.data.minY == data.minY && box.data.minZ == data.minZ && box.data.maxX == data.maxX && box.data.maxY == data.maxY && box.data.maxZ == data.maxZ;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(data.minX + 31 * data.minY + 961 * data.minZ) * 31 + Double.hashCode(data.maxX + 31 * data.maxY + 961 * data.maxZ);
	}
}
