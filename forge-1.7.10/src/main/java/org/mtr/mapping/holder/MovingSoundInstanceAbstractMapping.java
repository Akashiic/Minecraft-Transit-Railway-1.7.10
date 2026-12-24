package org.mtr.mapping.holder;

import org.mtr.mapping.mapper.TickableSoundInstanceExtension;

public abstract class MovingSoundInstanceAbstractMapping extends AbstractSoundInstanceAbstractMapping implements TickableSoundInstanceExtension {

	private boolean isDone;

	protected MovingSoundInstanceAbstractMapping(SoundEvent sound, SoundCategory category) {
		super(sound, category);
	}

	/**
	 * @return whether the sound can be played when the volume is 0
	 */
	public boolean shouldAlwaysPlay2() {
		return false;
	}

	public boolean canPlay2() {
		return true;
	}

	@Override
	public final boolean isDone() {
		return isDone;
	}

	protected final void setDone2() {
		isDone = true;
		repeatable = false;
	}
}
