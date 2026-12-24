package org.mtr.mapping.render;

import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * What to draw and how to draw it. The types are named after the ones of newer versions.
 */
public record RenderLayerData(Type type, @Nullable ResourceLocation texture, boolean translucent) {

	public enum Type {
		SOLID(true, false), CUTOUT(true, false), TRANSLUCENT(true, false),
		ENTITY_CUTOUT(true, true), ENTITY_TRANSLUCENT_CULL(true, true),
		BEACON_BEAM(false, false), TEXT(true, false), LINES(false, false);

		public final boolean usesLightmap;
		public final boolean usesDiffuseLighting;

		Type(boolean usesLightmap, boolean usesDiffuseLighting) {
			this.usesLightmap = usesLightmap;
			this.usesDiffuseLighting = usesDiffuseLighting;
		}
	}
}
