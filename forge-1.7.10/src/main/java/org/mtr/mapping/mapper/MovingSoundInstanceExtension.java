package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.MovingSoundInstanceAbstractMapping;
import org.mtr.mapping.holder.SoundCategory;
import org.mtr.mapping.holder.SoundEvent;

public abstract class MovingSoundInstanceExtension extends MovingSoundInstanceAbstractMapping {

	protected MovingSoundInstanceExtension(SoundEvent sound, SoundCategory category) {
		super(sound, category);
	}

	protected void setIsRelativeMapped(boolean isRelative) {
		relative = isRelative;
	}

	protected void setIsRepeatableMapped(boolean isRepeatable) {
		repeatable = isRepeatable;
	}

	protected void setVolume(float volume) {
		this.volume = volume;
	}

	protected void setPitch(float pitch) {
		this.pitch = pitch;
	}

	protected void setRepeatDelay(int repeatDelay) {
		this.repeatDelay = repeatDelay;
	}

	protected void setX(double x) {
		this.x = x;
	}

	protected void setY(double y) {
		this.y = y;
	}

	protected void setZ(double z) {
		this.z = z;
	}
}
