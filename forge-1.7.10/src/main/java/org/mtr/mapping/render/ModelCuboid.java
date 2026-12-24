package org.mtr.mapping.render;

/**
 * A box with the texture layout of entity models. The order of the vertices is the same as in newer versions.
 */
public final class ModelCuboid {

	public final Quad[] quads;

	public ModelCuboid(int u, int v, float x, float y, float z, float sizeX, float sizeY, float sizeZ, float inflation, boolean mirrored, float textureWidth, float textureHeight) {
		float x1 = x - inflation;
		final float y1 = y - inflation;
		final float z1 = z - inflation;
		float x2 = x + sizeX + inflation;
		final float y2 = y + sizeY + inflation;
		final float z2 = z + sizeZ + inflation;

		if (mirrored) {
			final float temp = x1;
			x1 = x2;
			x2 = temp;
		}

		final float[][] corners = {
				{x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
				{x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2},
		};

		final float u0 = u;
		final float u1 = u + sizeZ;
		final float u2 = u + sizeZ + sizeX;
		final float u3 = u + sizeZ + sizeX + sizeX;
		final float u4 = u + sizeZ + sizeX + sizeZ;
		final float u5 = u + sizeZ + sizeX + sizeZ + sizeX;
		final float v0 = v;
		final float v1 = v + sizeZ;
		final float v2 = v + sizeZ + sizeY;

		quads = new Quad[]{
				createQuad(corners, new int[]{5, 1, 2, 6}, u2, v1, u4, v2, 1, 0, 0, mirrored, textureWidth, textureHeight),
				createQuad(corners, new int[]{0, 4, 7, 3}, u0, v1, u1, v2, -1, 0, 0, mirrored, textureWidth, textureHeight),
				createQuad(corners, new int[]{5, 4, 0, 1}, u1, v0, u2, v1, 0, -1, 0, mirrored, textureWidth, textureHeight),
				createQuad(corners, new int[]{2, 3, 7, 6}, u2, v1, u3, v0, 0, 1, 0, mirrored, textureWidth, textureHeight),
				createQuad(corners, new int[]{1, 0, 3, 2}, u1, v1, u2, v2, 0, 0, -1, mirrored, textureWidth, textureHeight),
				createQuad(corners, new int[]{4, 5, 6, 7}, u4, v1, u5, v2, 0, 0, 1, mirrored, textureWidth, textureHeight),
		};
	}

	private static Quad createQuad(float[][] corners, int[] cornerIndices, float u1, float v1, float u2, float v2, int normalX, int normalY, int normalZ, boolean mirrored, float textureWidth, float textureHeight) {
		final float[][] uv = {{u2, v1}, {u1, v1}, {u1, v2}, {u2, v2}};
		final Vertex[] vertices = new Vertex[cornerIndices.length];
		for (int i = 0; i < vertices.length; i++) {
			final float[] corner = corners[cornerIndices[i]];
			vertices[mirrored ? vertices.length - 1 - i : i] = new Vertex(corner[0], corner[1], corner[2], uv[i][0] / textureWidth, uv[i][1] / textureHeight);
		}
		return new Quad(vertices, mirrored ? -normalX : normalX, normalY, normalZ);
	}

	public record Quad(Vertex[] vertices, float normalX, float normalY, float normalZ) {
	}

	public record Vertex(float x, float y, float z, float u, float v) {
	}
}
