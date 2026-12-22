package org.mtr.mapping.mixin;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.registry.Registry;
import org.mtr.mapping.tool.DummyClass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Block entities of the mod do not have a constructor without parameters.
 */
@Mixin(TileEntity.class)
public abstract class TileEntityMixin {

	@Inject(method = "createAndLoadEntity", at = @At("HEAD"), cancellable = true)
	private static void mtr$createAndLoadEntity(NBTTagCompound nbt, CallbackInfoReturnable<TileEntity> callbackInfo) {
		final BlockEntityExtension blockEntity = Registry.createBlockEntity(nbt.getString("id"), new BlockPos(nbt.getInteger("x"), nbt.getInteger("y"), nbt.getInteger("z")));
		if (blockEntity != null) {
			try {
				blockEntity.readFromNBT(nbt);
			} catch (Exception e) {
				DummyClass.logException(e);
			}
			callbackInfo.setReturnValue(blockEntity);
		}
	}
}
