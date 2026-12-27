package org.mtr.mapping.holder;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import org.mtr.mapping.impl.BlockSettingsData;
import org.mtr.mapping.impl.CameraTrace;
import org.mtr.mapping.impl.IntPosition;
import org.mtr.mapping.impl.LootTables;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.StateDefinition;
import org.mtr.mapping.impl.StateProperty;
import org.mtr.mapping.impl.StatefulBlock;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.impl.VoxelShapeData;
import org.mtr.mapping.impl.WaterRestorer;
import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.mapper.BlockWithEntity;
import org.mtr.mapping.render.BlockModels;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A block with the interface of newer versions of Minecraft. All methods with a {@code 2} in their name are the ones of the newer version.
 * <br>
 * If there are too many states for one block ID, there are multiple instances of the block. Only the first one is known to the rest of the mod.
 */
public abstract class BlockAbstractMapping extends net.minecraft.block.Block implements StatefulBlock {

	private BlockState defaultState;
	private StateDefinition stateDefinition;
	private int blockIndex;
	private BlockAbstractMapping primaryBlock = this;
	private boolean[] opaqueStates;
	private boolean allStatesOpaque;
	private Identifier identifier;
	private final BlockSettingsData blockSettings;

	private static final double SMALLEST_COORDINATE = 1E-6;
	private static final int MAX_LIGHT_OPACITY = 255;

	public BlockAbstractMapping(BlockSettings blockSettings) {
		super(blockSettings.data.material());
		this.blockSettings = blockSettings.data;
		setHardness(blockSettings.data.strength());
		setStepSound(soundTypeStone);

		final List<HolderBase<?>> properties = new ArrayList<>();
		addBlockProperties(properties);
		final List<StateProperty<?>> newProperties = new ArrayList<>();
		properties.forEach(property -> newProperties.add((StateProperty<?>) property.data));
		stateDefinition = new StateDefinition(this, newProperties);
		defaultState = new BlockState(stateDefinition.getState(0));
	}

	public void addBlockProperties(List<HolderBase<?>> properties) {
	}

	/**
	 * Called for every instance of the block after the first one.
	 */
	public final void linkToPrimaryBlock(BlockAbstractMapping primaryBlock, int blockIndex) {
		this.primaryBlock = primaryBlock;
		this.blockIndex = blockIndex;
		stateDefinition = primaryBlock.stateDefinition;
		defaultState = primaryBlock.defaultState;
		stateDefinition.setBlock(blockIndex, this);
	}

	/**
	 * Called for the first instance after all blocks have been created. Properties that Minecraft 1.7.10 expects to be the same for all states are calculated here.
	 */
	public final void finishRegistration(Identifier identifier) {
		opaqueStates = new boolean[stateDefinition.getStateCount()];
		allStatesOpaque = true;
		boolean hasRandomTicks = false;
		for (int i = 0; i < opaqueStates.length; i++) {
			final BlockState state = new BlockState(stateDefinition.getState(i));
			opaqueStates[i] = blockSettings.opaque() && isFullCube(state);
			allStatesOpaque &= opaqueStates[i];
			hasRandomTicks |= hasRandomTicks2(state);
		}

		for (int i = 0; i < stateDefinition.getBlockCount(); i++) {
			final BlockAbstractMapping block = (BlockAbstractMapping) stateDefinition.getBlock(i);
			block.identifier = identifier;
			block.opaqueStates = opaqueStates;
			block.allStatesOpaque = allStatesOpaque;
			block.opaque = allStatesOpaque;
			block.lightOpacity = allStatesOpaque ? MAX_LIGHT_OPACITY : 0;
			block.setTickRandomly(hasRandomTicks);
			block.setBlockName(identifier.data.toString().replace(':', '.'));
			block.useNeighborBrightness = !allStatesOpaque;
		}
	}

	public final Identifier getIdentifier() {
		return identifier;
	}

	/**
	 * @return the instance that all interactions have to go to
	 */
	public final BlockAbstractMapping getPrimaryBlock() {
		return primaryBlock;
	}

	@Override
	public final StateDefinition getStateDefinition() {
		return stateDefinition;
	}

