package org.mtr.mapping.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A block or item model file of newer versions, with everything that it inherits from its parents.
 */
public final class JsonModel {

	/**
	 * Whether this is made of the flat layers {@code layer0}, {@code layer1} etc. instead of {@link #elements}.
	 */
	public boolean isFlat;
	/**
	 * Whether the item is held like a tool.
	 */
	public boolean isHandheld;
	/**
	 * Whether the item is scaled to nothing in the hand of the player in first person.
	 */
	public boolean isHiddenInFirstPerson;
	public boolean ambientOcclusion = true;
	public JsonArray elements = new JsonArray();
	public final Map<String, String> textures = new LinkedHashMap<>();
	public final List<Override> overrides = new ArrayList<>();

	private static final Map<ResourceLocation, JsonModel> MODELS = new HashMap<>();
	private static final String LAYER = "layer";
	private static final String PARTICLE = "particle";
	private static final String FIRST_PERSON = "firstperson_righthand";
	private static final int MAX_REFERENCES = 16;
	private static final String FLAT_PARENT = "builtin/generated";
	private static final String HANDHELD_PARENT = "item/handheld";

	private JsonModel() {
	}

	/**
	 * Call this when the resources have changed.
	 */
	public static void clear() {
		MODELS.clear();
	}

	/**
	 * @return the model or an empty model if it does not exist
	 */
	public static JsonModel get(String name) {
		final ResourceLocation identifier = new ResourceLocation(name);
		final JsonModel existingModel = MODELS.get(identifier);
		if (existingModel != null) {
			return existingModel;
		}

		final JsonModel jsonModel = new JsonModel();
		// Parents that refer to each other must not cause an endless loop
		MODELS.put(identifier, jsonModel);
		if (identifier.getResourcePath().equals(FLAT_PARENT)) {
			jsonModel.isFlat = true;
		} else {
			final JsonObject jsonObject = readJson(new ResourceLocation(identifier.getResourceDomain(), String.format("models/%s.json", identifier.getResourcePath())));
			if (jsonObject != null) {
				try {
					jsonModel.read(jsonObject);
				} catch (Exception e) {
					DummyClass.logException(e);
				}
			}
			if (identifier.getResourcePath().equals(HANDHELD_PARENT)) {
				jsonModel.isHandheld = true;
			}
		}
		return jsonModel;
	}

	private void read(JsonObject jsonObject) {
		if (jsonObject.has("parent")) {
			final JsonModel parent = get(jsonObject.get("parent").getAsString());
			isFlat = parent.isFlat;
			isHandheld = parent.isHandheld;
			isHiddenInFirstPerson = parent.isHiddenInFirstPerson;
			ambientOcclusion = parent.ambientOcclusion;
			elements = parent.elements;
			textures.putAll(parent.textures);
		}
		if (jsonObject.has("ambientocclusion")) {
			ambientOcclusion = jsonObject.get("ambientocclusion").getAsBoolean();
		}
		if (jsonObject.has("elements")) {
			elements = jsonObject.getAsJsonArray("elements");
			isFlat = false;
		}
		if (jsonObject.has("textures")) {
			jsonObject.getAsJsonObject("textures").entrySet().forEach(entry -> textures.put(entry.getKey(), entry.getValue().getAsString()));
		}
		if (jsonObject.has("display")) {
			final JsonObject displayObject = jsonObject.getAsJsonObject("display");
			if (displayObject.has(FIRST_PERSON)) {
				final JsonArray scaleArray = displayObject.getAsJsonObject(FIRST_PERSON).getAsJsonArray("scale");
				isHiddenInFirstPerson = scaleArray != null && scaleArray.get(0).getAsFloat() == 0 && scaleArray.get(1).getAsFloat() == 0 && scaleArray.get(2).getAsFloat() == 0;
			}
		}
		if (jsonObject.has("overrides")) {
			for (final JsonElement element : jsonObject.getAsJsonArray("overrides")) {
				final Map<ResourceLocation, Float> predicates = new HashMap<>();
				element.getAsJsonObject().getAsJsonObject("predicate").entrySet().forEach(entry -> predicates.put(new ResourceLocation(entry.getKey()), entry.getValue().getAsFloat()));
				overrides.add(new Override(predicates, element.getAsJsonObject().get("model").getAsString()));
			}
		}
	}

	/**
	 * @param reference the name of a texture variable, with or without {@code #}, or the path of a texture
	 * @return the path of the texture or {@code null} if the variable does not exist
	 */
	@Nullable
	public String resolveTexture(String reference) {
		String texture = reference.startsWith("#") ? reference : "#" + reference;
		for (int i = 0; i < MAX_REFERENCES && texture != null && texture.startsWith("#"); i++) {
			texture = textures.get(texture.substring(1));
		}
		return texture == null || texture.startsWith("#") ? null : texture;
	}

	@Nullable
	public String getParticleTexture() {
		final String particleTexture = resolveTexture(PARTICLE);
		return particleTexture == null && isFlat ? resolveTexture(LAYER + 0) : particleTexture;
	}

	public List<String> getLayers() {
		final List<String> layers = new ArrayList<>();
		while (true) {
			final String texture = resolveTexture(LAYER + layers.size());
			if (texture == null) {
				return layers;
			}
			layers.add(texture);
		}
	}

	@Nullable
	public static JsonObject readJson(ResourceLocation identifier) {
		try (final InputStream inputStream = Minecraft.getMinecraft().getResourceManager().getResource(identifier).getInputStream()) {
			return new JsonParser().parse(IOUtils.toString(inputStream, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			DummyClass.logException(e);
			return null;
		}
	}

	/**
	 * Another model that is used if every predicate has at least the given value.
	 */
	public record Override(Map<ResourceLocation, Float> predicates, String model) {
	}
}
