package org.mtr.mapping.holder;

public enum SoundCategory {
	MASTER, MUSIC, RECORDS, WEATHER, BLOCKS, HOSTILE, NEUTRAL, PLAYERS, AMBIENT, VOICE;

	public final SoundCategory data = this;

	public static SoundCategory getMasterMapped() {
		return MASTER;
	}

	public static SoundCategory getBlocksMapped() {
		return BLOCKS;
	}
}
