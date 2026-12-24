package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.AbstractSoundInstanceAbstractMapping;
import org.mtr.mapping.mapper.TickableSoundInstanceExtension;

/**
 * One playback of a sound. Minecraft 1.7.10 throws an exception if a sound is played again shortly after it has been stopped, so every playback needs its own object.
 */
public final class PlayingSound implements ITickableSound {

	private boolean isStopped;
	private int age;
	private final AbstractSoundInstanceAbstractMapping soundInstance;

	/**
	 * The sound engine runs on another thread and Minecraft assumes that it needs up to this time to start a sound.
	 */
	private static final int START_TICKS = 20;

	public PlayingSound(AbstractSoundInstanceAbstractMapping soundInstance) {
		this.soundInstance = soundInstance;
	}

	public void stop() {
		isStopped = true;
		Minecraft.getMinecraft().getSoundHandler().stopSound(this);
	}

	public boolean isPlaying() {
		return !isStopped && (age < START_TICKS || Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(this));
	}

	/**
	 * Sounds that Minecraft refuses to play (the volume is turned off, for example) are never updated.
	 */
	public void tickOutsideSoundEngine() {
		age++;
	}

	@Override
	public void update() {
		if (!isStopped && soundInstance instanceof TickableSoundInstanceExtension tickableSoundInstance) {
			tickableSoundInstance.tick2();
		}
	}

	@Override
	public boolean isDonePlaying() {
		return isStopped || soundInstance instanceof TickableSoundInstanceExtension tickableSoundInstance && tickableSoundInstance.isDone();
	}

	@Override
	public ResourceLocation getPositionedSoundLocation() {
		return soundInstance.getSoundId();
	}

	@Override
	public boolean canRepeat() {
		return !isStopped && soundInstance.isRepeatable();
	}

	@Override
	public int getRepeatDelay() {
		return soundInstance.getRepeatDelay2();
	}

	@Override
	public float getVolume() {
		return soundInstance.getVolume2();
	}

	@Override
	public float getPitch() {
		return soundInstance.getPitch2();
	}

	@Override
	public float getXPosF() {
		return (float) soundInstance.getXMapped();
	}

	@Override
	public float getYPosF() {
		return (float) soundInstance.getYMapped();
	}

	@Override
	public float getZPosF() {
		return (float) soundInstance.getZMapped();
	}

	@Override
	public ISound.AttenuationType getAttenuationType() {
		return soundInstance.isRelative() ? ISound.AttenuationType.NONE : ISound.AttenuationType.LINEAR;
	}
}
