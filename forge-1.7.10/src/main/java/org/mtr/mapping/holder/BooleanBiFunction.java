package org.mtr.mapping.holder;

import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.tool.HolderBase;

import java.util.function.BinaryOperator;

public final class BooleanBiFunction extends HolderBase<BinaryOperator<VoxelShapeData>> {

	private static final BooleanBiFunction AND = new BooleanBiFunction(VoxelShapeData::intersect);
	private static final BooleanBiFunction OR = new BooleanBiFunction(VoxelShapeData::union);

	public BooleanBiFunction(BinaryOperator<VoxelShapeData> data) {
		super(data);
	}

	public static BooleanBiFunction getAndMapped() {
		return AND;
	}

	public static BooleanBiFunction getOrMapped() {
		return OR;
	}
}
