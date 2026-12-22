package org.mtr.mapping.holder;

import org.mtr.mapping.impl.Widget;

/**
 * What happens when a button is pressed.
 */
@FunctionalInterface
public interface PressAction {

	void onPress2(ButtonWidget button);

	default void onPress(Widget widget) {
		onPress2(new ButtonWidget(widget));
	}
}
