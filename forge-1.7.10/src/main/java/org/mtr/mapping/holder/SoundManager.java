package org.mtr.mapping.holder;

import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.render.PlayingSound;
import org.mtr.mapping.tool.HolderBase;
import paulscode.sound.SoundSystemConfig;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class SoundManager extends HolderBase<SoundHandler> {

	private static final Map<AbstractSoundInstanceAbstractMapping, PlayingSound> PLAYING_SOUNDS = new WeakHashMap<>();
	private static final Set<ResourceLocation> UNKNOWN_SOUNDS = new HashSet<>();
	/**
	 * Channels that are left for the sounds of the game and of other mods.
	 */
	private static final int RESERVED_CHANNELS = 32;
	private static int playingCount;

	public SoundManager(SoundHandler data) {
		super(data);
	}

	public boolean isPlaying(SoundInstance sound) {
		final PlayingSound playingSound = PLAYING_SOUNDS.get(sound.data);
		return playingSound != null && playingSound.isPlaying();
	}

	/**
	 * Newer versions don't start a sound if every channel is in use. In 1.7.10, it takes the channel of another sound instead. Trains start their looping sounds again
	 * when that happens, so with too many trains the sounds would keep stopping each other several hundred times per second.
	 */
	public void play(SoundInstance sound) {
		stop(sound);
		if (playingCount >= SoundSystemConfig.getNumberNormalChannels() - RESERVED_CHANNELS || !canPlay(data, sound.data.getSoundId())) {
			return;
		}
		final PlayingSound playingSound = new PlayingSound(sound.data);
		PLAYING_SOUNDS.put(sound.data, playingSound);
		playingCount++;
		data.playSound(playingSound);
	}

	public void stop(SoundInstance sound) {
		final PlayingSound playingSound = PLAYING_SOUNDS.remove(sound.data);
		if (playingSound != null) {
			playingCount--;
			playingSound.stop();
		}
	}

	/**
	 * Minecraft writes to the log every time a sound without a definition or without a file is played, but trains without some of the optional sounds try to play them all
	 * the time.
	 *
	 * @return whether the sound can be heard or has to be reported by Minecraft for the first time
	 */
	public static boolean canPlay(SoundHandler soundHandler, ResourceLocation soundId) {
		final SoundEventAccessorComposite sound = soundHandler.getSound(soundId);
		return sound != null && sound.func_148720_g() != SoundHandler.missing_sound || UNKNOWN_SOUNDS.add(soundId);
	}

	public static void tick() {
		PLAYING_SOUNDS.values().removeIf(playingSound -> {
			playingSound.tickOutsideSoundEngine();
			return !playingSound.isPlaying();
		});
		playingCount = PLAYING_SOUNDS.size();
	}
}
