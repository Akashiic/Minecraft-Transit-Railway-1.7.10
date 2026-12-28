package org.mtr.mapping.mapper;

import org.joml.Vector3f;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.render.AtlasManager;
import org.mtr.mapping.render.MaterialProperties;
import org.mtr.mapping.render.MatrixStack;
import org.mtr.mapping.render.ObjModelLoader;
import org.mtr.mapping.render.RawMesh;
import org.mtr.mapping.render.UploadedMesh;
import org.mtr.mapping.render.Vertex;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A model that is stored on the graphics card and drawn with {@link OptimizedRenderer}.
 */
public final class OptimizedModel extends DummyClass {

	final List<UploadedMesh> uploadedMeshes = new ArrayList<>();

	private static final AtlasManager ATLAS_MANAGER = new AtlasManager();

	private OptimizedModel(Collection<RawMesh> rawMeshes) {
		rawMeshes.stream().filter(rawMesh -> !rawMesh.faces.isEmpty()).forEach(rawMesh -> uploadedMeshes.add(rawMesh.upload()));
	}

	public OptimizedModel(OptimizedModel... optimizedModels) {
		for (final OptimizedModel optimizedModel : optimizedModels) {
			uploadedMeshes.addAll(optimizedModel.uploadedMeshes);
		}
	}

	public static OptimizedModel fromMaterialGroups(Collection<MaterialGroup> materialGroups) {
		final Map<MaterialProperties, RawMesh> rawMeshes = new LinkedHashMap<>();
		materialGroups.forEach(materialGroup -> append(rawMeshes, materialGroup.rawMesh));
		return new OptimizedModel(rawMeshes.values());
	}

	public static OptimizedModel fromObjModels(Collection<ObjModel> objModels) {
		final Map<MaterialProperties, RawMesh> rawMeshes = new LinkedHashMap<>();
		objModels.forEach(objModel -> objModel.transformedMeshes.forEach(rawMesh -> {
			rawMesh.generateNormals();
			append(rawMeshes, rawMesh);
		}));
		return new OptimizedModel(rawMeshes.values());
	}

	private static void append(Map<MaterialProperties, RawMesh> rawMeshes, RawMesh rawMesh) {
		rawMeshes.computeIfAbsent(rawMesh.materialProperties, RawMesh::new).append(rawMesh);
	}

	private static void iterate(RawMesh rawMesh, VertexConsumer vertexConsumer) {
		rawMesh.vertices.forEach(vertex -> vertexConsumer.accept(vertex.position.x, vertex.position.y, vertex.position.z));
	}

	public void close() {
		uploadedMeshes.forEach(UploadedMesh::close);
	}

	public static final class MaterialGroup {

		private final RawMesh rawMesh;

		public MaterialGroup(ShaderType shaderType, Identifier texture) {
			rawMesh = new RawMesh(new MaterialProperties(shaderType, texture, null));
		}

		public void addCube(ModelPartExtension modelPart, double x, double y, double z, boolean flipped, int light) {
			final MatrixStack matrixStack = new MatrixStack();
			matrixStack.translate(x, y, z);
			if (flipped) {
				matrixStack.rotateY((float) Math.PI);
			}
			modelPart.render(matrixStack, (entry, vertexX, vertexY, vertexZ, u, v, normal) -> {
				final Vertex vertex = new Vertex();
				vertex.position = entry.pose().transformPosition(new Vector3f(vertexX, vertexY, vertexZ));
				vertex.normal = new Vector3f(normal);
				vertex.u = u;
				vertex.v = v;
				rawMesh.addVertex(vertex);
			});
		}

		/**
		 * Every cube has 24 vertices, in the order they were added.
		 */
		public void iterateVertices(VertexConsumer vertexConsumer) {
			iterate(rawMesh, vertexConsumer);
		}
	}

	public static final class ObjModel {

		private final float[] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
		private final List<RawMesh> rawMeshes;
		private final List<RawMesh> transformedMeshes = new ArrayList<>();

		private ObjModel(List<RawMesh> rawMeshes) {
			this.rawMeshes = rawMeshes;
			rawMeshes.forEach(rawMesh -> rawMesh.vertices.forEach(vertex -> {
				for (int i = 0; i < 3; i++) {
					bounds[i] = Math.min(bounds[i], vertex.position.get(i));
					bounds[i + 3] = Math.max(bounds[i + 3], vertex.position.get(i));
				}
			}));
		}

		public static Map<String, ObjModel> loadModel(String objString, Function<String, String> mtlResolver, Function<String, Identifier> textureResolver, @Nullable Identifier atlasIndex, boolean splitModel, boolean flipTextureV) {
			if (atlasIndex != null) {
				ATLAS_MANAGER.load(atlasIndex);
			}

			final Map<String, ObjModel> objModels = new HashMap<>();
			ObjModelLoader.loadModel(objString, mtlResolver, textureResolver, ATLAS_MANAGER, splitModel).forEach((key, rawMeshes) -> {
				rawMeshes.forEach(rawMesh -> {
					rawMesh.applyRotation(new Vector3f(1, 0, 0), 180);
					if (flipTextureV) {
						rawMesh.applyUVMirror(false, true);
					}
				});
				objModels.put(key, new ObjModel(rawMeshes));
			});
			return objModels;
		}

		public void addTransformation(ShaderType shaderType, double x, double y, double z, boolean flipped) {
			rawMeshes.forEach(rawMesh -> {
				final RawMesh newRawMesh = new RawMesh(shaderType, rawMesh);
				newRawMesh.applyTranslation((float) x, (float) y, (float) z);
				if (flipped) {
					newRawMesh.applyRotation(new Vector3f(0, 1, 0), 180);
				}
				transformedMeshes.add(newRawMesh);
			});
		}

		public void applyTranslation(double x, double y, double z) {
			rawMeshes.forEach(rawMesh -> rawMesh.applyTranslation((float) x, (float) y, (float) z));
		}

		public void applyRotation(double x, double y, double z) {
			rawMeshes.forEach(rawMesh -> {
				rawMesh.applyRotation(new Vector3f(1, 0, 0), (float) x);
				rawMesh.applyRotation(new Vector3f(0, 1, 0), (float) y);
				rawMesh.applyRotation(new Vector3f(0, 0, 1), (float) z);
			});
		}

		public void applyScale(double x, double y, double z) {
			rawMeshes.forEach(rawMesh -> rawMesh.applyScale((float) x, (float) y, (float) z));
		}

		public void applyMirror(boolean x, boolean y, boolean z) {
			rawMeshes.forEach(rawMesh -> rawMesh.applyMirror(x, y, z));
		}

		/**
		 * All vertices after {@link #addTransformation}.
		 */
		public void iterateVertices(VertexConsumer vertexConsumer) {
			transformedMeshes.forEach(rawMesh -> iterate(rawMesh, vertexConsumer));
		}

		public float getMinX() {
			return bounds[0];
		}

		public float getMinY() {
			return bounds[1];
		}

		public float getMinZ() {
			return bounds[2];
		}

		public float getMaxX() {
			return bounds[3];
		}

		public float getMaxY() {
			return bounds[4];
		}

		public float getMaxZ() {
			return bounds[5];
		}
	}

	@FunctionalInterface
	public interface VertexConsumer {
		void accept(float x, float y, float z);
	}

	public enum ShaderType {
		CUTOUT, TRANSLUCENT,
		CUTOUT_BRIGHT, TRANSLUCENT_BRIGHT,
		CUTOUT_GLOWING, TRANSLUCENT_GLOWING
	}
}
