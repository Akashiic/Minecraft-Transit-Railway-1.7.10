package org.mtr.mapping.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.joml.Vector3f;
import org.mtr.mapping.holder.BlockAbstractMapping;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockRenderType;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.WorldUtilities;

import java.util.List;

/**
 * Renders the models of all blocks in the mod as a part of the chunk.
 */
public final class BlockModelRenderer implements ISimpleBlockRenderingHandler {

	@Override
	public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int renderType, RenderBlocks renderBlocks) {
		if (!(block instanceof BlockAbstractMapping blockAbstractMapping)) {
			return false;
		}
		final StateData stateData = WorldUtilities.getState(world, x, y, z);
		if (stateData.block != blockAbstractMapping.getPrimaryBlock()) {
			return false;
		}
		final BlockState state = new BlockState(stateData);
		if (blockAbstractMapping.getPrimaryBlock().getRenderType2(state) != BlockRenderType.MODEL) {
			return false;
		}

		final List<BakedModel> bakedModels = BlockModels.getModels(stateData);
		if (bakedModels.isEmpty()) {
			return false;
		}

		final Tessellator tessellator = Tessellator.instance;
		final BlockLight[] blockLights = new BlockLight[Direction.values().length * 2];
		final byte[] visibleSides = new byte[Direction.values().length];
		final boolean isSmoothLighting = Minecraft.isAmbientOcclusionEnabled() && block.getLightValue(world, x, y, z) == 0;
		boolean hasRendered = false;

		for (final BakedModel bakedModel : bakedModels) {
			for (final BakedQuad quad : bakedModel.quads()) {
				if (quad.cullFace() != null && !renderBlocks.renderAllFaces) {
					final int side = quad.cullFace().ordinal();
					if (visibleSides[side] == 0) {
						visibleSides[side] = (byte) (isSideVisible(world, x, y, z, blockAbstractMapping.getPrimaryBlock(), state, quad.cullFace()) ? 1 : 2);
					}
					if (visibleSides[side] == 2) {
						continue;
					}
				}

				final Direction direction = quad.direction();
				final boolean isLitFromOutside = quad.isOnSide() || blockAbstractMapping.isOpaqueFullCube(stateData);
				final float shade = quad.getShade();
				final int color = quad.tintIndex() < 0 || renderBlocks.hasOverrideBlockTexture() ? 0xFFFFFF : BlockModels.getColor(state, world, new BlockPos(x, y, z), quad.tintIndex());
				final BlockLight blockLight;

				if (isSmoothLighting && bakedModel.ambientOcclusion()) {
					final int index = direction.ordinal() * 2 + (isLitFromOutside ? 1 : 0);
					if (blockLights[index] == null) {
						blockLights[index] = new BlockLight(world, x, y, z, direction, isLitFromOutside);
					}
					blockLight = blockLights[index];
				} else {
					blockLight = null;
					tessellator.setBrightness(isLitFromOutside ? BlockLight.getLight(world, x + direction.getOffsetX(), y + direction.getOffsetY(), z + direction.getOffsetZ()) : BlockLight.getLight(world, x, y, z));
				}

				renderQuad(tessellator, quad, x, y, z, color, shade, blockLight, renderBlocks);
				hasRendered = true;
			}
		}

		return hasRendered;
	}

	@Override
	public void renderInventoryBlock(Block block, int metadata, int renderType, RenderBlocks renderBlocks) {
		if (block instanceof BlockAbstractMapping) {
			final StateData state = StateData.get(block, metadata);
			ItemModelRenderer.draw(BlockModels.getModels(state), tintIndex -> BlockModels.getColor(new BlockState(state), null, null, tintIndex), -0.5F);
		}
	}

	@Override
	public boolean shouldRender3DInInventory(int renderType) {
		return true;
	}

	@Override
	public int getRenderId() {
		return BlockModels.getRenderType(null);
	}

	private static void renderQuad(Tessellator tessellator, BakedQuad quad, int x, int y, int z, int color, float shade, BlockLight blockLight, RenderBlocks renderBlocks) {
		final boolean isOverridden = renderBlocks.hasOverrideBlockTexture();
		final IIcon icon = isOverridden ? renderBlocks.overrideBlockTexture : quad.icon();
		for (int i = 0; i < 4; i++) {
			final float[] position = quad.positions()[i];
			final float[] uv = isOverridden ? ModelBaker.projectOnSide(quad.direction(), new Vector3f(position)) : quad.uvs()[i];
			float brightness = shade;
			if (blockLight != null) {
				brightness *= blockLight.getAmbientOcclusion(position);
				tessellator.setBrightness(blockLight.getLight(position));
			}
			tessellator.setColorOpaque((int) ((color >> 16 & 0xFF) * brightness), (int) ((color >> 8 & 0xFF) * brightness), (int) ((color & 0xFF) * brightness));
			tessellator.addVertexWithUV(x + position[0], y + position[1], z + position[2], icon.getInterpolatedU(uv[0]), icon.getInterpolatedV(uv[1]));
		}
	}

	private static boolean isSideVisible(IBlockAccess world, int x, int y, int z, BlockAbstractMapping block, BlockState state, Direction direction) {
		final int neighborX = x + direction.getOffsetX();
		final int neighborY = y + direction.getOffsetY();
		final int neighborZ = z + direction.getOffsetZ();
		final Block neighborBlock = world.getBlock(neighborX, neighborY, neighborZ);

		if (neighborBlock instanceof BlockAbstractMapping neighborBlockAbstractMapping) {
			final StateData neighborState = WorldUtilities.getState(world, neighborX, neighborY, neighborZ);
			final BlockAbstractMapping neighborPrimaryBlock = neighborBlockAbstractMapping.getPrimaryBlock();
			if (block.isSideInvisible2(state, new BlockState(neighborState), direction)) {
				return false;
			} else if (neighborPrimaryBlock.isOpaqueFullCube(neighborState)) {
				return false;
			} else {
				return !neighborPrimaryBlock.canOcclude() || !neighborPrimaryBlock.getCullingShape2(new BlockState(neighborState), new BlockView(world), new BlockPos(neighborX, neighborY, neighborZ)).data.coversSide(direction.getOpposite());
			}
		} else {
			return !block.isSideInvisible2(state, new BlockState(WorldUtilities.getState(world, neighborX, neighborY, neighborZ)), direction) && !neighborBlock.isOpaqueCube();
		}
	}
}
