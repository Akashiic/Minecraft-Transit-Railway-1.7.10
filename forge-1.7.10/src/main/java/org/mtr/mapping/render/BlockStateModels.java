package org.mtr.mapping.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.StateDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a block state definition file of newer versions.
 */
public final class BlockStateModels {

	private BlockStateModels() {
	}

	/**
	 * @return the models for each state of the block
	 */
	public static List<List<BakedModel>> read(ResourceLocation block, StateDefinition stateDefinition, TextureRegister textureRegister) {
		final JsonObject jsonObject = JsonModel.readJson(new ResourceLocation(block.getResourceDomain(), String.format("blockstates/%s.json", block.getResourcePath())));
		final Map<Variant, BakedModel> bakedModels = new HashMap<>();
		final List<List<BakedModel>> result = new ArrayList<>();
		for (int i = 0; i < stateDefinition.getStateCount(); i++) {
			result.add(jsonObject == null ? Collections.emptyList() : getVariants(jsonObject, stateDefinition.getState(i)).stream().map(variant -> bakedModels.computeIfAbsent(variant, key -> ModelBaker.bake(key.model, key.x, key.y, key.uvLock, textureRegister))).toList());
		}
		return result;
	}

	private static List<Variant> getVariants(JsonObject jsonObject, StateData state) {
		final List<Variant> variants = new ArrayList<>();
		if (jsonObject.has("variants")) {
			for (final Map.Entry<String, JsonElement> entry : jsonObject.getAsJsonObject("variants").entrySet()) {
				if (matches(entry.getKey(), state)) {
					variants.add(Variant.read(entry.getValue()));
					break;
				}
			}
		}
		if (jsonObject.has("multipart")) {
			for (final JsonElement element : jsonObject.getAsJsonArray("multipart")) {
				final JsonObject part = element.getAsJsonObject();
				if (!part.has("when") || matches(part.getAsJsonObject("when"), state)) {
					variants.add(Variant.read(part.get("apply")));
				}
			}
		}
		return variants;
	}

	/**
	 * @param conditions for example {@code facing=north,half=upper}
	 */
	private static boolean matches(String conditions, StateData state) {
		if (conditions.isEmpty() || conditions.equals("normal")) {
			return true;
		}
		return Arrays.stream(conditions.split(",")).allMatch(condition -> {
			final String[] conditionSplit = condition.split("=");
			return conditionSplit.length == 2 && conditionSplit[1].equals(state.getValueName(conditionSplit[0]));
		});
	}

	private static boolean matches(JsonObject conditions, StateData state) {
		if (conditions.has("OR")) {
			return matchesAny(conditions.getAsJsonArray("OR"), state);
		} else if (conditions.has("AND")) {
			for (final JsonElement element : conditions.getAsJsonArray("AND")) {
				if (!matches(element.getAsJsonObject(), state)) {
					return false;
				}
			}
			return true;
		} else {
			return conditions.entrySet().stream().allMatch(entry -> {
				final String value = state.getValueName(entry.getKey());
				final String condition = entry.getValue().getAsString();
				final boolean isInverted = condition.startsWith("!");
				return value != null && Arrays.asList((isInverted ? condition.substring(1) : condition).split("\\|")).contains(value) != isInverted;
			});
		}
	}

	private static boolean matchesAny(JsonArray conditions, StateData state) {
		for (final JsonElement element : conditions) {
			if (matches(element.getAsJsonObject(), state)) {
				return true;
			}
		}
		return false;
	}

	private record Variant(String model, int x, int y, boolean uvLock) {

		/**
		 * If there is more than one model to choose from, the first one is always used.
		 */
		private static Variant read(JsonElement element) {
			final JsonObject jsonObject = element.isJsonArray() ? element.getAsJsonArray().get(0).getAsJsonObject() : element.getAsJsonObject();
			return new Variant(jsonObject.get("model").getAsString(), jsonObject.has("x") ? jsonObject.get("x").getAsInt() : 0, jsonObject.has("y") ? jsonObject.get("y").getAsInt() : 0, jsonObject.has("uvlock") && jsonObject.get("uvlock").getAsBoolean());
		}
	}
}
