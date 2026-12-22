package org.mtr.mapping.registry;

import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.SoundEvent;
import org.mtr.mapping.tool.RegistryObject;

import java.util.function.Consumer;

public final class SoundEventRegistryObject extends RegistryObject<SoundEvent> {

	private final SoundEvent soundEvent;

	SoundEventRegistryObject(Identifier identifier) {
		soundEvent = new SoundEvent(identifier.data);
	}

	@Override
	public SoundEvent get() {
		return soundEvent;
	}

	@Override
	public boolean isPresent() {
		return true;
	}

	@Override
	public void ifPresent(Consumer<SoundEvent> consumer) {
		consumer.accept(soundEvent);
	}
}
