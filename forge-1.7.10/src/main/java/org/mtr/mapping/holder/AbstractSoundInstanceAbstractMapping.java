package org.mtr.mapping.holder;

import net.minecraft.util.ResourceLocation;

/**
 * A sound that is played with {@link SoundManager#play(SoundInstance)}. The category is not used because it is a part of {@code sounds.json} in this version.
 */
public abstract class AbstractSoundInstanceAbstractMapping {

	protected float volume = 1;
	protected float pitch = 1;
	protected double x;
	protected double y;
	protected double z;
	protected boolean repeatable;
	protected boolean relative;
	protected int repeatDelay;
	private final ResourceLocation soundId;

	protected AbstractSoundInstanceAbstractMapping(SoundEvent sound, SoundCategory category) {
		soundId = sound.data;
	}

	protected AbstractSoundInstanceAbstractMapping(Identifier soundId, SoundCategory category) {
		this.soundId = soundId.data;
	}

	public final ResourceLocation getSoundId() {
		return soundId;
	}

	public final float getVolume2() {
		return volume;
	}

	public final float getPitch2() {
		return pitch;
	}

	public final int getRepeatDelay2() {
		return repeatDelay;
	}

	public boolean isRelative() {
		return relative;
	}

	public boolean isRepeatable() {
		return repeatable;
	}

	public final double getXMapped() {
		return x;
	}

	public final double getYMapped() {
		return y;
	}

	public final double getZMapped() {
		return z;
	}

	protected final void setXMapped(double x) {
		this.x = x;
	}

	protected final void setYMapped(double y) {
		this.y = y;
	}

	protected final void setZMapped(double z) {
		this.z = z;
	}
}
