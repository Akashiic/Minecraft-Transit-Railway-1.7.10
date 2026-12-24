package org.mtr.mapping.render;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;

import java.util.HashMap;
import java.util.Map;

/**
 * The renderer of all block entities in the mod. Minecraft 1.7.10 looks up renderers by class, but multiple types may have the same class.
 */
public final class BlockEntityRendererDispatcher extends TileEntitySpecialRenderer {

	private static final Map<ResourceLocation, BlockEntityRenderer<BlockEntityExtension>> RENDERERS = new HashMap<>();

	@SuppressWarnings("unchecked")
	public void register(ResourceLocation blockEntityType, BlockEntityRenderer<? extends BlockEntityExtension> renderer) {
		RENDERERS.put(blockEntityType, (BlockEntityRenderer<BlockEntityExtension>) renderer);
	}

	/**
	 * @return whether the block entity has to be rendered even if the block is not on the screen
	 */
	public static boolean rendersOutsideBoundingBox(BlockEntityExtension blockEntityExtension) {
		final BlockEntityRenderer<BlockEntityExtension> renderer = RENDERERS.get(blockEntityExtension.getType().data);
		return renderer != null && renderer.rendersOutsideBoundingBox2(blockEntityExtension);
	}

	@Override
	public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float tickDelta) {
		if (tileEntity instanceof BlockEntityExtension blockEntityExtension && tileEntity.getWorldObj() != null) {
			final BlockEntityRenderer<BlockEntityExtension> renderer = RENDERERS.get(blockEntityExtension.getType().data);
			if (renderer != null && renderer.isInRenderDistance(blockEntityExtension, new Vector3d(TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ))) {
				final int light = tileEntity.getWorldObj().getLightBrightnessForSkyBlocks(tileEntity.xCoord, tileEntity.yCoord, tileEntity.zCoord, 0);
				GraphicsHolder.createForWorld(x, y, z, graphicsHolder -> renderer.render(blockEntityExtension, tickDelta, graphicsHolder, light, 0));
			}
		}
	}
}
