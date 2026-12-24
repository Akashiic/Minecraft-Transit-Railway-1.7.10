package org.mtr.mapping.impl;

/**
 * A block ID and its metadata in one number. Particle events of Minecraft only have 12 bits for the ID, which is what is used as long as the ID fits. Mods that
 * add more block IDs would otherwise make saved items point to a different block.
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

	public static int getMetadata(int rawId) {
		return rawId >> ((rawId & EXTENDED) == 0 ? 12 : 24) & 0xF;
	}
}