	@Override
	public final int getBlockIndex() {
		return blockIndex;
	}

	public final boolean isOpaqueFullCube(StateData state) {
		return opaqueStates != null && opaqueStates[state.index];
	}

	/**
	 * @return whether the block may hide the sides of the blocks around it
	 */
	public final boolean canOcclude() {
		return blockSettings.opaque();
	}

	private boolean isFullCube(BlockState state) {
		try {
			return getCullingShape2(state, new BlockView(EmptyBlockAccess.INSTANCE), new BlockPos(0, 0, 0)).data.isFullCube();
		} catch (Exception ignored) {
			// The shape depends on the world
			return false;
		}
	}

	private BlockState getState(IBlockAccess world, int x, int y, int z) {
		final StateData state = WorldUtilities.getState(world, x, y, z);
		// Other mods may ask for this block at a position where it does not exist
		return state.block == primaryBlock ? new BlockState(state) : defaultState;
	}

	private VoxelShapeData getOutline(IBlockAccess world, int x, int y, int z) {
		return primaryBlock.getOutlineShape2(getState(world, x, y, z), new BlockView(world), new BlockPos(x, y, z), ShapeContext.absent()).data;
	}

	private VoxelShapeData getCollision(IBlockAccess world, int x, int y, int z, @Nullable net.minecraft.entity.Entity entity) {
		return primaryBlock.getCollisionShape2(getState(world, x, y, z), new BlockView(world), new BlockPos(x, y, z), entity == null ? ShapeContext.absent() : new ShapeContext(entity)).data;
	}

	// Methods of newer versions

	@Nonnull
	public Item asItem2() {
		return new Item(net.minecraft.item.Item.getItemFromBlock(primaryBlock));
	}

