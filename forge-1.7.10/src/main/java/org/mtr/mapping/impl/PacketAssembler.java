package org.mtr.mapping.impl;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.util.Attribute;
import io.netty.util.AttributeKey;
import net.minecraft.network.NetworkManager;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Joins the parts of a packet from {@link PacketBufferSender} into one before {@link PacketBufferReceiver} gets it.
 * <br>
 * {@link PacketBufferReceiver} trusts the number of parts in the header and keeps incomplete packets forever, so a modified client could fill the memory of the server. Here, each connection has its own incomplete packets, with limits, and they are gone when the connection is closed.
 */
public final class PacketAssembler {

	private long pendingBytes;
	private final int maxParts;
	private final Map<Long, PendingPacket> pendingPackets = new LinkedHashMap<>();
	private final AtomicInteger loggedProblems = new AtomicInteger();

	private static final AttributeKey<PacketAssembler> KEY = new AttributeKey<>("mtr:packet_assembler");
	private static final int HEADER_BYTES = 16;
	private static final int MAX_PART_BYTES = 32767;
	/**
	 * The parts of a packet are always sent together, so there should never be more than one incomplete packet.
	 */
	private static final int MAX_PENDING_PACKETS = 8;
	private static final int MAX_LOGGED_PROBLEMS = 20;

	private PacketAssembler(int maxParts) {
		this.maxParts = maxParts;
	}

	/**
	 * Only call this from the thread that receives the packets of the connection.
	 */
	public static PacketAssembler get(NetworkManager networkManager, int maxParts) {
		final Attribute<PacketAssembler> attribute = networkManager.channel().attr(KEY);
		final PacketAssembler existingAssembler = attribute.get();
		if (existingAssembler != null) {
			return existingAssembler;
		}
		final PacketAssembler packetAssembler = new PacketAssembler(maxParts);
		attribute.set(packetAssembler);
		return packetAssembler;
	}

	/**
	 * A modified client could fill the disk with log messages. Unlike the other methods, this can be called from any thread.
	 *
	 * @return if another problem with the packets of this connection should be logged
	 */
	public boolean shouldLogProblem() {
		return loggedProblems.get() < MAX_LOGGED_PROBLEMS && loggedProblems.incrementAndGet() <= MAX_LOGGED_PROBLEMS;
	}

	/**
	 * @param byteBuf a part of a packet, not compressed
	 * @return the whole packet with the header of a packet that only has one part or {@code null} if there are still parts missing
	 * @throws IllegalArgumentException if {@link PacketBufferSender} could not have sent this
	 */
	@Nullable
	public ByteBuf receive(ByteBuf byteBuf) {
		if (byteBuf.readableBytes() < HEADER_BYTES) {
			throw new IllegalArgumentException("Packet without a header");
		}

		final long id = byteBuf.readLong();
		final int index = byteBuf.readInt();
		final int count = byteBuf.readInt();
		if (count < 1 || count > maxParts || index < 0 || index >= count || byteBuf.readableBytes() > MAX_PART_BYTES) {
			throw new IllegalArgumentException(String.format("Packet with an invalid header (part %s of %s, %s bytes)", index, count, byteBuf.readableBytes()));
		}

		final byte[] part = new byte[byteBuf.readableBytes()];
		byteBuf.readBytes(part);
		if (count == 1) {
			return join(id, new byte[][]{part}, part.length);
		}

		final PendingPacket pendingPacket = pendingPackets.computeIfAbsent(id, key -> new PendingPacket(count));
		if (pendingPacket.parts.length != count || pendingPacket.parts[index] != null) {
			throw new IllegalArgumentException(String.format("Packet with a repeated part (%s of %s)", index, count));
		}

		pendingPacket.parts[index] = part;
		pendingPacket.receivedCount++;
		pendingPacket.bytes += part.length;
		pendingBytes += part.length;

		if (pendingPacket.receivedCount == count) {
			pendingPackets.remove(id);
			pendingBytes -= pendingPacket.bytes;
			return join(id, pendingPacket.parts, pendingPacket.bytes);
		} else {
			removeOldPackets(id);
			return null;
		}
	}

	private void removeOldPackets(long currentId) {
		final Iterator<Map.Entry<Long, PendingPacket>> iterator = pendingPackets.entrySet().iterator();
		while ((pendingPackets.size() > MAX_PENDING_PACKETS || pendingBytes > (long) maxParts * MAX_PART_BYTES) && iterator.hasNext()) {
			final Map.Entry<Long, PendingPacket> entry = iterator.next();
			if (entry.getKey() != currentId) {
				pendingBytes -= entry.getValue().bytes;
				iterator.remove();
			}
		}
	}

	private static ByteBuf join(long id, byte[][] parts, int bytes) {
		final ByteBuf byteBuf = Unpooled.buffer(HEADER_BYTES + bytes);
		byteBuf.writeLong(id);
		byteBuf.writeInt(0);
		byteBuf.writeInt(1);
		for (final byte[] part : parts) {
			byteBuf.writeBytes(part);
		}
		return byteBuf;
	}

	private static final class PendingPacket {

		private int receivedCount;
		private int bytes;
		private final byte[][] parts;

		private PendingPacket(int count) {
			parts = new byte[count][];
		}
	}
}
