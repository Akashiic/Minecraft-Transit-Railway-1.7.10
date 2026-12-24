package org.mtr.mapping.mapper;

import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.ScreenAbstractMapping;
import org.mtr.mapping.holder.Text;

public class ScreenExtension extends ScreenAbstractMapping {

	protected ScreenExtension() {
		this("");
	}

	protected ScreenExtension(String title) {
		this(TextHelper.literal(title));
	}

	protected ScreenExtension(MutableText title) {
		super(new Text(title.data));
	}

	public final void addChild(ClickableWidget child) {
		addWidget(child.data, true);
	}

	/**
	 * The widget receives events, but has to be rendered separately.
	 */
	public final void addSelectableChild(ClickableWidget child) {
		addWidget(child.data, false);
	}
}
