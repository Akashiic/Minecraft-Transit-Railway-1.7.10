package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.entity.RenderManager;
import org.mtr.mapping.tool.HolderBase;

/**
 * There is no camera object in this version. The render manager has the interpolated position of the player for the current frame.
 */
public final class Camera extends HolderBase<RenderManager> {

	private static final int FRONT_VIEW = 2;

	public Camera(RenderManager data) {
		super(data);
	}

	public Vector3d getPos() {
		return new Vector3d(data.viewerPosX + ActiveRenderInfo.objectX, data.viewerPosY + ActiveRenderInfo.objectY, data.viewerPosZ + ActiveRenderInfo.objectZ);
	}

	public BlockPos getBlockPos() {
		final Vector3d position = getPos();
		return new BlockPos(MathHelper.floor(position.getXMapped()), MathHelper.floor(position.getYMapped()), MathHelper.floor(position.getZMapped()));
	}

	public float getYaw() {
		return data.playerViewY;
	}

	public float getPitch() {
		return Minecraft.getMinecraft().gameSettings.thirdPersonView == FRONT_VIEW ? -data.playerViewX : data.playerViewX;
	}

	public boolean isThirdPerson() {
		return Minecraft.getMinecraft().gameSettings.thirdPersonView > 0;
	}
}
