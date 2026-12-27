package org.mtr.mapping.mapper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.mtr.mapping.holder.BlockEntityAbstractMapping;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.impl.NbtLimits;
import org.mtr.mapping.render.BlockEntityRendererDispatcher;

import javax.annotation.Nullable;

public abstract class BlockEntityExtension extends BlockEntityAbstractMapping {

	private final BlockEntityType<?> type;

	/**
	 * Most renderers draw way beyond the block.
	 */
	private static final int RENDER_BOX_EXPANSION = 16;
	private static final ClassValue<Boolean> HAS_TICK = new ClassValue<>() {
		@Override
		protected Boolean computeValue(Class<?> type) {
			try {
				return type.getMethod("blockEntityTick").getDeclaringClass() != BlockEntityExtension.class;
			} catch (ReflectiveOperationException e) {
				return true;
			}
		}
	};

	public BlockEntityExtension(BlockEntityType<?> type, @Nullable BlockPos blockPos, @Nullable BlockState state) {
		super(state);
		this.type = type;
	}

	public final BlockEntityType<?> getType() {
		return type;
	}

	@Override
	public final void writeToNBT(NBTTagCompound nbt) {
		// The superclass looks up the ID by class, but multiple types may have the same class
		nbt.setString("id", type.data.toString());
		nbt.setInteger("x", xCoord);
		nbt.setInteger("y", yCoord);
		nbt.setInteger("z", zCoord);
		writeCompoundTag(new CompoundTag(nbt));
	}

	@Override
	public final void readFromNBT(NBTTagCompound nbt) {
		super.readFromNBT(nbt);
		readCompoundTag(new CompoundTag(nbt));
	}

	public void writeCompoundTag(CompoundTag compoundTag) {
	}

	public void readCompoundTag(CompoundTag compoundTag) {
	}

	@Nullable
	@Override
	public final Packet getDescriptionPacket() {
		final NBTTagCompound nbt = new NBTTagCompound();
		writeCompoundTag(new CompoundTag(nbt));
		if (!NbtLimits.fitsIntoPacket(nbt)) {
			LogManager.getLogger("MinecraftMappings").warn("The data of the block entity [{}] at {}, {}, {} is too large to be sent to players", type.data, xCoord, yCoord, zCoord);
			return null;
		}
		return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, -1, nbt);
	}

	@Override
	public final void onDataPacket(NetworkManager networkManager, S35PacketUpdateTileEntity packet) {
		readCompoundTag(new CompoundTag(packet.func_148857_g()));
	}

	@Override
	public final boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMetadata, int newMetadata, World world, int x, int y, int z) {
		return !Block.isEqualTo(oldBlock, newBlock);
	}

	@Override
	public final boolean canUpdate() {
		return HAS_TICK.get(getClass());
	}

	@Override
	public final void updateEntity() {
		blockEntityTick();
	}

	public void blockEntityTick() {
	}

	@Override
	public void markDirty2() {
		super.markDirty2();
		if (worldObj != null && !worldObj.isRemote) {
			worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
		}
	}

	/**
	 * The renderer decides how far away the block entity is visible.
	 *
	 * @see org.mtr.mapping.mapper.BlockEntityRenderer#isInRenderDistance
	 */
	@SideOnly(Side.CLIENT)
	@Override
	public final double getMaxRenderDistanceSquared() {
		return Double.POSITIVE_INFINITY;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public final AxisAlignedBB getRenderBoundingBox() {
		return BlockEntityRendererDispatcher.rendersOutsideBoundingBox(this) ? INFINITE_EXTENT_AABB : AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1).expand(RENDER_BOX_EXPANSION, RENDER_BOX_EXPANSION, RENDER_BOX_EXPANSION);
	}
}
