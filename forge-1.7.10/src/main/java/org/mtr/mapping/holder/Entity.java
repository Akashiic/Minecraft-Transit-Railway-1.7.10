package org.mtr.mapping.holder;

import org.mtr.mapping.impl.WorldUtilities;
import org.mtr.mapping.impl.PlayerIdentity;
import org.mtr.mapping.tool.HolderBase;

import java.util.UUID;

public class Entity extends HolderBase<net.minecraft.entity.Entity> {

	public Entity(net.minecraft.entity.Entity data) {
		super(data);
	}

	public void addVelocity(double x, double y, double z) {
		data.addVelocity(x, y, z);
	}

	public BlockPos getBlockPos() {
		return new BlockPos(WorldUtilities.getBlockPosition(data));
	}

	public Vector3d getPos() {
		return new Vector3d(getX(), getY(), getZ());
	}

	public UUID getUuid() {
		return PlayerIdentity.getUuid(data);
	}

	public double getX() {
		return data.posX;
	}

	public double getY() {
		return WorldUtilities.getFeetY(data);
	}

	public double getZ() {
		return data.posZ;
	}
}
