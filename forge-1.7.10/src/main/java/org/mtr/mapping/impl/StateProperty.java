package org.mtr.mapping.impl;

import java.util.List;
import java.util.function.Function;

/**
 * A block state property.
 *
 * @param name         the name used in block state definition files
 * @param values       all possible values; the first one is the default value
 * @param nameFunction converts a value to its name in block state definition files
 */
public record StateProperty<T extends Comparable<T>>(String name, List<T> values, Function<T, String> nameFunction) {

	public String getName(Object value) {
		@SuppressWarnings("unchecked") final T newValue = (T) value;
		return nameFunction.apply(newValue);
	}

	@Override
	public boolean equals(Object object) {
		return this == object;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(this);
	}

	@Override
	public String toString() {
		return name;
	}
}
