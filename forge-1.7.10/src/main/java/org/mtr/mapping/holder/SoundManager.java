package org.mtr.mapping.holder;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.render.PlayingSound;
import org.mtr.mapping.tool.HolderBase;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class SoundManager extends HolderBase<SoundHandler> {

	private static final Map<AbstractSoundInstanceAbstractMapping, PlayingSound> PLAYING_SOUNDS = new WeakHashMap<>();
	private static final Set<ResourceLocation> UNKNOWN_SOUNDS = new HashSet<>();

	public SoundManager(SoundHandler data) {
		super(data);
	}

	public boolean isPlaying(SoundInstance sound) {
		final PlayingSound playingSound = PLAYING_SOUNDS.get(sound.data);
		return playingSound != null && playingSound.isPlaying();
	}

	public void play(SoundInstance sound) {
		stop(sound);
		if (!canPlay(data, sound.data.getSoundId())) {
			return;
		}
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

	/**
	 * Minecraft writes to the log every time an unknown sound is played, but trains without some of the optional sounds try to play them all the time.
	 *
	 * @return whether the sound exists or has to be reported by Minecraft for the first time
	 */
	public static boolean canPlay(SoundHandler soundHandler, ResourceLocation soundId) {
		return soundHandler.getSound(soundId) != null || UNKNOWN_SOUNDS.add(soundId);
	}

	public static void tick() {
		PLAYING_SOUNDS.values().forEach(PlayingSound::tickOutsideSoundEngine);
	}
}
