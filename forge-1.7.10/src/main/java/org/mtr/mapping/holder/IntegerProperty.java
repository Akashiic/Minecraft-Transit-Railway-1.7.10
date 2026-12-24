package org.mtr.mapping.holder;

import org.mtr.mapping.impl.StateProperties;
import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.tool.HolderBase;

public final class IntegerProperty extends HolderBase<StateProperty<Integer>> {

	public IntegerProperty(StateProperty<Integer> data) {
		super(data);
	}

	public static IntegerProperty of(String name, int min, int max) {
		return new IntegerProperty(StateProperties.ofInteger(name, min, max));
	}
}
