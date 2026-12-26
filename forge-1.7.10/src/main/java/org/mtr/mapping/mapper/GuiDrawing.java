package org.mtr.mapping.mapper;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.render.DrawState;
import org.mtr.mapping.tool.ColorHelper;
import org.mtr.mapping.tool.DummyClass;

/**
 * Draws shapes on the screen. OpenGL transforms them with the same matrix as text: if they were transformed on the CPU instead, rounding could place a button slightly in front of its own text, which would hide the text.
 */
public final class GuiDrawing extends DummyClass {

	private final GraphicsHolder graphicsHolder;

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
			Tessellator.instance.addVertex(x1, y1, 0);
			Tessellator.instance.addVertex(x2, y2, 0);
			Tessellator.instance.addVertex(x3, y3, 0);
			Tessellator.instance.addVertex(x4, y4, 0);
		});
	}

	public void finishDrawingRectangle() {
		end();
	}

	public void beginDrawingTexture(Identifier identifier) {
		DrawState.begin();
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		MinecraftClient.getInstance().getTextureManager().bindTexture(identifier);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		begin();
	}

	public void drawTexture(double x1, double y1, double x2, double y2, float u1, float v1, float u2, float v2) {
		Tessellator.instance.addVertexWithUV(x1, y1, 0, u1, v1);
		Tessellator.instance.addVertexWithUV(x1, y2, 0, u1, v2);
		Tessellator.instance.addVertexWithUV(x2, y2, 0, u2, v2);
		Tessellator.instance.addVertexWithUV(x2, y1, 0, u2, v1);
	}

	public void finishDrawingTexture() {
		end();
	}

	private void begin() {
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_CULL_FACE);
		DrawState.setBlend(true);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GL11.glColor4f(1, 1, 1, 1);
		GL11.glPushMatrix();
		graphicsHolder.matrixStack.applyToOpenGL();
		Tessellator.instance.startDrawingQuads();
	}

	private static void end() {
		Tessellator.instance.draw();
		GL11.glPopMatrix();
		DrawState.end();
	}
}
