package org.mtr.mapping.holder;

public enum BlockRenderType {
	INVISIBLE, ENTITYBLOCK_ANIMATED, MODEL;

	public final BlockRenderType data = this;

	public static BlockRenderType getInvisibleMapped() {
		return INVISIBLE;
	}

	public static BlockRenderType getEntityblockAnimatedMapped() {
		return ENTITYBLOCK_ANIMATED;
	}

	public static BlockRenderType getModelMapped() {
		return MODEL;
	}
}
