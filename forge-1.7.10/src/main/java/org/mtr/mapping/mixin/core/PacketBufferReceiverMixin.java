package org.mtr.mapping.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.netty.buffer.ByteBuf;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A string starts with its length, which is used to reserve memory before reading anything. A small packet could ask for more memory than there is.
 */
@Mixin(value = PacketBufferReceiver.class, remap = false)
public abstract class PacketBufferReceiverMixin {

	@Shadow
	@Final
	private ByteBuf[] byteBufArray;

	@ModifyExpressionValue(method = "readString", at = @At(value = "INVOKE", target = "Lorg/mtr/mapping/tool/PacketBufferReceiver;readInt()I"))
	private int mtr$checkLength(int length) {
		long remainingBytes = 0;
		for (final ByteBuf byteBuf : byteBufArray) {
			remainingBytes += byteBuf.readableBytes();
		}
		if (length < 0 || (long) length * Character.BYTES > remainingBytes) {
			throw new IllegalArgumentException(String.format("String with %s characters in a packet with %s remaining bytes", length, remainingBytes));
		}
		return length;
	}
}
