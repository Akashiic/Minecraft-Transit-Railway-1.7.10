package org.mtr.mapping.holder;

public enum ActionResult {
	SUCCESS, CONSUME, PASS, FAIL;

	public final ActionResult data = this;

	public boolean isAccepted() {
		return this == SUCCESS || this == CONSUME;
	}

	public static ActionResult getSuccessMapped() {
		return SUCCESS;
	}

	public static ActionResult getConsumeMapped() {
		return CONSUME;
	}

	public static ActionResult getPassMapped() {
		return PASS;
	}

	public static ActionResult getFailMapped() {
		return FAIL;
	}
}
