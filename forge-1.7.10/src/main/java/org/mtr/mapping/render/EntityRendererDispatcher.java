package org.mtr.mapping.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.mapper.EntityExtension;
import org.mtr.mapping.mapper.EntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.config.Config;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * The renderer of all entities in the mod. Minecraft 1.7.10 looks up renderers by class.
 */
public final class EntityRendererDispatcher extends Render {

	private final Map<ResourceLocation, EntityRenderer<EntityExtension>> renderers = new HashMap<>();

	@SuppressWarnings("unchecked")
	public void register(ResourceLocation entityType, EntityRenderer<? extends EntityExtension> renderer) {
		renderers.put(entityType, (EntityRenderer<EntityExtension>) renderer);
	}

	@Override
	public void doRender(Entity entity, double x, double y, double z, float yaw, float tickDelta) {
		if (entity instanceof EntityExtension entityExtension) {
			final EntityRenderer<EntityExtension> renderer = renderers.get(entityExtension.getType2().data);
			if (renderer != null) {
				final int light = entity.getBrightnessForRender(tickDelta);
				GraphicsHolder.createForWorld(x, y, z, graphicsHolder -> renderer.render(entityExtension, yaw, tickDelta, graphicsHolder, light));
				if (!ShaderMod.isRenderingShadows()) {
					BlockEntityRendererDispatcher.beginFrame();
				} else if (!Config.getClient().getDisableShadowsForShaders()) {
					BlockEntityRendererDispatcher.renderShadows(new Vector3d(
							entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * tickDelta - x,
							entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * tickDelta - y,
							entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * tickDelta - z
					), tickDelta);
				}
			}
		}
	}

	/**
	 * There is no shadow.
	 */
	@Override
	public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float tickDelta) {
	}

	@Nullable
	@Override
	protected ResourceLocation getEntityTexture(Entity entity) {
		return null;
	}
}
