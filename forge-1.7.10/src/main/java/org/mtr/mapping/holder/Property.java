package org.mtr.mapping.holder;

import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.tool.HolderBase;

import java.util.Collection;

public class Property<T extends Comparable<T>> extends HolderBase<StateProperty<T>> {

	public Property(StateProperty<T> data) {
		super(data);
	}

	public String getName() {
		return data.name();
	}

	public Collection<T> getValues() {
		return data.values();
	}
}
