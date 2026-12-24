package org.mtr.mapping.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.EntityLivingBase;
import org.mtr.mapping.impl.NoGravityAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Passengers do not fall between two updates of their position.
 */
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseMixin implements NoGravityAccessor {

	@Unique
	private boolean mtr$noGravity;

	/**
	 * The first value is for falling, the second one is for sinking in water or lava.
	 * Other mods change these values too, for example Galacticraft. Only one mod can use {@code ModifyConstant} for a value and the game crashes if the other one is required, so do not use it here.
	 */
	@ModifyExpressionValue(method = "moveEntityWithHeading", at = {@At(value = "CONSTANT", args = "doubleValue=0.08"), @At(value = "CONSTANT", args = "doubleValue=0.02")})
	private double mtr$getGravity(double gravity) {
		return mtr$noGravity ? 0 : gravity;
	}

	@Override
	public void mtr$setNoGravity(boolean noGravity) {
		mtr$noGravity = noGravity;
	}

	@Override
	public boolean mtr$hasNoGravity() {
		return mtr$noGravity;
	}
}
