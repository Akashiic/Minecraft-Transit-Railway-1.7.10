package org.mtr.mapping.holder;

import org.mtr.mapping.impl.StateProperties;
import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.tool.HolderBase;

import java.util.function.Predicate;

public final class EnumProperty<T extends Enum<T> & StringIdentifiable> extends HolderBase<StateProperty<T>> {

	public EnumProperty(StateProperty<T> data) {
		super(data);
	}

	public static <T extends Enum<T> & StringIdentifiable> EnumProperty<T> of(String name, Class<T> enumClass) {
		return of(name, enumClass, value -> true);
	}

	public static <T extends Enum<T> & StringIdentifiable> EnumProperty<T> of(String name, Class<T> enumClass, Predicate<T> filter) {
		return new EnumProperty<>(StateProperties.ofEnum(name, enumClass, filter));
	}
}
