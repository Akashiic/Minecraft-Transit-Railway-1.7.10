package org.mtr.mapping.holder;

import org.mtr.mapping.impl.TextSegment;
import org.mtr.mapping.tool.HolderBase;

import java.util.List;

/**
 * One line of text.
 */
public final class OrderedText extends HolderBase<List<TextSegment>> {

	public OrderedText(List<TextSegment> data) {
		super(data);
	}
}
