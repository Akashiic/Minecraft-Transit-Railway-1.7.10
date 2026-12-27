package org.mtr.mapping.impl;

/**
 * Implemented by sidings and depots of the simulation.
 */
public interface PathVersion {

	/**
	 * @return a different number each time the path has been generated since the server started
	 */
	int mtr$getPathVersion();

	void mtr$increasePathVersion();
}
