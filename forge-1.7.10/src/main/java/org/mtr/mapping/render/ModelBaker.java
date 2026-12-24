package org.mtr.mapping.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.IIcon;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.mtr.mapping.holder.Direction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turns the cuboids of a {@link JsonModel} into quads, following the rules of newer versions.
 */
public final class ModelBaker {

	private static final float MODEL_SIZE = 16;
	private static final float EPSILON = 1E-4F;
	/**
	 * The corners of each side: whether to use the larger x, y and z coordinate.
	 */
	private static final int[][][] CORNERS = {
			{{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
			{{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
			{{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
			{{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
			{{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
			{{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}},
	};

	private ModelBaker() {
	}

	/**
	 * @param rotationX the rotation of the whole model around the X axis in degrees
	 * @param rotationY the rotation of the whole model around the Y axis in degrees, applied afterwards
	 * @param uvLock    whether the texture does not rotate together with the model
	 */
	public static BakedModel bake(String modelName, int rotationX, int rotationY, boolean uvLock, TextureRegister textureRegister) {
		final JsonModel jsonModel = JsonModel.get(modelName);
		final Matrix4f modelRotation = new Matrix4f().translate(0.5F, 0.5F, 0.5F).rotateY((float) Math.toRadians(-rotationY)).rotateX((float) Math.toRadians(-rotationX)).translate(-0.5F, -0.5F, -0.5F);
		final List<BakedQuad> quads = new ArrayList<>();

		for (final JsonElement element : jsonModel.elements) {
			final JsonObject elementObject = element.getAsJsonObject();
			final float[] from = getFloats(elementObject.getAsJsonArray("from"));
			final float[] to = getFloats(elementObject.getAsJsonArray("to"));
			final boolean shade = !elementObject.has("shade") || elementObject.get("shade").getAsBoolean();
			final Matrix4f transformation = new Matrix4f(modelRotation);
			if (elementObject.has("rotation")) {
				applyElementRotation(transformation, elementObject.getAsJsonObject("rotation"));
			}

			for (final Map.Entry<String, JsonElement> entry : elementObject.getAsJsonObject("faces").entrySet()) {
				final Direction direction = getDirection(entry.getKey());
				final JsonObject faceObject = entry.getValue().getAsJsonObject();
				final String texture = jsonModel.resolveTexture(faceObject.get("texture").getAsString());
				if (direction != null) {
					final IIcon icon = textureRegister.register(texture == null ? "missingno" : texture);
					quads.add(bakeFace(from, to, direction, faceObject, transformation, modelRotation, uvLock, shade, icon));
				}
			}
		}

		final String particleTexture = jsonModel.getParticleTexture();
		return new BakedModel(quads, particleTexture == null ? quads.isEmpty() ? null : quads.get(0).icon() : textureRegister.register(particleTexture), jsonModel.ambientOcclusion);
	}

	private static BakedQuad bakeFace(float[] from, float[] to, Direction direction, JsonObject faceObject, Matrix4f transformation, Matrix4f modelRotation, boolean uvLock, boolean shade, IIcon icon) {
		final float[] uvBounds = faceObject.has("uv") ? getFloats(faceObject.getAsJsonArray("uv")) : getDefaultUv(from, to, direction);
		final int uvRotation = faceObject.has("rotation") ? Math.floorMod(faceObject.get("rotation").getAsInt() / 90, 4) : 0;
		final Direction newSide = rotate(direction, modelRotation);
		final float[][] positions = new float[4][];
		final float[][] uvs = new float[4][];

		for (int i = 0; i < 4; i++) {
			final int[] corner = CORNERS[direction.ordinal()][i];
			final Vector3f position = transformation.transformPosition(new Vector3f(corner[0] == 0 ? from[0] : to[0], corner[1] == 0 ? from[1] : to[1], corner[2] == 0 ? from[2] : to[2]).div(MODEL_SIZE));
			positions[i] = new float[]{position.x, position.y, position.z};

			final int uvIndex = (i + uvRotation) % 4;
			final float u = uvBounds[uvIndex == 0 || uvIndex == 1 ? 0 : 2];
			final float v = uvBounds[uvIndex == 0 || uvIndex == 3 ? 1 : 3];
			uvs[i] = uvLock ? projectOnSide(newSide, modelRotation.transformPosition(getPositionOnSide(direction, u, v))) : new float[]{u, v};
		}

		final Direction quadDirection = getDirection(getNormal(positions));
		final Direction cullFace = faceObject.has("cullface") ? getDirection(faceObject.get("cullface").getAsString()) : null;
		return new BakedQuad(positions, uvs, icon, quadDirection, cullFace == null ? null : rotate(cullFace, modelRotation), faceObject.has("tintindex") ? faceObject.get("tintindex").getAsInt() : -1, shade, isOnSide(positions, quadDirection));
	}

	private static void applyElementRotation(Matrix4f transformation, JsonObject rotationObject) {
		final float[] origin = getFloats(rotationObject.getAsJsonArray("origin"));
		final float angle = (float) Math.toRadians(rotationObject.get("angle").getAsFloat());
		final float scale = rotationObject.has("rescale") && rotationObject.get("rescale").getAsBoolean() ? 1 / (float) Math.cos(angle) : 1;
		transformation.translate(origin[0] / MODEL_SIZE, origin[1] / MODEL_SIZE, origin[2] / MODEL_SIZE);
		switch (rotationObject.get("axis").getAsString()) {
			case "x" -> transformation.rotateX(angle).scale(1, scale, scale);
			case "y" -> transformation.rotateY(angle).scale(scale, 1, scale);
			case "z" -> transformation.rotateZ(angle).scale(scale, scale, 1);
			default -> throw new IllegalArgumentException("Invalid rotation axis");
		}
		transformation.translate(-origin[0] / MODEL_SIZE, -origin[1] / MODEL_SIZE, -origin[2] / MODEL_SIZE);
	}

	private static float[] getDefaultUv(float[] from, float[] to, Direction direction) {
		return switch (direction) {
			case DOWN -> new float[]{from[0], MODEL_SIZE - to[2], to[0], MODEL_SIZE - from[2]};
			case UP -> new float[]{from[0], from[2], to[0], to[2]};
			case NORTH -> new float[]{MODEL_SIZE - to[0], MODEL_SIZE - to[1], MODEL_SIZE - from[0], MODEL_SIZE - from[1]};
			case SOUTH -> new float[]{from[0], MODEL_SIZE - to[1], to[0], MODEL_SIZE - from[1]};
			case WEST -> new float[]{from[2], MODEL_SIZE - to[1], to[2], MODEL_SIZE - from[1]};
			case EAST -> new float[]{MODEL_SIZE - to[2], MODEL_SIZE - to[1], MODEL_SIZE - from[2], MODEL_SIZE - from[1]};
		};
	}

	/**
	 * @return the texture coordinates that a point has if the texture covers the whole side of the block
	 */
	static float[] projectOnSide(Direction direction, Vector3f position) {
		final float x = position.x * MODEL_SIZE;
		final float y = position.y * MODEL_SIZE;
		final float z = position.z * MODEL_SIZE;
		return switch (direction) {
			case DOWN -> new float[]{x, MODEL_SIZE - z};
			case UP -> new float[]{x, z};
			case NORTH -> new float[]{MODEL_SIZE - x, MODEL_SIZE - y};
			case SOUTH -> new float[]{x, MODEL_SIZE - y};
			case WEST -> new float[]{z, MODEL_SIZE - y};
			case EAST -> new float[]{MODEL_SIZE - z, MODEL_SIZE - y};
		};
	}

	/**
	 * The opposite of {@link #projectOnSide(Direction, Vector3f)}
	 */
	private static Vector3f getPositionOnSide(Direction direction, float u, float v) {
		final float newU = u / MODEL_SIZE;
		final float newV = v / MODEL_SIZE;
		return switch (direction) {
			case DOWN -> new Vector3f(newU, 0, 1 - newV);
			case UP -> new Vector3f(newU, 1, newV);
			case NORTH -> new Vector3f(1 - newU, 1 - newV, 0);
			case SOUTH -> new Vector3f(newU, 1 - newV, 1);
			case WEST -> new Vector3f(0, 1 - newV, newU);
			case EAST -> new Vector3f(1, 1 - newV, 1 - newU);
		};
	}

	private static Vector3f getNormal(float[][] positions) {
		final Vector3f edge1 = new Vector3f(positions[1][0] - positions[0][0], positions[1][1] - positions[0][1], positions[1][2] - positions[0][2]);
		final Vector3f edge2 = new Vector3f(positions[2][0] - positions[0][0], positions[2][1] - positions[0][1], positions[2][2] - positions[0][2]);
		return edge1.cross(edge2);
	}

	private static boolean isOnSide(float[][] positions, Direction direction) {
		final int axis = getAxis(direction);
		final float side = direction.ordinal() % 2;
		for (final float[] position : positions) {
			if (Math.abs(position[axis] - side) > EPSILON) {
				return false;
			}
		}
		return true;
	}

	static int getAxis(Direction direction) {
		return switch (direction.getAxis()) {
			case X -> 0;
			case Y -> 1;
			case Z -> 2;
		};
	}

	private static Direction rotate(Direction direction, Matrix4f matrix) {
		return getDirection(matrix.transformDirection(new Vector3f(direction.getOffsetX(), direction.getOffsetY(), direction.getOffsetZ())));
	}

	private static Direction getDirection(Vector3f normal) {
		Direction closestDirection = Direction.UP;
		float closestValue = 0;
		for (final Direction direction : Direction.values()) {
			final float value = normal.x * direction.getOffsetX() + normal.y * direction.getOffsetY() + normal.z * direction.getOffsetZ();
			if (value > closestValue + EPSILON) {
				closestValue = value;
				closestDirection = direction;
			}
		}
		return closestDirection;
	}

	@Nullable
	private static Direction getDirection(String name) {
		try {
			return Direction.valueOf(name.toUpperCase(Locale.ENGLISH));
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	private static float[] getFloats(JsonArray jsonArray) {
		final float[] result = new float[jsonArray.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = jsonArray.get(i).getAsFloat();
		}
		return result;
	}
}
