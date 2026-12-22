package org.mtr.mapping.holder;

import org.mtr.mapping.impl.Widget;
import org.mtr.mapping.tool.HolderBase;

public final class ButtonWidget extends HolderBase<Widget> {

	public ButtonWidget(Widget data) {
		super(data);
	}

	public void setActiveMapped(boolean active) {
		data.active = active;
	}

	public void setVisibleMapped(boolean visible) {
		data.visible = visible;
	}

	public void setMessage(Text message) {
		data.setMessage2(message);
	}
}
