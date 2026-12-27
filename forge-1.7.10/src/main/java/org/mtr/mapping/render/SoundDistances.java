package org.mtr.mapping.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.mapper.ResourceManagerHelper;
import org.mtr.mapping.tool.DummyClass;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Minecraft 1.7.10 ignores {@code attenuation_distance} in {@code sounds.json}.
 */
public final class SoundDistances {

	private static final Map<ResourceLocation, Float> DISTANCES = new HashMap<>();

	private SoundDistances() {
	}

	public static float get(ResourceLocation soundId, float defaultDistance) {
		return DISTANCES.getOrDefault(soundId, defaultDistance);
	}

	public static void reload() {
		DISTANCES.clear();
		for (final Object domain : Minecraft.getMinecraft().getResourceManager().getResourceDomains()) {
			final Identifier identifier = new Identifier(new ResourceLocation((String) domain, "sounds.json"));
			ResourceManagerHelper.readAllResources(identifier, inputStream -> {
				try {
					new JsonParser().parse(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(entry -> read(new ResourceLocation((String) domain, entry.getKey()), entry.getValue()));
				} catch (Exception e) {
					DummyClass.logException(e);
				}
			});
		}
	}

	private static void read(ResourceLocation soundId, JsonElement soundElement) {
		if (soundElement.isJsonObject() && soundElement.getAsJsonObject().has("replace") && soundElement.getAsJsonObject().get("replace").getAsBoolean()) {
			// The sounds of the resource packs below this one are not used
			DISTANCES.remove(soundId);
		}
		final JsonElement soundsElement = soundElement.isJsonObject() ? soundElement.getAsJsonObject().get("sounds") : null;
		if (soundsElement != null && soundsElement.isJsonArray()) {
			for (final JsonElement element : soundsElement.getAsJsonArray()) {
				if (element.isJsonObject()) {
					final JsonObject jsonObject = element.getAsJsonObject();
					if (jsonObject.has("attenuation_distance")) {
						DISTANCES.put(soundId, jsonObject.get("attenuation_distance").getAsFloat());
					}
				}
			}
		}
	}
}
