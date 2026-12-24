package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Renders items that have a model with cuboids and hides items that are not visible in first person.
 */
public final class ItemModelRenderer implements IItemRenderer {

	private static final float SLOT_SIZE = 16;
	private static final float GUI_ROTATION_X = 30;
	private static final float GUI_ROTATION_Y = 225;
	private static final float GUI_SCALE = 0.625F;
	/**
	 * Keeps the model in front of the background, which is at the same depth.
	 */
	private static final float GUI_DEPTH = 20;

	@Override
	public boolean handleRenderType(ItemStack itemStack, ItemRenderType type) {
		return type != ItemRenderType.FIRST_PERSON_MAP && (ItemModels.getBakedModel(itemStack) != null || isHidden(type, itemStack));
	}

	/**
	 * Slots look like in newer versions, everything else looks like other blocks in this version.
	 */
	@Override
	public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack itemStack, ItemRendererHelper helper) {
		return helper != ItemRendererHelper.INVENTORY_BLOCK;
	}

	@Override
	public void renderItem(ItemRenderType type, ItemStack itemStack, Object... data) {
		final BakedModel bakedModel = ItemModels.getBakedModel(itemStack);
		if (bakedModel == null || isHidden(type, itemStack)) {
			return;
		}

		GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
		GL11.glPushMatrix();
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
		GL11.glEnable(GL11.GL_CULL_FACE);
		DrawState.setBlend(true);

		if (type == ItemRenderType.INVENTORY) {
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glTranslatef(SLOT_SIZE / 2, SLOT_SIZE / 2, GUI_DEPTH);
			// The model would be inside out if only one axis was mirrored
			GL11.glScalef(SLOT_SIZE, -SLOT_SIZE, SLOT_SIZE);
			GL11.glRotatef(GUI_ROTATION_X, 1, 0, 0);
			GL11.glRotatef(GUI_ROTATION_Y, 0, 1, 0);
			GL11.glScalef(GUI_SCALE, GUI_SCALE, GUI_SCALE);
		}

		draw(Collections.singletonList(bakedModel), tintIndex -> ItemModels.getColor(itemStack.getItem(), itemStack, tintIndex), type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY ? -0.5F : 0);
		GL11.glPopMatrix();
		GL11.glPopAttrib();
	}

	private static boolean isHidden(ItemRenderType type, ItemStack itemStack) {
		return type == ItemRenderType.EQUIPPED_FIRST_PERSON && ItemModels.isHiddenInFirstPerson(itemStack);
	}

	/**
	 * @param offset where the corner of the model is
	 */
	static void draw(List<BakedModel> bakedModels, IntUnaryOperator getColor, float offset) {
		final Tessellator tessellator = Tessellator.instance;
		tessellator.startDrawingQuads();
		for (final BakedModel bakedModel : bakedModels) {
			for (final BakedQuad quad : bakedModel.quads()) {
				final int color = quad.tintIndex() < 0 ? 0xFFFFFF : getColor.applyAsInt(quad.tintIndex());
				final float shade = quad.getShade();
				tessellator.setColorOpaque((int) ((color >> 16 & 0xFF) * shade), (int) ((color >> 8 & 0xFF) * shade), (int) ((color & 0xFF) * shade));
				tessellator.setNormal(quad.direction().getOffsetX(), quad.direction().getOffsetY(), quad.direction().getOffsetZ());
				for (int i = 0; i < 4; i++) {
					final float[] position = quad.positions()[i];
					tessellator.addVertexWithUV(position[0] + offset, position[1] + offset, position[2] + offset, quad.icon().getInterpolatedU(quad.uvs()[i][0]), quad.icon().getInterpolatedV(quad.uvs()[i][1]));
				}
			}
		}
		tessellator.draw();
	}
}
