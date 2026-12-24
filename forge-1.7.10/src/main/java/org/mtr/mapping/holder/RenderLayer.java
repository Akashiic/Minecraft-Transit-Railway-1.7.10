package org.mtr.mapping.holder;

import org.mtr.mapping.render.RenderLayerData;
import org.mtr.mapping.tool.HolderBase;

public final class RenderLayer extends HolderBase<RenderLayerData> {

	private static final RenderLayer SOLID = new RenderLayer(new RenderLayerData(RenderLayerData.Type.SOLID, null, false));
	private static final RenderLayer CUTOUT = new RenderLayer(new RenderLayerData(RenderLayerData.Type.CUTOUT, null, false));
	private static final RenderLayer TRANSLUCENT = new RenderLayer(new RenderLayerData(RenderLayerData.Type.TRANSLUCENT, null, true));
	private static final RenderLayer LINES = new RenderLayer(new RenderLayerData(RenderLayerData.Type.LINES, null, true));

	public RenderLayer(RenderLayerData data) {
		super(data);
	}

	public static RenderLayer getSolid() {
		return SOLID;
	}

	public static RenderLayer getCutout() {
		return CUTOUT;
	}

	public static RenderLayer getTranslucent() {
		return TRANSLUCENT;
	}

	public static RenderLayer getLines() {
		return LINES;
	}

	public static RenderLayer getBeaconBeam(Identifier texture, boolean translucent) {
		return new RenderLayer(new RenderLayerData(RenderLayerData.Type.BEACON_BEAM, texture.data, translucent));
	}

	public static RenderLayer getEntityCutout(Identifier texture) {
		return new RenderLayer(new RenderLayerData(RenderLayerData.Type.ENTITY_CUTOUT, texture.data, false));
	}

	public static RenderLayer getEntityTranslucentCull(Identifier texture) {
		return new RenderLayer(new RenderLayerData(RenderLayerData.Type.ENTITY_TRANSLUCENT_CULL, texture.data, true));
	}

	public static RenderLayer getText(Identifier texture) {
		return new RenderLayer(new RenderLayerData(RenderLayerData.Type.TEXT, texture.data, true));
	}
}
