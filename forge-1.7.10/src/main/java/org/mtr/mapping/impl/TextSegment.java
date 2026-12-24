package org.mtr.mapping.impl;

/**
 * A piece of text with a single style.
 */
public record TextSegment(String text, TextStyle style) {

	public TextSegment {
		// Recent Java versions use a narrow space in formatted times, which the font of this version doesn't have
		text = text.replace('\u202F', ' ');
	}
}
