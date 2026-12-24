package org.mtr.mapping.holder;

import org.mtr.mapping.impl.StateProperties;
import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.tool.HolderBase;

public final class BooleanProperty extends HolderBase<StateProperty<Boolean>> {

	public BooleanProperty(StateProperty<Boolean> data) {
		super(data);
	}

	public static BooleanProperty of(String name) {
		return new BooleanProperty(StateProperties.ofBoolean(name));
	}
}
