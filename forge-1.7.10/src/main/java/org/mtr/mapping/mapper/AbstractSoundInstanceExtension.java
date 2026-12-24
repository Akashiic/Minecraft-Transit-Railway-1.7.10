package org.mtr.mapping.mapper;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.AbstractSoundInstanceAbstractMapping;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.SoundCategory;
import org.mtr.mapping.holder.SoundEvent;

import java.util.function.Consumer;

public abstract class AbstractSoundInstanceExtension extends AbstractSoundInstanceAbstractMapping {

	protected AbstractSoundInstanceExtension(SoundEvent sound, SoundCategory category) {
		super(sound, category);
	}

	protected AbstractSoundInstanceExtension(Identifier soundId, SoundCategory category) {
		super(soundId, category);
	}

	protected void setIsRelativeMapped(boolean isRelative) {
		relative = isRelative;
	}

	protected void setIsRepeatableMapped(boolean isRepeatable) {
		repeatable = isRepeatable;
	}

	public static void iterateSoundIds(Consumer<Identifier> consumer) {
		for (final Object soundId : Minecraft.getMinecraft().getSoundHandler().sndRegistry.getKeys()) {
			consumer.accept(new Identifier((ResourceLocation) soundId));
		}
	}
}
