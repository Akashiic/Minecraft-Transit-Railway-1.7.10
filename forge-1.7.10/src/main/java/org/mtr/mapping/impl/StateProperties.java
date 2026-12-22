package org.mtr.mapping.impl;

import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.SlabType;
import org.mtr.mapping.holder.StringIdentifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Creates block state properties. The value order matters: just like in newer versions, the first value is the default one.
 */
public final class StateProperties {

	public static final StateProperty<Direction> HORIZONTAL_FACING = ofDirection("facing", Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
	public static final StateProperty<Direction> FACING = ofDirection("facing", Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN);
	public static final StateProperty<SlabType> TYPE = ofEnum("type", SlabType.class, value -> true);
	public static final StateProperty<Boolean> WATERLOGGED = ofBoolean("waterlogged");

	private StateProperties() {
	}

	public static StateProperty<Boolean> ofBoolean(String name) {
		return new StateProperty<>(name, List.of(true, false), String::valueOf);
	}

	public static StateProperty<Integer> ofInteger(String name, int min, int max) {
		final List<Integer> values = new ArrayList<>();
		for (int i = min; i <= max; i++) {
			values.add(i);
		}
		return new StateProperty<>(name, List.copyOf(values), String::valueOf);
	}

	public static <T extends Enum<T>> StateProperty<T> ofEnum(String name, Class<T> enumClass, Predicate<T> filter) {
		return new StateProperty<>(name, Arrays.stream(enumClass.getEnumConstants()).filter(filter).toList(), value -> value instanceof StringIdentifiable stringIdentifiable ? stringIdentifiable.asString2() : value.name().toLowerCase(Locale.ENGLISH));
	}

	private static StateProperty<Direction> ofDirection(String name, Direction... directions) {
		return new StateProperty<>(name, List.of(directions), direction -> direction.name().toLowerCase(Locale.ENGLISH));
	}
}
