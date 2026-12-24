package org.mtr.mapping.mapper;

import net.minecraft.client.renderer.Tessellator;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.render.DrawState;
import org.mtr.mapping.tool.ColorHelper;
import org.mtr.mapping.tool.DummyClass;

public final class GuiDrawing extends DummyClass {

	private final GraphicsHolder graphicsHolder;
	private final Vector3f vector = new Vector3f();

	public GuiDrawing(GraphicsHolder graphicsHolder) {
		this.graphicsHolder = graphicsHolder;
	}

	public void beginDrawingRectangle() {
		DrawState.begin();
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		begin();
	}

	public void drawRectangle(double x1, double y1, double x2, double y2, int color) {
		drawRectangle(x1, y1, x1, y2, x2, y2, x2, y1, color);
	}

	public void drawRectangle(double x1, double y1, double x2, double y2, double x3, double y3, double x4, double y4, int color) {
		ColorHelper.unpackColor(color, (a, r, g, b) -> {
			Tessellator.instance.setColorRGBA(r, g, b, a);
			addVertex(x1, y1, 0, 0);
			addVertex(x2, y2, 0, 0);
			addVertex(x3, y3, 0, 0);
			addVertex(x4, y4, 0, 0);
		});
	}

	public void finishDrawingRectangle() {
		Tessellator.instance.draw();
		DrawState.end();
	}

	public void beginDrawingTexture(Identifier identifier) {
		DrawState.begin();
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		MinecraftClient.getInstance().getTextureManager().bindTexture(identifier);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		begin();
	}

	public void drawTexture(double x1, double y1, double x2, double y2, float u1, float v1, float u2, float v2) {
		addVertex(x1, y1, u1, v1);
		addVertex(x1, y2, u1, v2);
		addVertex(x2, y2, u2, v2);
		addVertex(x2, y1, u2, v1);
	}

	public void finishDrawingTexture() {
		Tessellator.instance.draw();
		DrawState.end();
	}

	private void addVertex(double x, double y, float u, float v) {
		final Matrix4f matrix = graphicsHolder.matrixStack.peek().pose();
		matrix.transformPosition((float) x, (float) y, 0, vector);
		Tessellator.instance.addVertexWithUV(vector.x, vector.y, vector.z, u, v);
	}

	private static void begin() {
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_CULL_FACE);
		DrawState.setBlend(true);
		GL11.glColor4f(1, 1, 1, 1);
		Tessellator.instance.startDrawingQuads();
	}
}
