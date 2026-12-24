package org.mtr.mapping.impl;

import cpw.mods.fml.common.Loader;

/**
 * A block ID and its metadata in one number, used for items that remember a block. IDs that fit in 12 bits are stored like vanilla does. Mods such as EndlessIDs
 * add more block IDs, which would otherwise make saved items point to a different block.
 * <br>
 * Particle events are read by the game, so they have to be converted to the format that the game expects with {@link #toParticleData}.
 */
public final class RawId {

	private static final int MAX_VANILLA_ID = 0xFFF;
	private static final int EXTENDED = 0x80000000;

	private RawId() {
	}

	public static int encode(int blockId, int metadata) {
		return blockId <= MAX_VANILLA_ID ? blockId | metadata << 12 : EXTENDED | metadata << 24 | blockId;
	}

	public static int getBlockId(int rawId) {
		return (rawId & EXTENDED) == 0 ? rawId & MAX_VANILLA_ID : rawId & 0xFFFFFF;
	}

	/**
	 * EndlessIDs changes the format of the block breaking event to 24 bits for the ID.
	 */
	public static int toParticleData(int rawId) {
		return Loader.isModLoaded("endlessids") ? getBlockId(rawId) | getMetadata(rawId) << 24 : rawId;
	}

	public static int getMetadata(int rawId) {
		return rawId >> ((rawId & EXTENDED) == 0 ? 12 : 24) & 0xF;
	}
}
