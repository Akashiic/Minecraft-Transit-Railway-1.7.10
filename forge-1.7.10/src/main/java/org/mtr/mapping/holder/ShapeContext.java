package org.mtr.mapping.holder;

import net.minecraft.entity.Entity;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;

public final class ShapeContext extends HolderBase<Entity> {

	private static final ShapeContext ABSENT = new ShapeContext(null);

	public ShapeContext(@Nullable Entity data) {
		super(data);
	}

	public static ShapeContext absent() {
		return ABSENT;
	}
}
