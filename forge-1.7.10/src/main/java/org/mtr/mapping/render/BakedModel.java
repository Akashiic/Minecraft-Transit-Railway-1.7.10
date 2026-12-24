package org.mtr.mapping.render;

import net.minecraft.util.IIcon;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A model that is ready to be rendered.
 */
public record BakedModel(List<BakedQuad> quads, @Nullable IIcon particleIcon, boolean ambientOcclusion) {
}
