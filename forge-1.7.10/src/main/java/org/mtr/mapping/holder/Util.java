package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class Util extends HolderBase<Object> {

	private static final OperatingSystem OPERATING_SYSTEM = OperatingSystem.getCurrent();

	private Util(Object data) {
		super(data);
	}

	public static OperatingSystem getOperatingSystem() {
		return OPERATING_SYSTEM;
	}
}
