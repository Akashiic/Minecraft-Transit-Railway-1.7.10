package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.TickableSoundInstance;

public interface TickableSoundInstanceExtension extends TickableSoundInstance {

	boolean isRelative();

	boolean isRepeatable();

	boolean isDone();
}
