package org.mtr.mapping.impl;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Limits of the NBT format and the packets of 1.7.10. Minecraft does not check them, but a chunk with a string that is too long cannot be saved and a packet that is too large disconnects everyone who receives it.
 */
public final class NbtLimits {

	/**
	 * The length is stored in two bytes.
	 */
	private static final int MAX_STRING_BYTES = 65535;
	private static final int MAX_BYTES_PER_CHARACTER = 3;
	/**
	 * The length of the compressed data is a signed short.
	 */
	private static final int MAX_PACKET_BYTES = Short.MAX_VALUE;
	/**
	 * Data that cannot be compressed gets slightly longer.
	 */
	private static final int MAX_COMPRESSION_OVERHEAD = 1024;

	private NbtLimits() {
	}

	/**
	 * Newer versions replace the whole string with an empty one if it is too long. This keeps as much as possible.
	 */
	public static String limitString(String string) {
		if (string.length() <= MAX_STRING_BYTES / MAX_BYTES_PER_CHARACTER) {
			return string;
		}

		int bytes = 0;
		for (int i = 0; i < string.length(); i++) {
			final char character = string.charAt(i);
			bytes += character >= 0x1 && character <= 0x7F ? 1 : character <= 0x7FF ? 2 : 3;
			if (bytes > MAX_STRING_BYTES) {
				return string.substring(0, Character.isLowSurrogate(character) && Character.isHighSurrogate(string.charAt(i - 1)) ? i - 1 : i);
			}
		}

		return string;
	}

	public static boolean fitsIntoPacket(NBTTagCompound nbt) {
		try {
			final ByteCounter byteCounter = new ByteCounter();
			CompressedStreamTools.write(nbt, new DataOutputStream(byteCounter));
			return byteCounter.count <= MAX_PACKET_BYTES - MAX_COMPRESSION_OVERHEAD || CompressedStreamTools.compress(nbt).length <= MAX_PACKET_BYTES;
		} catch (IOException e) {
			return false;
		}
	}

	private static final class ByteCounter extends OutputStream {

		private int count;

		@Override
		public void write(int value) {
			count++;
		}

		@Override
		public void write(byte[] data, int offset, int length) {
			count += length;
		}
	}
}
