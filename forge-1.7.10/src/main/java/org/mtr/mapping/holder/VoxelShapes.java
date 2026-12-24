package org.mtr.mapping.holder;

import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.tool.HolderBase;

public final class VoxelShapes extends HolderBase<Object> {

	private static final VoxelShape EMPTY = new VoxelShape(VoxelShapeData.EMPTY);
	private static final VoxelShape FULL_CUBE = new VoxelShape(VoxelShapeData.FULL_CUBE);

	private VoxelShapes(Object data) {
		super(data);
	}

	public static VoxelShape empty() {
		return EMPTY;
	}

	public static VoxelShape fullCube() {
		return FULL_CUBE;
	}

	public static VoxelShape union(VoxelShape shape1, VoxelShape shape2) {
		return new VoxelShape(shape1.data.union(shape2.data));
	}

	public static VoxelShape combine(VoxelShape shape1, VoxelShape shape2, BooleanBiFunction function) {
		return new VoxelShape(function.data.apply(shape1.data, shape2.data));
	}
}
