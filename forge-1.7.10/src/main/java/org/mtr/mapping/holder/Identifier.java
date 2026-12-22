package org.mtr.mapping.holder;

import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.tool.HolderBase;

import java.util.Locale;

public final class Identifier extends HolderBase<ResourceLocation> {

	public Identifier(ResourceLocation data) {
		super(data);
	}

	/**
	 * @throws IllegalArgumentException if there are illegal characters, same as newer versions of Minecraft
	 */
	public Identifier(String identifier) {
		super(new ResourceLocation(identifier));
		validate();
	}

	public Identifier(String namespace, String path) {
		super(new ResourceLocation(namespace, path));
		validate();
	}

	public String getNamespace() {
		return data.getResourceDomain();
	}

	public String getPath() {
		return data.getResourcePath();
	}

	private void validate() {
		final String path = data.getResourcePath();
		for (int i = 0; i < path.length(); i++) {
			final char character = path.charAt(i);
			if (!(character >= 'a' && character <= 'z' || character >= '0' && character <= '9' || character == '_' || character == '-' || character == '/' || character == '.')) {
				throw new IllegalArgumentException(String.format(Locale.ENGLISH, "Non [a-z0-9/._-] character in path of location: %s", data));
			}
		}
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Identifier identifier && data.equals(identifier.data);
	}

	@Override
	public int hashCode() {
		return data.hashCode();
	}

	@Override
	public String toString() {
		return data.toString();
	}
}
