package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.tool.DummyClass;

import java.nio.FloatBuffer;

/**
 * Sets up OpenGL for rendering in the world and restores the previous state afterwards.
 */
public final class DrawState {

	private static int attributeDepth;
	private static int matrixDepth;

	private static final int ATTRIBUTES = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT | GL11.GL_POLYGON_BIT | GL11.GL_LINE_BIT;
	private static final float ALPHA_THRESHOLD = 0.1F;
	private static final float MIN_LINE_WIDTH = 2.5F;
	private static final int LINE_WIDTH_REFERENCE = 1920;
	private static final float LINE_OFFSET = -1;

	private static final Vector3f LIGHT_0 = new Vector3f(0.2F, 1, -0.7F).normalize();
	private static final Vector3f LIGHT_1 = new Vector3f(-0.2F, 1, 0.7F).normalize();
	private static final Vector3f NETHER_LIGHT_1 = new Vector3f(-0.2F, -1, 0.7F).normalize();
	private static final FloatBuffer NETHER_LIGHT_BUFFER = BufferUtils.createFloatBuffer(4);
	private static final float AMBIENT_LIGHT = 0.4F;
	private static final float DIFFUSE_LIGHT = 0.6F;

	private DrawState() {
	}

	public static void begin() {
		GL11.glPushAttrib(ATTRIBUTES);
		attributeDepth++;
	}

	public static void end() {
		GL11.glPopAttrib();
		attributeDepth--;
	}

	public static void pushMatrix() {
		GL11.glPushMatrix();
		matrixDepth++;
	}

	public static void popMatrix() {
		GL11.glPopMatrix();
		matrixDepth--;
	}

	/**
	 * Draws something and logs any exception. If an exception was thrown between the start and the end of a shape, everything that is still open is closed. Otherwise, the game would crash as soon as anything else is drawn.
	 */
	public static void runSafe(Runnable runnable) {
		final int oldAttributeDepth = attributeDepth;
		final int oldMatrixDepth = matrixDepth;
		try {
			runnable.run();
		} catch (Exception e) {
			DummyClass.logException(e);
			try {
				Tessellator.instance.draw();
			} catch (IllegalStateException ignored) {
				// No shape was open
			}
			while (matrixDepth > oldMatrixDepth) {
				popMatrix();
			}
			while (attributeDepth > oldAttributeDepth) {
				end();
			}
		}
	}

	public static void apply(RenderLayerData renderLayer) {
		final RenderLayerData.Type type = renderLayer.type();
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GL11.glEnable(GL11.GL_CULL_FACE);
		setLightmap(type.usesLightmap);

		if (type == RenderLayerData.Type.LINES) {
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			GL11.glDisable(GL11.GL_CULL_FACE);
			GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
			GL11.glPolygonOffset(LINE_OFFSET, LINE_OFFSET);
		} else {
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			Minecraft.getMinecraft().getTextureManager().bindTexture(renderLayer.texture() == null ? TextureMap.locationBlocksTexture : renderLayer.texture());
		}

		setBlend(renderLayer.translucent());
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glAlphaFunc(GL11.GL_GREATER, type == RenderLayerData.Type.BEACON_BEAM && renderLayer.translucent() ? 0 : ALPHA_THRESHOLD);
		GL11.glDepthMask(type != RenderLayerData.Type.BEACON_BEAM || !renderLayer.translucent());
	}

	/**
	 * @return the width in pixels
	 */
	static float getLineWidth() {
		return Math.max(MIN_LINE_WIDTH, (float) Display.getWidth() / LINE_WIDTH_REFERENCE * MIN_LINE_WIDTH);
	}

	public static void setBlend(boolean enabled) {
		if (enabled) {
			GL11.glEnable(GL11.GL_BLEND);
			OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		} else {
			GL11.glDisable(GL11.GL_BLEND);
		}
	}

	public static void setLightmap(boolean enabled) {
		OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		if (enabled) {
			GL11.glEnable(GL11.GL_TEXTURE_2D);
		} else {
			GL11.glDisable(GL11.GL_TEXTURE_2D);
		}
		OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	/**
	 * Uses the lights of Minecraft. The directions are transformed by the current matrix. In newer versions, models in the Nether are also lit from below.
	 */
	public static void enableModelLighting() {
		RenderHelper.enableStandardItemLighting();
		if (isNether()) {
			NETHER_LIGHT_BUFFER.clear();
			NETHER_LIGHT_BUFFER.put(NETHER_LIGHT_1.x).put(NETHER_LIGHT_1.y).put(NETHER_LIGHT_1.z).put(0).flip();
			GL11.glLight(GL11.GL_LIGHT1, GL11.GL_POSITION, NETHER_LIGHT_BUFFER);
		}
	}

	private static boolean isNether() {
		final WorldClient worldClient = Minecraft.getMinecraft().theWorld;
		return worldClient != null && worldClient.provider.isHellWorld;
	}

	/**
	 * Same formula as the vertex shaders of newer versions.
	 */
	public static float getDiffuseLight(Vector3f normal) {
		return Math.min(1, (Math.max(0, LIGHT_0.dot(normal)) + Math.max(0, (isNether() ? NETHER_LIGHT_1 : LIGHT_1).dot(normal))) * DIFFUSE_LIGHT + AMBIENT_LIGHT);
	}
}
