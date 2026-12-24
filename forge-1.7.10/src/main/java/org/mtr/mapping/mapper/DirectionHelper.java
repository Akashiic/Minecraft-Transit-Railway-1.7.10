package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.DirectionProperty;
import org.mtr.mapping.impl.StateProperties;

public interface DirectionHelper {

	DirectionProperty FACING = new DirectionProperty(StateProperties.HORIZONTAL_FACING);
	DirectionProperty FACING_NORMAL = new DirectionProperty(StateProperties.FACING);
}
