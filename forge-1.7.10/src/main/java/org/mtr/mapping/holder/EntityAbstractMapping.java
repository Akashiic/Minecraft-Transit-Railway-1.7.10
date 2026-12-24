package org.mtr.mapping.holder;

import net.minecraft.nbt.NBTTagCompound;

public abstract class EntityAbstractMapping extends net.minecraft.entity.Entity {

	private final EntityType<?> type;

	public EntityAbstractMapping(EntityType<?> type, World world) {
		super(world.data);
		this.type = type;
	}

	public final EntityType<?> getType2() {
		return type;
	}

	/**
	 * @return the interpolated position of the eyes
	 */
	public Vector3d getCameraPosVec2(float tickDelta) {
		return new Vector3d(
				lastTickPosX + (posX - lastTickPosX) * tickDelta,
				lastTickPosY + (posY - lastTickPosY) * tickDelta + getEyeHeight(),
				lastTickPosZ + (posZ - lastTickPosZ) * tickDelta
		);
	}

	public World getEntityWorld2() {
		return new World(worldObj);
	}

	public Vector3d getPos2() {
		return new Vector3d(posX, posY, posZ);
	}

	public void kill2() {
		super.setDead();
	}

	public void tick2() {
		super.onUpdate();
	}

	protected abstract void initDataTracker2();

	@Override
	public final void onUpdate() {
		tick2();
	}

	@Override
	protected final void entityInit() {
		initDataTracker2();
	}

	@Override
	protected final void readEntityFromNBT(NBTTagCompound nbt) {
	}

	@Override
	protected final void writeEntityToNBT(NBTTagCompound nbt) {
	}
}
