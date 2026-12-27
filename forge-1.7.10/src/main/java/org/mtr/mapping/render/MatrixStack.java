package org.mtr.mapping.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Everything is transformed on the CPU before it is sent to OpenGL, the same way as in newer versions.
 */
public final class MatrixStack {

	private final Deque<Entry> entries = new ArrayDeque<>();
	private static final FloatBuffer FLOAT_BUFFER = BufferUtils.createFloatBuffer(16);

	public MatrixStack() {
		entries.push(new Entry(new Matrix4f(), new Matrix3f()));
	}

	public Entry peek() {
		return entries.element();
	}

	public void push() {
		final Entry entry = peek();
		entries.push(new Entry(new Matrix4f(entry.pose), new Matrix3f(entry.normal)));
	}

	public void pop() {
		entries.pop();
	}

	public void translate(double x, double y, double z) {
		peek().pose.translate((float) x, (float) y, (float) z);
	}

	public void scale(float x, float y, float z) {
		final Entry entry = peek();
		entry.pose.scale(x, y, z);
		entry.normal.scale(x == 0 ? 0 : 1 / x, y == 0 ? 0 : 1 / y, z == 0 ? 0 : 1 / z);
	}

	public void rotateX(float angle) {
		final Entry entry = peek();
		entry.pose.rotateX(angle);
		entry.normal.rotateX(angle);
	}

	public void rotateY(float angle) {
		final Entry entry = peek();
		entry.pose.rotateY(angle);
		entry.normal.rotateY(angle);
	}

	public void rotateZ(float angle) {
		final Entry entry = peek();
		entry.pose.rotateZ(angle);
		entry.normal.rotateZ(angle);
	}

	/**
	 * For everything that is still drawn by Minecraft itself, and for shapes on the screen.
	 */
	public void applyToOpenGL() {
		applyToOpenGL(peek().pose);
	}

	public static void applyToOpenGL(Matrix4f matrix) {
		FLOAT_BUFFER.clear();
		matrix.get(FLOAT_BUFFER);
		GL11.glMultMatrix(FLOAT_BUFFER);
	}

	public record Entry(Matrix4f pose, Matrix3f normal) {

		/**
		 * @return the direction in world space
		 */
		public Vector3f transformNormal(float x, float y, float z) {
			final Vector3f vector = normal.transform(new Vector3f(x, y, z));
			final float lengthSquared = vector.lengthSquared();
			return lengthSquared == 0 ? vector : vector.div((float) Math.sqrt(lengthSquared));
		}
	}
}
