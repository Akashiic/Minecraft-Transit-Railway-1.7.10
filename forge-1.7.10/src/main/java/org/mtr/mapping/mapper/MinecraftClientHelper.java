package org.mtr.mapping.mapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import org.mtr.mapping.holder.Entity;
import org.mtr.mapping.holder.EntityAbstractMapping;
import org.mtr.mapping.tool.DummyClass;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class MinecraftClientHelper extends DummyClass {

	/**
	 * @return the render distance in chunks
	 */
	public static int getRenderDistance() {
		return Minecraft.getMinecraft().gameSettings.renderDistanceChunks;
	}

	public static File getResourcePackDirectory() {
		return Minecraft.getMinecraft().getResourcePackRepository().getDirResourcepacks();
	}

	public static void getEntities(Consumer<Entity> consumer) {
		final WorldClient worldClient = Minecraft.getMinecraft().theWorld;
		if (worldClient != null) {
			for (final Object entity : new ArrayList<>((List<?>) worldClient.loadedEntityList)) {
				consumer.accept(new Entity((net.minecraft.entity.Entity) entity));
			}
		}
	}

	public static void addEntity(EntityAbstractMapping entity) {
		final WorldClient worldClient = Minecraft.getMinecraft().theWorld;
		if (worldClient != null) {
			worldClient.addEntityToWorld(entity.getEntityId(), entity);
		}
	}
}
