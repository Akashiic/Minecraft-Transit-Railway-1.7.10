package org.mtr.mapping.render;

import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.mtr.mapping.mapper.OptimizedModel;
import org.mtr.mapping.tool.DummyClass;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * A mesh with one material before it is sent to the graphics card.
 */
public final class RawMesh {

	public final MaterialProperties materialProperties;
	public final List<Vertex> vertices = new ArrayList<>();
	public final List<Face> faces = new ArrayList<>();

	public RawMesh(MaterialProperties materialProperties) {
		this.materialProperties = materialProperties;
	}

	/**
	 * Copies a mesh. The shader type only changes if the model does not define a special one itself.
	 */
	public RawMesh(OptimizedModel.ShaderType shaderType, RawMesh rawMesh) {
		materialProperties = rawMesh.materialProperties.shaderType == OptimizedModel.ShaderType.CUTOUT ? new MaterialProperties(shaderType, rawMesh.materialProperties.getTexture(), rawMesh.materialProperties.color) : rawMesh.materialProperties;
		rawMesh.vertices.forEach(vertex -> vertices.add(new Vertex(vertex)));
		rawMesh.faces.forEach(face -> faces.add(new Face(face)));
	}

	public void append(RawMesh nextMesh) {
		final int vertexOffset = vertices.size();
		vertices.addAll(nextMesh.vertices);
		nextMesh.faces.forEach(face -> {
			final Face newFace = new Face(face);
			for (int i = 0; i < newFace.vertices.length; i++) {
				newFace.vertices[i] += vertexOffset;
			}
			faces.add(newFace);
		});
	}

	/**
	 * Every four vertices are one face.
	 */
	public void addVertex(Vertex vertex) {
		vertices.add(vertex);
		if (vertices.size() % 4 == 0) {
			faces.add(new Face(IntStream.range(vertices.size() - 4, vertices.size()).toArray()));
		}
	}

	public void validateVertexIndex() {
		for (final Face face : faces) {
			for (final int vertexIndex : face.vertices) {
				if (vertexIndex < 0 || vertexIndex >= vertices.size()) {
					final IndexOutOfBoundsException e = new IndexOutOfBoundsException(String.format("RawMesh contains invalid vertex index %s (should be 0 to %s)", vertexIndex, vertices.size() - 1));
					DummyClass.logException(e);
					throw e;
				}
			}
		}
	}

	/**
	 * Generates normals for vertices without a normal vector. Produces duplicate vertices, which are removed when uploading.
	 */
	public void generateNormals() {
		final List<Vertex> newVertices = new ArrayList<>(vertices.size());
		faces.forEach(face -> {
			if (face.vertices.length >= 3) {
				final Vector3f origin = vertices.get(face.vertices[0]).position;
				final Vector3f normal = new Vector3f(vertices.get(face.vertices[1]).position).sub(origin).cross(new Vector3f(vertices.get(face.vertices[2]).position).sub(origin));
				if (normal.lengthSquared() == 0) {
					normal.set(0, 1, 0);
				} else {
					normal.normalize();
				}
				for (int i = 0; i < face.vertices.length; i++) {
					final Vertex newVertex = new Vertex(vertices.get(face.vertices[i]));
					if (newVertex.normal.lengthSquared() == 0) {
						newVertex.normal = new Vector3f(normal);
					}
					newVertices.add(newVertex);
					face.vertices[i] = newVertices.size() - 1;
				}
			}
		});
		faces.removeIf(face -> face.vertices.length < 3);
		vertices.clear();
		vertices.addAll(newVertices);
	}

	public UploadedMesh upload() {
		validateVertexIndex();
		final List<Vertex> distinctVertices = new ArrayList<>(vertices.size());
		final Map<Vertex, Integer> vertexLookup = new HashMap<>(vertices.size());
		final Set<List<Integer>> triangles = new LinkedHashSet<>();
		faces.forEach(face -> Face.triangulate(face.vertices).forEach(triangle -> triangles.add(Arrays.stream(triangle.vertices).mapToObj(index -> vertexLookup.computeIfAbsent(vertices.get(index), vertex -> {
			distinctVertices.add(vertex);
			return distinctVertices.size() - 1;
		})).toList())));

		final ByteBuffer vertexBuffer = BufferUtils.createByteBuffer(distinctVertices.size() * UploadedMesh.STRIDE);
		distinctVertices.forEach(vertex -> {
			final Vector3f normal = new Vector3f(vertex.normal);
			if (normal.lengthSquared() > 0) {
				normal.normalize();
			}
			vertexBuffer.putFloat(vertex.position.x).putFloat(vertex.position.y).putFloat(vertex.position.z);
			vertexBuffer.putFloat(vertex.u).putFloat(vertex.v);
			vertexBuffer.put((byte) (normal.x * Byte.MAX_VALUE)).put((byte) (normal.y * Byte.MAX_VALUE)).put((byte) (normal.z * Byte.MAX_VALUE)).put((byte) 0);
		});
		vertexBuffer.flip();

		final IntBuffer indexBuffer = BufferUtils.createIntBuffer(triangles.size() * 3);
		triangles.forEach(triangle -> triangle.forEach(indexBuffer::put));
		indexBuffer.flip();
		return new UploadedMesh(materialProperties, vertexBuffer, indexBuffer);
	}

	public void applyTranslation(float x, float y, float z) {
		vertices.forEach(vertex -> vertex.position.add(x, y, z));
	}

	/**
	 * @param degrees the angle
	 */
	public void applyRotation(Vector3f axis, float degrees) {
		final float angle = (float) Math.toRadians(degrees);
		vertices.forEach(vertex -> {
			vertex.position.rotateAxis(angle, axis.x, axis.y, axis.z);
			vertex.normal.rotateAxis(angle, axis.x, axis.y, axis.z);
		});
	}

	public void applyScale(float x, float y, float z) {
		vertices.forEach(vertex -> {
			vertex.position.mul(x, y, z);
			final float oldLength = vertex.normal.length();
			vertex.normal.mul(1 / x, 1 / y, 1 / z);
			final float newLength = vertex.normal.length();
			if (newLength > 0) {
				vertex.normal.mul(oldLength / newLength);
			}
		});
		if (x * y * z < 0) {
			faces.forEach(Face::flip);
		}
	}

	public void applyMirror(boolean x, boolean y, boolean z) {
		vertices.forEach(vertex -> {
			vertex.position.mul(x ? -1 : 1, y ? -1 : 1, z ? -1 : 1);
			vertex.normal.mul(x ? -1 : 1, y ? -1 : 1, z ? -1 : 1);
		});
		if (x ^ y ^ z) {
			faces.forEach(Face::flip);
		}
	}

	public void applyUVMirror(boolean u, boolean v) {
		vertices.forEach(vertex -> {
			if (u) {
				vertex.u = 1 - vertex.u;
			}
			if (v) {
				vertex.v = 1 - vertex.v;
			}
		});
	}
}
