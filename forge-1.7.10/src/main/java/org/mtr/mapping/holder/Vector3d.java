package org.mtr.mapping.holder;

import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import org.mtr.mapping.tool.HolderBase;

public final class Vector3d extends HolderBase<Vec3> {

	private static final Vector3d ZERO = new Vector3d(0, 0, 0);

	/**
	 * The vector is copied because vectors are mutable in this version.
	 */
	public Vector3d(Vec3 data) {
		super(Vec3.createVectorHelper(data.xCoord, data.yCoord, data.zCoord));
	}

	public Vector3d(double x, double y, double z) {
		super(Vec3.createVectorHelper(x, y, z));
	}

	public static Vector3d getZeroMapped() {
		return ZERO;
	}

	public double getXMapped() {
		return data.xCoord;
	}

	public double getYMapped() {
		return data.yCoord;
	}

	public double getZMapped() {
		return data.zCoord;
	}

	public Vector3d add(double x, double y, double z) {
		return new Vector3d(data.xCoord + x, data.yCoord + y, data.zCoord + z);
	}

	public Vector3d add(Vector3d vector) {
		return add(vector.data.xCoord, vector.data.yCoord, vector.data.zCoord);
	}

	public Vector3d subtract(double x, double y, double z) {
		return add(-x, -y, -z);
	}

	public Vector3d subtract(Vector3d vector) {
		return subtract(vector.data.xCoord, vector.data.yCoord, vector.data.zCoord);
	}

	public Vector3d multiply(double value) {
		return new Vector3d(data.xCoord * value, data.yCoord * value, data.zCoord * value);
	}

	public double squaredDistanceTo(Vector3d vector) {
		final double x = vector.data.xCoord - data.xCoord;
		final double y = vector.data.yCoord - data.yCoord;
		final double z = vector.data.zCoord - data.zCoord;
		return x * x + y * y + z * z;
	}

	public double distanceTo(Vector3d vector) {
		return Math.sqrt(squaredDistanceTo(vector));
	}

	public Vector3d rotateX(float angle) {
		final float cos = MathHelper.cos(angle);
		final float sin = MathHelper.sin(angle);
		return new Vector3d(data.xCoord, data.yCoord * cos + data.zCoord * sin, data.zCoord * cos - data.yCoord * sin);
	}

	public Vector3d rotateY(float angle) {
		final float cos = MathHelper.cos(angle);
		final float sin = MathHelper.sin(angle);
		return new Vector3d(data.xCoord * cos + data.zCoord * sin, data.yCoord, data.zCoord * cos - data.xCoord * sin);
	}

	public Vector3d rotateZ(float angle) {
		final float cos = MathHelper.cos(angle);
		final float sin = MathHelper.sin(angle);
		return new Vector3d(data.xCoord * cos + data.yCoord * sin, data.yCoord * cos - data.xCoord * sin, data.zCoord);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Vector3d vector3d && vector3d.data.xCoord == data.xCoord && vector3d.data.yCoord == data.yCoord && vector3d.data.zCoord == data.zCoord;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(data.xCoord) * 961 + Double.hashCode(data.yCoord) * 31 + Double.hashCode(data.zCoord);
	}
}
