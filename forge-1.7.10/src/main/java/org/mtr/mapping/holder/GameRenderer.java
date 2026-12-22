package org.mtr.mapping.holder;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import org.mtr.mapping.tool.HolderBase;

public final class GameRenderer extends HolderBase<EntityRenderer> {

	public GameRenderer(EntityRenderer data) {
		super(data);
	}

	public Camera getCamera() {
		return new Camera(RenderManager.instance);
	}
}
