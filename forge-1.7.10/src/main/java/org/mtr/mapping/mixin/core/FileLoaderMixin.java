package org.mtr.mapping.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.mtr.core.serializer.SerializedDataBaseWithId;
import org.mtr.core.simulation.FileLoader;
import org.mtr.mapping.impl.PathVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Autosaves only compare the settings of depots and sidings to find out what has changed, because their vehicles always move. However, they also wrote only the settings, so the paths were lost if the server did not stop normally afterwards. A path that was generated again without another change was not saved at all.
 */
@Mixin(value = FileLoader.class, remap = false)
public abstract class FileLoaderMixin {

	@ModifyArg(method = "writeDirtyDataToFile", at = @At(value = "INVOKE", target = "Lorg/mtr/core/simulation/FileLoader;packMessage(Lorg/mtr/libraries/org/msgpack/core/MessagePacker;Lorg/mtr/core/serializer/SerializedDataBaseWithId;Z)V"), index = 2)
	private boolean mtr$writeFullData(boolean useReducedHash) {
		return false;
	}

	@ModifyReturnValue(method = "getHash", at = @At("RETURN"))
	private static int mtr$includePath(int hash, SerializedDataBaseWithId data, boolean useReducedHash) {
		return useReducedHash && data instanceof PathVersion pathVersion ? hash + pathVersion.mtr$getPathVersion() * 31 : hash;
	}
}
