package org.mtr.mapping.render;

import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.mapper.OptimizedModel;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Everything that has to be the same for models to be drawn in one batch.
 */
public final class MaterialProperties {

	private Identifier texture;
	public final OptimizedModel.ShaderType shaderType;
	/**
	 * The RGBA color or {@code null} if the color is chosen when drawing.
	 */
	@Nullable
	public final Integer color;

	public MaterialProperties(OptimizedModel.ShaderType shaderType, Identifier texture, @Nullable Integer color) {
		this.shaderType = shaderType;
		this.texture = texture;
		this.color = color;
	}

	public Identifier getTexture() {
		return texture;
	}

	public void setTexture(Identifier texture) {
		this.texture = texture;
	}

	public boolean isTranslucent() {
		return switch (shaderType) {
			case TRANSLUCENT, TRANSLUCENT_BRIGHT, TRANSLUCENT_GLOWING -> true;
			case CUTOUT, CUTOUT_BRIGHT, CUTOUT_GLOWING -> false;
		};
	}

	/**
	 * @return whether the model ignores the direction of the sun and the light level
	 */
	public boolean isGlowing() {
		return shaderType == OptimizedModel.ShaderType.CUTOUT_GLOWING || shaderType == OptimizedModel.ShaderType.TRANSLUCENT_GLOWING;
	}

	public boolean isBright() {
		return shaderType == OptimizedModel.ShaderType.CUTOUT_BRIGHT || shaderType == OptimizedModel.ShaderType.TRANSLUCENT_BRIGHT;
	}

	@Override
	public boolean equals(Object object) {
		return this == object || object instanceof MaterialProperties materialProperties && shaderType == materialProperties.shaderType && Objects.equals(texture, materialProperties.texture) && Objects.equals(color, materialProperties.color);
	}

	@Override
	public int hashCode() {
		return Objects.hash(shaderType, texture, color);
	}
}
