package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.tool.DummyClass;

public final class WorldHelper extends DummyClass {

	public static long getTimeOfDay(ServerWorld serverWorld) {
		return serverWorld.data.getWorldTime();
	}

	public static long getTimeOfDay(World world) {
		return world.data.getWorldTime();
	}
}
