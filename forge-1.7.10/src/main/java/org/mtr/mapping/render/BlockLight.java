package org.mtr.mapping.render;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import org.mtr.mapping.holder.Direction;

/**
 * The brightness of the four corners on one side of a block. Follows the smooth lighting of newer versions.
 */
final class BlockLight {

	private final int axisU;
	private final int axisV;
	private final float[] ambientOcclusion = new float[4];
	private final int[] light = new int[4];

	private static final int LIGHT_MASK = 0xFF00FF;

	/**
	 * @param isOnSide whether to use the light in front of the block instead of the light inside the block
	 */
	BlockLight(IBlockAccess world, int x, int y, int z, Direction direction, boolean isOnSide) {
		final int axis = ModelBaker.getAxis(direction);
		axisU = axis == 0 ? 1 : 0;
		axisV = axis == 2 ? 1 : 2;
		final int[] offset = {direction.getOffsetX(), direction.getOffsetY(), direction.getOffsetZ()};
		final int[] origin = {x, y, z};
		if (isOnSide) {
			move(origin, offset);
		}

		final boolean[] isEdgeTransparent = new boolean[4];
		final float[] edgeAmbientOcclusion = new float[4];
		final int[] edgeLight = new int[4];
		for (int i = 0; i < 4; i++) {
			final int[] position = origin.clone();
			position[i < 2 ? axisU : axisV] += i % 2 == 0 ? -1 : 1;
			edgeAmbientOcclusion[i] = getAmbientOcclusion(world, position);
			edgeLight[i] = getLight(world, position);
			move(position, offset);
			isEdgeTransparent[i] = world.getBlock(position[0], position[1], position[2]).getCanBlockGrass();
		}

		final float centerAmbientOcclusion = getAmbientOcclusion(world, origin);
		final int[] front = {x, y, z};
		move(front, offset);
		final int centerLight = getLight(world, isOnSide || !world.getBlock(front[0], front[1], front[2]).isOpaqueCube() ? front : new int[]{x, y, z});

		for (int i = 0; i < 4; i++) {
			final int edgeU = i & 1;
			final int edgeV = 2 + (i >> 1);
			final float cornerAmbientOcclusion;
			final int cornerLight;
			if (isEdgeTransparent[edgeU] || isEdgeTransparent[edgeV]) {
				final int[] position = origin.clone();
				position[axisU] += edgeU == 0 ? -1 : 1;
				position[axisV] += edgeV == 2 ? -1 : 1;
				cornerAmbientOcclusion = getAmbientOcclusion(world, position);
				cornerLight = getLight(world, position);
			} else {
				cornerAmbientOcclusion = edgeAmbientOcclusion[edgeU];
				cornerLight = edgeLight[edgeU];
			}
			ambientOcclusion[i] = (edgeAmbientOcclusion[edgeU] + edgeAmbientOcclusion[edgeV] + cornerAmbientOcclusion + centerAmbientOcclusion) / 4;
			light[i] = blend(edgeLight[edgeU], edgeLight[edgeV], cornerLight, centerLight);
		}
	}

	float getAmbientOcclusion(float[] position) {
		final float u = clamp(position[axisU]);
		final float v = clamp(position[axisV]);
		return interpolate(u, v, ambientOcclusion[0], ambientOcclusion[1], ambientOcclusion[2], ambientOcclusion[3]);
	}

	int getLight(float[] position) {
		final float u = clamp(position[axisU]);
		final float v = clamp(position[axisV]);
		final int blockLight = (int) interpolate(u, v, light[0] & 0xFF, light[1] & 0xFF, light[2] & 0xFF, light[3] & 0xFF);
		final int skyLight = (int) interpolate(u, v, light[0] >> 16 & 0xFF, light[1] >> 16 & 0xFF, light[2] >> 16 & 0xFF, light[3] >> 16 & 0xFF);
		return skyLight << 16 | blockLight;
	}

	static int getLight(IBlockAccess world, int x, int y, int z) {
		return world.getBlock(x, y, z).getMixedBrightnessForBlock(world, x, y, z);
	}

	private static int getLight(IBlockAccess world, int[] position) {
		return getLight(world, position[0], position[1], position[2]);
	}

	private static float getAmbientOcclusion(IBlockAccess world, int[] position) {
		final Block block = world.getBlock(position[0], position[1], position[2]);
		return block.getAmbientOcclusionLightValue();
	}

	private static void move(int[] position, int[] offset) {
		for (int i = 0; i < 3; i++) {
			position[i] += offset[i];
		}
	}

	/**
	 * Blocks without any light are ignored because they are usually opaque.
	 */
	private static int blend(int light1, int light2, int light3, int centerLight) {
		return (light1 == 0 ? centerLight : light1) + (light2 == 0 ? centerLight : light2) + (light3 == 0 ? centerLight : light3) + centerLight >> 2 & LIGHT_MASK;
	}

	private static float interpolate(float u, float v, float value1, float value2, float value3, float value4) {
		return (value1 * (1 - u) + value2 * u) * (1 - v) + (value3 * (1 - u) + value4 * u) * v;
	}

	private static float clamp(float value) {
		return Math.max(0, Math.min(1, value));
	}
}
