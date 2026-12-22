package org.mtr.mapping.mixin;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import org.mtr.mapping.render.SoundDistances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * @see SoundDistances
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {

	@ModifyConstant(method = "playSound", constant = @Constant(floatValue = 16))
	private float mtr$getDistance(float distance, ISound sound) {
		return SoundDistances.get(sound.getPositionedSoundLocation(), distance);
	}
}
