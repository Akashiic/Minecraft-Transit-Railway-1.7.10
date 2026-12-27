package org.mtr.mapping.mapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Entity;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.OrderedText;
import org.mtr.mapping.holder.RenderLayer;
import org.mtr.mapping.holder.Vector3i;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.impl.TextSegment;
import org.mtr.mapping.render.DrawState;
import org.mtr.mapping.render.MatrixStack;
import org.mtr.mapping.render.TextRenderer;
import org.mtr.mapping.render.VertexConsumer;
import org.mtr.mapping.tool.ColorHelper;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class GraphicsHolder extends DummyClass {

	private int matrixPushes;
	final MatrixStack matrixStack;
	/**
	 * Only available when rendering in the world, not in a GUI.
	 */
	@Nullable
	final VertexConsumer vertexConsumer;

	private static final int DEFAULT_LIGHT = 0xF000F0;
	private static final VertexConsumer SHARED_VERTEX_CONSUMER = new VertexConsumer();
	private static final float TEXT_ALPHA_THRESHOLD = 0.1F;

	private GraphicsHolder(MatrixStack matrixStack, @Nullable VertexConsumer vertexConsumer) {
		this.matrixStack = matrixStack;
		this.vertexConsumer = vertexConsumer;
		push();
	}

	/**
	 * Use this when drawing in the world. The origin has to be the current origin of OpenGL.
	 */
	public static void createForWorld(double x, double y, double z, Consumer<GraphicsHolder> consumer) {
		final MatrixStack matrixStack = new MatrixStack();
		matrixStack.translate(x, y, z);
		createInstanceSafe(new GraphicsHolder(matrixStack, SHARED_VERTEX_CONSUMER), consumer);
		SHARED_VERTEX_CONSUMER.flush();
	}

	/**
	 * Use this when drawing on the screen.
	 */
	public static void createForGui(Consumer<GraphicsHolder> consumer) {
		createInstanceSafe(new GraphicsHolder(new MatrixStack(), null), consumer);
	}

	private static void createInstanceSafe(GraphicsHolder graphicsHolder, Consumer<GraphicsHolder> consumer) {
		DrawState.runSafe(() -> consumer.accept(graphicsHolder));

		while (graphicsHolder.matrixPushes > 0) {
			graphicsHolder.pop();
		}
	}

	public static int getDefaultLight() {
		return DEFAULT_LIGHT;
	}

	public void push() {
		matrixStack.push();
		matrixPushes++;
	}

	public void pop() {
		if (matrixPushes > 0) {
			matrixStack.pop();
			matrixPushes--;
		}
	}

	public void translate(double x, double y, double z) {
		matrixStack.translate(x, y, z);
	}

	public void scale(float x, float y, float z) {
		matrixStack.scale(x, y, z);
	}

	public void rotateXRadians(float angle) {
		matrixStack.rotateX(angle);
	}

	public void rotateYRadians(float angle) {
		matrixStack.rotateY(angle);
	}

	public void rotateZRadians(float angle) {
		matrixStack.rotateZ(angle);
	}

	public void rotateXDegrees(float angle) {
		matrixStack.rotateX((float) Math.toRadians(angle));
	}

	public void rotateYDegrees(float angle) {
		matrixStack.rotateY((float) Math.toRadians(angle));
	}

	public void rotateZDegrees(float angle) {
		matrixStack.rotateZ((float) Math.toRadians(angle));
	}

	public void drawText(MutableText mutableText, int x, int y, int color, boolean shadow, int light) {
		drawText(mutableText.data.getSegments(), x, y, color, shadow, light);
	}

	public void drawText(OrderedText orderedText, int x, int y, int color, boolean shadow, int light) {
		drawText(orderedText.data, x, y, color, shadow, light);
	}

	public void drawText(String text, int x, int y, int color, boolean shadow, int light) {
		drawText(TextData.literal(text).getSegments(), x, y, color, shadow, light);
	}

	private void drawText(List<TextSegment> segments, int x, int y, int color, boolean shadow, int light) {
		DrawState.begin();
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glAlphaFunc(GL11.GL_GREATER, TEXT_ALPHA_THRESHOLD);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		DrawState.setBlend(true);

		if (vertexConsumer != null) {
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthMask(true);
			DrawState.setLightmap(true);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		}

		DrawState.pushMatrix();
		matrixStack.applyToOpenGL();
		TextRenderer.draw(segments, x, y, color, shadow);
		DrawState.popMatrix();
		DrawState.end();
	}

	/**
	 * Draws text on the screen and hides everything outside of a rectangle.
	 */
	public void drawTextInside(MutableText mutableText, int x, int y, int color, int x1, int y1, int x2, int y2) {
		final Minecraft minecraft = Minecraft.getMinecraft();
		final int scale = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		try {
			GL11.glScissor(x1 * scale, minecraft.displayHeight - y2 * scale, Math.max(0, x2 - x1) * scale, Math.max(0, y2 - y1) * scale);
			drawText(mutableText, x, y, color, true, DEFAULT_LIGHT);
		} finally {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
		}
	}

	public void drawCenteredText(String text, int centerX, int y, int color) {
		drawText(text, centerX - getTextWidth(text) / 2, y, color, true, DEFAULT_LIGHT);
	}

	public void drawCenteredText(MutableText text, int centerX, int y, int color) {
		drawText(text, centerX - getTextWidth(text) / 2, y, color, true, DEFAULT_LIGHT);
	}

	public static int getTextWidth(MutableText mutableText) {
		return getTextWidth(mutableText.data.getSegments());
	}

	public static int getTextWidth(OrderedText orderedText) {
		return getTextWidth(orderedText.data);
	}

	public static int getTextWidth(String text) {
		return getTextWidth(TextData.literal(text).getSegments());
	}

	private static int getTextWidth(List<TextSegment> segments) {
		return (int) Math.ceil(TextRenderer.getWidth(segments));
	}

	public static List<OrderedText> wrapLines(MutableText mutableText, int width) {
		return TextRenderer.wrap(mutableText.data.getSegments(), width).stream().map(OrderedText::new).collect(Collectors.toList());
	}

	/**
	 * Always call before drawing lines or textures in the world.
	 */
	public void createVertexConsumer(RenderLayer renderLayer) {
		if (vertexConsumer != null) {
			vertexConsumer.begin(renderLayer.data);
		}
	}

	/**
	 * Always call {@link GraphicsHolder#createVertexConsumer(RenderLayer)} beforehand.
	 */
	public void drawLineInWorld(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
		if (vertexConsumer != null) {
			ColorHelper.unpackColor(color, (a, r, g, b) -> {
				vertexConsumer.vertex(matrixStack.peek(), x1, y1, z1, r, g, b, a, 0, 0, DEFAULT_LIGHT, null);
				vertexConsumer.vertex(matrixStack.peek(), x2, y2, z2, r, g, b, a, 0, 0, DEFAULT_LIGHT, null);
			});
		}
	}

	/**
	 * Always call {@link GraphicsHolder#createVertexConsumer(RenderLayer)} beforehand.
	 */
	public void drawTextureInWorld(float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float u1, float v1, float u2, float v2, Direction facing, int color, int light) {
		if (vertexConsumer != null) {
			ColorHelper.unpackColor(color, (a, r, g, b) -> {
				final MatrixStack.Entry entry = matrixStack.peek();
				final Vector3i vector = facing.getVector();
				final Vector3f normal = entry.transformNormal(vector.getX(), vector.getY(), vector.getZ());
				vertexConsumer.vertex(entry, x1, y1, z1, r, g, b, a, u1, v2, light, normal);
				vertexConsumer.vertex(entry, x2, y2, z2, r, g, b, a, u2, v2, light, normal);
				vertexConsumer.vertex(entry, x3, y3, z3, r, g, b, a, u2, v1, light, normal);
				vertexConsumer.vertex(entry, x4, y4, z4, r, g, b, a, u1, v1, light, normal);
			});
		}
	}

	public void renderEntity(Entity entity, double x, double y, double z, float yaw, float tickDelta, int light) {
		if (vertexConsumer != null) {
			DrawState.begin();
			// Same state as when Minecraft renders entities
			GL11.glDisable(GL11.GL_BLEND);
			GL11.glDepthMask(true);
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			GL11.glEnable(GL11.GL_ALPHA_TEST);
			GL11.glAlphaFunc(GL11.GL_GREATER, TEXT_ALPHA_THRESHOLD);
			DrawState.setLightmap(true);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
			RenderHelper.enableStandardItemLighting();
			GL11.glColor4f(1, 1, 1, 1);
			DrawState.pushMatrix();
			matrixStack.applyToOpenGL();
			// The position of players is at their eyes in this version
			EntityHelper.isRenderingHiddenPlayer = true;
			try {
				RenderManager.instance.renderEntityWithPosYaw(entity.data, x, y + entity.data.yOffset - (EntityHelper.isHidden(entity.data) ? EntityHelper.HIDDEN_PLAYER_OFFSET : 0), z, yaw, tickDelta);
			} finally {
				EntityHelper.isRenderingHiddenPlayer = false;
			}
			DrawState.popMatrix();
			DrawState.end();
		}
	}
}
