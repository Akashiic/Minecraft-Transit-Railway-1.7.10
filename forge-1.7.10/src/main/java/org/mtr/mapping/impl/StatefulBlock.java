package org.mtr.mapping.impl;

/**
 * Implemented by blocks of which the state is described by a {@link StateDefinition} instead of plain metadata.
 */
public interface StatefulBlock {

	/**
	 * @return the definition shared by all IDs of the block
	 */
	StateDefinition getStateDefinition();

	/**
	 * @return which ID of the block this is
	 */
	int getBlockIndex();
}
