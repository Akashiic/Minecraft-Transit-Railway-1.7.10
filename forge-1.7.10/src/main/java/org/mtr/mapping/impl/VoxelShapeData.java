package org.mtr.mapping.impl;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.mtr.mapping.holder.Axis;
import org.mtr.mapping.holder.Direction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A shape made of cuboids, relative to the block position.
 */
public final class VoxelShapeData {

	private final double[][] boxes;

	public static final VoxelShapeData EMPTY = new VoxelShapeData(new double[0][]);
	public static final VoxelShapeData FULL_CUBE = new VoxelShapeData(new double[][]{{0, 0, 0, 1, 1, 1}});

	private VoxelShapeData(double[][] boxes) {
		this.boxes = boxes;
	}

	public static VoxelShapeData cuboid(double x1, double y1, double z1, double x2, double y2, double z2) {
		return x1 >= x2 || y1 >= y2 || z1 >= z2 ? EMPTY : new VoxelShapeData(new double[][]{{x1, y1, z1, x2, y2, z2}});
	}

	public VoxelShapeData union(VoxelShapeData voxelShapeData) {
		if (isEmpty()) {
			return voxelShapeData;
		} else if (voxelShapeData.isEmpty()) {
			return this;
		} else {
			final double[][] newBoxes = new double[boxes.length + voxelShapeData.boxes.length][];
			System.arraycopy(boxes, 0, newBoxes, 0, boxes.length);
			System.arraycopy(voxelShapeData.boxes, 0, newBoxes, boxes.length, voxelShapeData.boxes.length);
			return new VoxelShapeData(newBoxes);
		}
	}

	public VoxelShapeData intersect(VoxelShapeData voxelShapeData) {
		VoxelShapeData result = EMPTY;
		for (final double[] box1 : boxes) {
			for (final double[] box2 : voxelShapeData.boxes) {
				result = result.union(cuboid(
						Math.max(box1[0], box2[0]), Math.max(box1[1], box2[1]), Math.max(box1[2], box2[2]),
						Math.min(box1[3], box2[3]), Math.min(box1[4], box2[4]), Math.min(box1[5], box2[5])
				));
			}
		}
		return result;
	}

	public boolean isEmpty() {
		return boxes.length == 0;
	}

	public boolean isFullCube() {
		for (final double[] box : boxes) {
			if (box[0] <= 0 && box[1] <= 0 && box[2] <= 0 && box[3] >= 1 && box[4] >= 1 && box[5] >= 1) {
				return true;
			}
		}
		return false;
	}

	/**
	 * @return whether a single box covers the whole side of the block
	 */
	public boolean coversSide(Direction direction) {
		final int axis = direction.getAxis() == Axis.X ? 0 : direction.getAxis() == Axis.Y ? 1 : 2;
		final boolean isPositive = direction.getOffsetX() + direction.getOffsetY() + direction.getOffsetZ() > 0;
		for (final double[] box : boxes) {
			boolean covers = isPositive ? box[axis + 3] >= 1 : box[axis] <= 0;
			for (int i = 0; i < 3; i++) {
				if (i != axis) {
					covers &= box[i] <= 0 && box[i + 3] >= 1;
				}
			}
			if (covers) {
				return true;
			}
		}
		return false;
	}

	/**
	 * @return the smallest box around the whole shape in world coordinates or {@code null} if the shape is empty
	 */
	@Nullable
	public AxisAlignedBB getBounds(int x, int y, int z) {
		if (isEmpty()) {
			return null;
		} else {
			final double[] bounds = boxes[0].clone();
			for (final double[] box : boxes) {
				for (int i = 0; i < 3; i++) {
					bounds[i] = Math.min(bounds[i], box[i]);
					bounds[i + 3] = Math.max(bounds[i + 3], box[i + 3]);
				}
			}
			return toBox(bounds, x, y, z);
		}
	}

	/**
	 * @return all boxes in world coordinates
	 */
	public List<AxisAlignedBB> getBoxes(int x, int y, int z) {
		final List<AxisAlignedBB> result = new ArrayList<>(boxes.length);
		for (final double[] box : boxes) {
			result.add(toBox(box, x, y, z));
		}
		return result;
	}

	@Nullable
	public MovingObjectPosition rayTrace(int x, int y, int z, Vec3 start, Vec3 end) {
		MovingObjectPosition closestResult = null;
		double closestDistance = Double.MAX_VALUE;
		for (final double[] box : boxes) {
			final MovingObjectPosition result = toBox(box, x, y, z).calculateIntercept(start, end);
			if (result != null) {
				final double distance = result.hitVec.squareDistanceTo(start);
				if (distance < closestDistance) {
					closestDistance = distance;
					closestResult = new MovingObjectPosition(x, y, z, result.sideHit, result.hitVec);
				}
			}
		}
		return closestResult;
	}

	private static AxisAlignedBB toBox(double[] box, int x, int y, int z) {
		return AxisAlignedBB.getBoundingBox(x + box[0], y + box[1], z + box[2], x + box[3], y + box[4], z + box[5]);
	}
}
