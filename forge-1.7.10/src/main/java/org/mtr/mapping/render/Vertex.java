package org.mtr.mapping.render;

import org.joml.Vector3f;

import java.util.Objects;

public final class Vertex {

	public Vector3f position;
	public Vector3f normal;
	public float u;
	public float v;

	public Vertex() {
	}

	public Vertex(Vertex vertex) {
		position = new Vector3f(vertex.position);
		normal = new Vector3f(vertex.normal);
		u = vertex.u;
		v = vertex.v;
	}

	@Override
	public boolean equals(Object object) {
		return this == object || object instanceof Vertex vertex && position.equals(vertex.position) && normal.equals(vertex.normal) && u == vertex.u && v == vertex.v;
	}

	@Override
	public int hashCode() {
		return Objects.hash(position, normal, u, v);
	}
}
