package org.mtr.mapping.impl;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.mtr.mapping.tool.PacketBufferSender;

import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Minecraft 1.7.10 does not compress packets. Large ones of this mod are mostly text with two bytes for each character.
 * <br>
 * Each part of a packet starts with the header that is written by {@link PacketBufferSender}: a random ID (long), the index of the part (int) and the number of parts (int). The index is never negative, so its first bit shows if the data behind the header is compressed. A part never gets longer, which means that the size limits still apply.
 */
public final class PacketCompression {

	private static final int INDEX_POSITION = 8;
	private static final int HEADER_BYTES = 16;
	private static final int COMPRESSED_FLAG = 0x80;
	/**
	 * Same as the default value of newer versions.
	 */
	private static final int THRESHOLD = 256;
	private static final int MAX_PART_BYTES = 32767;

	private PacketCompression() {
	}

	public static byte[] compress(byte[] data) {
		if (data.length < THRESHOLD) {
			return data;
		}

		// If the result does not fit into an array with the original length, it is not worth it
		final byte[] result = new byte[data.length];
		System.arraycopy(data, 0, result, 0, HEADER_BYTES);
		result[INDEX_POSITION] |= (byte) COMPRESSED_FLAG;

		final Deflater deflater = new Deflater(Deflater.BEST_SPEED);
		try {
			deflater.setInput(data, HEADER_BYTES, data.length - HEADER_BYTES);
			deflater.finish();
			final int length = deflater.deflate(result, HEADER_BYTES, result.length - HEADER_BYTES);
			return deflater.finished() ? Arrays.copyOf(result, HEADER_BYTES + length) : data;
		} finally {
			deflater.end();
		}
	}

	public static ByteBuf decompress(ByteBuf byteBuf) {
		if (byteBuf.readableBytes() < HEADER_BYTES || (byteBuf.getByte(byteBuf.readerIndex() + INDEX_POSITION) & COMPRESSED_FLAG) == 0) {
			return byteBuf;
		}

		final byte[] data = new byte[byteBuf.readableBytes()];
		byteBuf.getBytes(byteBuf.readerIndex(), data);
		final byte[] result = new byte[MAX_PART_BYTES];
		System.arraycopy(data, 0, result, 0, HEADER_BYTES);
		result[INDEX_POSITION] &= (byte) ~COMPRESSED_FLAG;

		final Inflater inflater = new Inflater();
		try {
			inflater.setInput(data, HEADER_BYTES, data.length - HEADER_BYTES);
			final int length = inflater.inflate(result, HEADER_BYTES, result.length - HEADER_BYTES);
			if (!inflater.finished()) {
				throw new IllegalArgumentException("Compressed packet is incomplete or too long");
			}
			return Unpooled.wrappedBuffer(result, 0, HEADER_BYTES + length);
		} catch (DataFormatException e) {
			throw new IllegalArgumentException("Compressed packet is invalid", e);
		} finally {
			inflater.end();
		}
	}
}
