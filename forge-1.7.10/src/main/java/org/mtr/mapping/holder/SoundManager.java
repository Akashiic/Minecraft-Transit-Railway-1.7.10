package org.mtr.mapping.holder;

import net.minecraft.client.audio.SoundHandler;
import org.mtr.mapping.render.PlayingSound;
import org.mtr.mapping.tool.HolderBase;

import java.util.Map;
import java.util.WeakHashMap;

public final class SoundManager extends HolderBase<SoundHandler> {

	private static final Map<AbstractSoundInstanceAbstractMapping, PlayingSound> PLAYING_SOUNDS = new WeakHashMap<>();

	public SoundManager(SoundHandler data) {
		super(data);
	}

	public boolean isPlaying(SoundInstance sound) {
		final PlayingSound playingSound = PLAYING_SOUNDS.get(sound.data);
		return playingSound != null && playingSound.isPlaying();
	}

	public void play(SoundInstance sound) {
		stop(sound);
		final PlayingSound playingSound = new PlayingSound(sound.data);
		PLAYING_SOUNDS.put(sound.data, playingSound);
		data.playSound(playingSound);
	}

	public void stop(SoundInstance sound) {
		final PlayingSound playingSound = PLAYING_SOUNDS.remove(sound.data);
		if (playingSound != null) {
			playingSound.stop();
		}
	}

	public static void tick() {
		PLAYING_SOUNDS.values().forEach(PlayingSound::tickOutsideSoundEngine);
	}
}
