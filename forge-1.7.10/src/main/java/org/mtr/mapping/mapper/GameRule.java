package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.MinecraftServer;

public enum GameRule {
	DO_DAYLIGHT_CYCLE("doDaylightCycle");

	private final String name;

	GameRule(String name) {
		this.name = name;
	}

	public boolean getBooleanGameRule(MinecraftServer minecraftServer) {
		return minecraftServer.getOverworld().data.getGameRules().getGameRuleBooleanValue(name);
	}
}
