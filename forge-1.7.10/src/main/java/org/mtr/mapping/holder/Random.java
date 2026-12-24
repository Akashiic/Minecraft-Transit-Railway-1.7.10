package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

public final class Random extends HolderBase<java.util.Random> {

	public Random(java.util.Random data) {
		super(data);
	}

	public int nextInt(int bound) {
		return data.nextInt(bound);
	}

	public float nextFloat() {
		return data.nextFloat();
	}

	public double nextDouble() {
		return data.nextDouble();
	}
}