	@Nonnull
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return VoxelShapes.fullCube();
	}

	@Nonnull
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}

	@Nonnull
	public VoxelShape getCameraCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getCollisionShape2(state, world, pos, context);
	}

	@Nonnull
	public VoxelShape getCullingShape2(BlockState state, BlockView world, BlockPos pos) {
		return getOutlineShape2(state, world, pos, ShapeContext.absent());
	}

	public final BlockState getDefaultState2() {
		return defaultState;
	}

	public final void setDefaultState2(BlockState state) {
		defaultState = state;
	}

	@Nullable
	public BlockState getPlacementState2(ItemPlacementContext context) {
		return getDefaultState2();
	}

	@Nonnull
	public FluidState getFluidState2(BlockState state) {
		return new FluidState(net.minecraft.init.Blocks.air);
	}

	@Nonnull
	public BlockState getStateForNeighborUpdate2(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		return state;
	}

	public void neighborUpdate2(BlockState state, World world, BlockPos pos, Block block, BlockPos fromPos, boolean notify) {
	}

	@Nonnull
	public String getTranslationKey2() {
		return String.format("block.%s.%s", primaryBlock.identifier.getNamespace(), primaryBlock.identifier.getPath());
	}

	@Nonnull
	public BlockRenderType getRenderType2(BlockState state) {
		return BlockRenderType.MODEL;
	}

	public boolean isSideInvisible2(BlockState state, BlockState neighborState, Direction direction) {
		return false;
	}

	public boolean isTranslucent2(BlockState state, BlockView world, BlockPos pos) {
		return !isOpaqueFullCube(state.data);
	}

	public float getAmbientOcclusionLightLevel2(BlockState state, BlockView world, BlockPos pos) {
		return getCollisionShape2(state, world, pos, ShapeContext.absent()).data.isFullCube() ? 0.2F : 1;
	}

	public boolean emitsRedstonePower2(BlockState state) {
		return false;
	}

	public int getWeakRedstonePower2(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return 0;
	}

	public int getStrongRedstonePower2(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return 0;
	}

	public boolean hasRandomTicks2(BlockState state) {
		return false;
	}

	public void randomTick2(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		scheduledTick2(state, world, pos, random);
	}

	public void scheduledTick2(BlockState state, ServerWorld world, BlockPos pos, Random random) {
	}

	public void randomDisplayTick2(BlockState state, World world, BlockPos pos, Random random) {
	}

	public void onEntityCollision2(BlockState state, World world, BlockPos pos, Entity entity) {
	}

	public void onPlaced2(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
	}

	@Nonnull
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return ActionResult.PASS;
	}

	public void onBreak2(World world, BlockPos pos, BlockState state, PlayerEntity player) {
	}

	/**
	 * @param context the context of a block that is about to be placed at the same position
	 */
	public boolean canReplaceState(BlockState state, ItemPlacementContext context) {
		return false;
	}

	@Nonnull
	public ItemStack getPickStack2(BlockView world, BlockPos pos, BlockState state) {
		final net.minecraft.item.Item item = asItem2().data;
		return new ItemStack(item == null ? null : new net.minecraft.item.ItemStack(item));
	}

	// Methods of Minecraft 1.7.10

	@Override
	public final boolean isAssociatedBlock(net.minecraft.block.Block other) {
		return other instanceof BlockAbstractMapping blockAbstractMapping && blockAbstractMapping.primaryBlock == primaryBlock;
	}

	@Override
	public final boolean isOpaqueCube() {
		return allStatesOpaque;
	}

	@Override
	public final boolean renderAsNormalBlock() {
		return allStatesOpaque;
	}

	@Override
	public final boolean isNormalCube() {
		return allStatesOpaque && !canProvidePower();
	}

	@Override
	public final boolean isNormalCube(IBlockAccess world, int x, int y, int z) {
		return isOpaqueFullCube(getState(world, x, y, z).data) && !canProvidePower();
	}

	@Override
	public final boolean isBlockNormalCube() {
		return blockMaterial.blocksMovement() && allStatesOpaque;
	}

	@Override
	public final int getLightOpacity(IBlockAccess world, int x, int y, int z) {
		return isOpaqueFullCube(getState(world, x, y, z).data) ? MAX_LIGHT_OPACITY : 0;
	}

	@Override
	public final int getLightValue(IBlockAccess world, int x, int y, int z) {
		return blockSettings.luminanceFunction().applyAsInt(getState(world, x, y, z));
	}

	@Override
	public final boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
		return side != ForgeDirection.UNKNOWN && getCollision(world, x, y, z, null).coversSide(Direction.fromSide(side.ordinal()));
	}

	@Override
	public final boolean isBlockSolid(IBlockAccess world, int x, int y, int z, int side) {
		return isSideSolid(world, x, y, z, ForgeDirection.getOrientation(side));
	}

	@Override
	public final void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
		final AxisAlignedBB bounds = getOutline(world, x, y, z).getBounds(0, 0, 0);
		if (bounds == null) {
			setBlockBounds(0, 0, 0, 0, 0, 0);
		} else {
			setBlockBounds((float) bounds.minX, (float) bounds.minY, (float) bounds.minZ, (float) bounds.maxX, (float) bounds.maxY, (float) bounds.maxZ);
		}
	}

	@Override
	public final void setBlockBoundsForItemRender() {
		setBlockBounds(0, 0, 0, 1, 1, 1);
	}

	@Override
	public final void addCollisionBoxesToList(net.minecraft.world.World world, int x, int y, int z, AxisAlignedBB mask, List<AxisAlignedBB> list, @Nullable net.minecraft.entity.Entity entity) {
		getCollision(world, x, y, z, entity).getBoxes(x, y, z).forEach(box -> {
			if (mask.intersectsWith(box)) {
				list.add(box);
			}
		});
	}

	@Nullable
	@Override
	public final AxisAlignedBB getCollisionBoundingBoxFromPool(net.minecraft.world.World world, int x, int y, int z) {
		return getCollision(world, x, y, z, null).getBounds(x, y, z);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final AxisAlignedBB getSelectedBoundingBoxFromPool(net.minecraft.world.World world, int x, int y, int z) {
		final AxisAlignedBB bounds = getOutline(world, x, y, z).getBounds(x, y, z);
		return bounds == null ? AxisAlignedBB.getBoundingBox(x, y, z, x + SMALLEST_COORDINATE, y + SMALLEST_COORDINATE, z + SMALLEST_COORDINATE) : bounds;
	}

	@Nullable
	@Override
	public final MovingObjectPosition collisionRayTrace(net.minecraft.world.World world, int x, int y, int z, Vec3 start, Vec3 end) {
		// The third person camera has its own shape, so that it can pass through blocks like platform doors
		final VoxelShapeData shape = CameraTrace.isActive() ? primaryBlock.getCameraCollisionShape2(getState(world, x, y, z), new BlockView(world), new BlockPos(x, y, z), ShapeContext.absent()).data : getOutline(world, x, y, z);
		return shape.rayTrace(x, y, z, start, end);
	}

	/**
	 * Newer versions don't show blocks without a configured colour on maps.
	 */
	@Override
	public final MapColor getMapColor(int metadata) {
		return MapColor.airColor;
	}

	@Override
	public final boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
		return getCollision(world, x, y, z, null).isEmpty();
	}

	@Override
	public final boolean onBlockActivated(net.minecraft.world.World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
		final MovingObjectPosition hit = new MovingObjectPosition(x, y, z, side, Vec3.createVectorHelper(x + hitX, y + hitY, z + hitZ));
		return primaryBlock.onUse2(getState(world, x, y, z), new World(world), new BlockPos(x, y, z), new PlayerEntity(player), Hand.MAIN_HAND, new BlockHitResult(hit)).isAccepted();
	}

	@Override
	public final void onBlockHarvested(net.minecraft.world.World world, int x, int y, int z, int metadata, EntityPlayer player) {
		primaryBlock.onBreak2(new World(world), new BlockPos(x, y, z), getState(world, x, y, z), new PlayerEntity(player));
	}

	@Override
	public final void onNeighborBlockChange(net.minecraft.world.World world, int x, int y, int z, net.minecraft.block.Block neighborBlock) {
		WorldUtilities.updateOwnShape(world, new IntPosition(x, y, z));
		final StateData state = WorldUtilities.getState(world, x, y, z);
		if (state.block == primaryBlock && !world.isRemote) {
			// The position of the neighbor is not known in this version
			primaryBlock.neighborUpdate2(new BlockState(state), new World(world), new BlockPos(x, y, z), new Block(neighborBlock), new BlockPos(x, y, z), false);
		}
	}

	@Override
	public final void updateTick(net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
		if (world instanceof net.minecraft.world.WorldServer worldServer) {
			final BlockState state = getState(world, x, y, z);
			// There is only one method for both kinds of ticks in this version
			if (primaryBlock.hasRandomTicks2(state)) {
				primaryBlock.randomTick2(state, new ServerWorld(worldServer), new BlockPos(x, y, z), new Random(random));
			} else {
				primaryBlock.scheduledTick2(state, new ServerWorld(worldServer), new BlockPos(x, y, z), new Random(random));
			}
		}
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final void randomDisplayTick(net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
		primaryBlock.randomDisplayTick2(getState(world, x, y, z), new World(world), new BlockPos(x, y, z), new Random(random));
	}

	@Override
	public final void onEntityCollidedWithBlock(net.minecraft.world.World world, int x, int y, int z, net.minecraft.entity.Entity entity) {
		primaryBlock.onEntityCollision2(getState(world, x, y, z), new World(world), new BlockPos(x, y, z), new Entity(entity));
	}

	@Override
	public final void onBlockPlacedBy(net.minecraft.world.World world, int x, int y, int z, @Nullable EntityLivingBase placer, net.minecraft.item.ItemStack itemStack) {
		primaryBlock.onPlaced2(new World(world), new BlockPos(x, y, z), getState(world, x, y, z), placer == null ? null : new LivingEntity(placer), new ItemStack(itemStack));
	}

	@Override
	public final boolean canProvidePower() {
		return primaryBlock.emitsRedstonePower2(defaultState);
	}

	@Override
	public final int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
		return primaryBlock.getWeakRedstonePower2(getState(world, x, y, z), new BlockView(world), new BlockPos(x, y, z), Direction.fromSide(side));
	}

	@Override
	public final int isProvidingStrongPower(IBlockAccess world, int x, int y, int z, int side) {
		return primaryBlock.getStrongRedstonePower2(getState(world, x, y, z), new BlockView(world), new BlockPos(x, y, z), Direction.fromSide(side));
	}

	@Override
	public final void breakBlock(net.minecraft.world.World world, int x, int y, int z, net.minecraft.block.Block block, int metadata) {
		// The new block is already there; the block entity stays if only the state has changed
		if (!isAssociatedBlock(world.getBlock(x, y, z))) {
			super.breakBlock(world, x, y, z, block, metadata);
			WaterRestorer.onBlockRemoved(world, x, y, z);
		}
	}

	@Override
	public final boolean hasTileEntity(int metadata) {
		return primaryBlock instanceof BlockWithEntity;
	}

	@Nullable
	@Override
	public final net.minecraft.tileentity.TileEntity createTileEntity(net.minecraft.world.World world, int metadata) {
		// The position is set afterwards
		return primaryBlock instanceof BlockWithEntity blockWithEntity ? blockWithEntity.createBlockEntity(new BlockPos(0, 0, 0), new BlockState(StateData.get(this, metadata))) : null;
	}

	/**
	 * The blocks of the mod can be mined by hand at full speed. The blocks have the material of anvils or iron, so the normal calculation would treat them as needing a pickaxe.
	 */
	@Override
	public float getPlayerRelativeBlockHardness(EntityPlayer player, net.minecraft.world.World world, int x, int y, int z) {
		final float hardness = getBlockHardness(world, x, y, z);
		return hardness < 0 ? 0 : player.getBreakSpeed(this, false, world.getBlockMetadata(x, y, z), x, y, z) / hardness / 30;
	}

	@Override
	public final boolean canHarvestBlock(EntityPlayer player, int metadata) {
		return true;
	}

	@Override
	public final ArrayList<net.minecraft.item.ItemStack> getDrops(net.minecraft.world.World world, int x, int y, int z, int metadata, int fortune) {
		return LootTables.getDrops(identifier, StateData.get(this, metadata), world.rand);
	}

	@Override
	protected final boolean canSilkHarvest() {
		return false;
	}

	@Nullable
	@Override
	public final net.minecraft.item.Item getItemDropped(int metadata, java.util.Random random, int fortune) {
		return net.minecraft.item.Item.getItemFromBlock(primaryBlock);
	}

	@Override
	public final net.minecraft.item.ItemStack getPickBlock(MovingObjectPosition target, net.minecraft.world.World world, int x, int y, int z, EntityPlayer player) {
		return primaryBlock.getPickStack2(new BlockView(world), new BlockPos(x, y, z), getState(world, x, y, z)).data;
	}

	@Override
	public final String getUnlocalizedName() {
		return identifier == null ? super.getUnlocalizedName() : primaryBlock.getTranslationKey2();
	}

	@Override
	public final String getLocalizedName() {
		return TextData.translate(getUnlocalizedName());
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final void getSubBlocks(net.minecraft.item.Item item, CreativeTabs creativeTab, List<net.minecraft.item.ItemStack> list) {
		if (primaryBlock == this) {
			list.add(new net.minecraft.item.ItemStack(item));
		}
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final int getRenderType() {
		return BlockModels.getRenderType(primaryBlock);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final int getRenderBlockPass() {
		return BlockModels.isTranslucent(primaryBlock) ? 1 : 0;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final void registerBlockIcons(IIconRegister iconRegister) {
		if (primaryBlock == this) {
			BlockModels.registerIcons(this, iconRegister);
		}
	}

	/**
	 * Only used for particles, the block itself is rendered with its model.
	 */
	@SideOnly(Side.CLIENT)
	@Override
	public final IIcon getIcon(int side, int metadata) {
		return BlockModels.getParticleIcon(StateData.get(this, metadata));
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final int colorMultiplier(IBlockAccess world, int x, int y, int z) {
		return BlockModels.getColor(getState(world, x, y, z), world, new BlockPos(x, y, z), 0);
	}
}
