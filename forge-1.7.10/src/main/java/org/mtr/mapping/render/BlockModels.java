package org.mtr.mapping.render;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.mtr.mapping.holder.BlockAbstractMapping;
import org.mtr.mapping.holder.BlockColorProvider;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockRenderView;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.impl.StateData;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The models, render layers and colors of all blocks in the mod.
 */
public final class BlockModels {

	private static final int WHITE = 0xFFFFFF;
	private static final int RENDER_TYPE = RenderingRegistry.getNextAvailableRenderId();
	private static final Map<Block, List<List<BakedModel>>> MODELS = new HashMap<>();
	private static final Map<Block, RenderLayerData> RENDER_LAYERS = new HashMap<>();
	private static final Map<Block, BlockColorProvider> COLORS = new HashMap<>();

	private BlockModels() {
	}

	public static int getRenderType(@Nullable Block block) {
		return RENDER_TYPE;
	}

	public static boolean isTranslucent(Block block) {
		final RenderLayerData renderLayer = RENDER_LAYERS.get(block);
		return renderLayer != null && renderLayer.translucent();
	}

	public static void registerRenderLayer(Block block, RenderLayerData renderLayer) {
		RENDER_LAYERS.put(block, renderLayer);
	}

	public static void registerColor(Block block, BlockColorProvider blockColorProvider) {
		COLORS.put(block, blockColorProvider);
	}

	public static void registerIcons(BlockAbstractMapping block, IIconRegister iconRegister) {
		MODELS.put(block, BlockStateModels.read(block.getIdentifier().data, block.getStateDefinition(), new TextureRegister(iconRegister)));
	}

	/**
	 * @return all parts of the model, empty if the block does not have a model
	 */
	public static List<BakedModel> getModels(StateData state) {
		final List<List<BakedModel>> models = MODELS.get(state.block);
		return models == null || state.index >= models.size() ? Collections.emptyList() : models.get(state.index);
	}

	public static IIcon getParticleIcon(StateData state) {
		for (final BakedModel bakedModel : getModels(state)) {
			if (bakedModel.particleIcon() != null) {
				return bakedModel.particleIcon();
			}
		}
		return ((TextureMap) Minecraft.getMinecraft().getTextureManager().getTexture(TextureMap.locationBlocksTexture)).getAtlasSprite("missingno");
	}

	public static int getColor(BlockState state, @Nullable IBlockAccess world, @Nullable BlockPos pos, int tintIndex) {
		final BlockColorProvider blockColorProvider = COLORS.get(state.data.block);
		return blockColorProvider == null ? WHITE : blockColorProvider.getColor2(state, world == null ? null : new BlockRenderView(world), pos, tintIndex) & WHITE;
	}
}
