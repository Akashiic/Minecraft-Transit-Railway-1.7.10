package org.mtr.mapping.render;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The renderer of all block entities in the mod. Minecraft 1.7.10 looks up renderers by class, but multiple types may have the same class.
 */
public final class BlockEntityRendererDispatcher extends TileEntitySpecialRenderer {

	private static final Map<ResourceLocation, BlockEntityRenderer<BlockEntityExtension>> RENDERERS = new HashMap<>();
	private static final List<BlockEntityExtension> RENDERED_BLOCK_ENTITIES = new ArrayList<>();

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
		// See renderShadows
		if (tileEntity instanceof BlockEntityExtension blockEntityExtension && !ShaderMod.isRenderingShadows()) {
			if (ShaderMod.isInstalled()) {
				RENDERED_BLOCK_ENTITIES.add(blockEntityExtension);
			}
			render(blockEntityExtension, x, y, z, tickDelta, new Vector3d(TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ));
		}
	}

	static void beginFrame() {
		RENDERED_BLOCK_ENTITIES.clear();
	}

	/**
	 * Most block entities only schedule what has to be drawn, and the entity for rendering draws it the next time. With a shader pack, that is alternately for the shadows and for the screen.
	 * This only works if all block entities are rendered every time, same as in newer versions, but Angelica leaves most of them out of the shadows. So the ones on the screen are rendered here instead.
	 */
	static void renderShadows(Vector3d cameraPosition, float tickDelta) {
		RENDERED_BLOCK_ENTITIES.forEach(blockEntityExtension -> {
			if (!blockEntityExtension.isInvalid()) {
				render(blockEntityExtension, blockEntityExtension.xCoord - cameraPosition.getXMapped(), blockEntityExtension.yCoord - cameraPosition.getYMapped(), blockEntityExtension.zCoord - cameraPosition.getZMapped(), tickDelta, cameraPosition);
			}
		});
	}

	private static void render(BlockEntityExtension blockEntityExtension, double x, double y, double z, float tickDelta, Vector3d cameraPosition) {
		final World world = blockEntityExtension.getWorldObj();
		if (world != null) {
			final BlockEntityRenderer<BlockEntityExtension> renderer = RENDERERS.get(blockEntityExtension.getType().data);
			if (renderer != null && renderer.isInRenderDistance(blockEntityExtension, cameraPosition)) {
				final int light = world.getLightBrightnessForSkyBlocks(blockEntityExtension.xCoord, blockEntityExtension.yCoord, blockEntityExtension.zCoord, 0);
				GraphicsHolder.createForWorld(x, y, z, graphicsHolder -> renderer.render(blockEntityExtension, tickDelta, graphicsHolder, light, 0));
			}
		}
	}
}
