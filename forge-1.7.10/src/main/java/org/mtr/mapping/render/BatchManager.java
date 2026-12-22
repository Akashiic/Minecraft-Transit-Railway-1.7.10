package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.mtr.mapping.mapper.OptimizedModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws many meshes with as few state changes as possible.
 */
public final class BatchManager {

	private final Map<MaterialProperties, List<RenderCall>> opaqueBatches = new LinkedHashMap<>();
	private final Map<MaterialProperties, List<RenderCall>> glowingBatches = new LinkedHashMap<>();
	private final Map<MaterialProperties, List<RenderCall>> translucentBatches = new LinkedHashMap<>();

	private static final int FULL_LIGHT = 0xF000F0;
	private static final float ALPHA_THRESHOLD = 0.1F;

	/**
	 * @param color the RGBA color
	 */
	public void queue(UploadedMesh mesh, Matrix4f matrix, int color, int light) {
		final MaterialProperties materialProperties = mesh.materialProperties;
		final Map<MaterialProperties, List<RenderCall>> batches = materialProperties.isTranslucent() ? translucentBatches : materialProperties.shaderType == OptimizedModel.ShaderType.CUTOUT_GLOWING ? glowingBatches : opaqueBatches;
		batches.computeIfAbsent(materialProperties, key -> new ArrayList<>()).add(new RenderCall(
				mesh,
				matrix,
				materialProperties.color == null ? color : materialProperties.color,
				materialProperties.isGlowing() || materialProperties.isBright() ? FULL_LIGHT : light
		));
	}

	public void drawAll(boolean renderTranslucent) {
		if (!opaqueBatches.isEmpty() || !glowingBatches.isEmpty() || !translucentBatches.isEmpty()) {
			DrawState.begin();
			GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
			GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			GL11.glEnableClientState(GL11.GL_NORMAL_ARRAY);
			GL11.glEnable(GL12.GL_RESCALE_NORMAL);
			GL11.glEnable(GL11.GL_NORMALIZE);
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthFunc(GL11.GL_LEQUAL);
			GL11.glEnable(GL11.GL_CULL_FACE);
			GL11.glShadeModel(GL11.GL_SMOOTH);

			draw(opaqueBatches);
			draw(glowingBatches);
			if (renderTranslucent) {
				draw(translucentBatches);
			}

			GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
			GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
			GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
			GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
			GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
			DrawState.end();
		}

		opaqueBatches.clear();
		glowingBatches.clear();
		translucentBatches.clear();
	}

	private static void draw(Map<MaterialProperties, List<RenderCall>> batches) {
		batches.forEach((materialProperties, renderCalls) -> {
			Minecraft.getMinecraft().getTextureManager().bindTexture(materialProperties.getTexture().data);
			if (materialProperties.isGlowing()) {
				GL11.glDisable(GL11.GL_LIGHTING);
			} else {
				// The directions of the lights are transformed by the current matrix, which is only the rotation of the camera at this point
				RenderHelper.enableStandardItemLighting();
			}
			DrawState.setLightmap(!materialProperties.isGlowing());

			// Glowing textures with smooth edges are blended, but they still write to the depth buffer
			DrawState.setBlend(materialProperties.isTranslucent() || materialProperties.isGlowing());
			final boolean writeDepth = materialProperties.shaderType != OptimizedModel.ShaderType.TRANSLUCENT_GLOWING;
			GL11.glDepthMask(writeDepth);
			GL11.glEnable(GL11.GL_ALPHA_TEST);
			GL11.glAlphaFunc(GL11.GL_GREATER, writeDepth ? ALPHA_THRESHOLD : 0);
			renderCalls.forEach(renderCall -> renderCall.mesh.draw(renderCall.matrix, renderCall.color, renderCall.light));
		});
	}

	private record RenderCall(UploadedMesh mesh, Matrix4f matrix, int color, int light) {
	}
}
