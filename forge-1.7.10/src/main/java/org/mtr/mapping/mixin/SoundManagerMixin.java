package org.mtr.mapping.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import org.mtr.mapping.render.SoundDistances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * @see SoundDistances
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {

	@ModifyExpressionValue(method = "playSound", at = @At(value = "CONSTANT", args = "floatValue=16"))
	private float mtr$getDistance(float distance, ISound sound) {
		return SoundDistances.get(sound.getPositionedSoundLocation(), distance);
	}
}
