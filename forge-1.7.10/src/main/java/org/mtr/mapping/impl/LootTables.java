package org.mtr.mapping.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Interprets the subset of block loot tables that the mod uses. Minecraft 1.7.10 does not have loot tables.
 */
public final class LootTables {

	private static final Map<Identifier, JsonObject> CACHE = new HashMap<>();
	private static final String MINECRAFT_PREFIX = "minecraft:";

	private LootTables() {
	}

	public static ArrayList<ItemStack> getDrops(Identifier identifier, StateData state, Random random) {
		final ArrayList<ItemStack> itemStacks = new ArrayList<>();
		final JsonObject lootTable = load(identifier);
		if (lootTable != null) {
			for (final JsonElement poolElement : lootTable.getAsJsonArray("pools")) {
				final JsonObject poolObject = poolElement.getAsJsonObject();
				if (testAll(poolObject.getAsJsonArray("conditions"), state)) {
					for (final JsonElement entryElement : poolObject.getAsJsonArray("entries")) {
						final JsonObject entryObject = entryElement.getAsJsonObject();
						final Item item = getItem(entryObject.get("name").getAsString());
						if (item != null && testAll(entryObject.getAsJsonArray("conditions"), state)) {
							itemStacks.add(new ItemStack(item, getCount(entryObject.getAsJsonArray("functions"), state)));
						}
					}
				}
			}
		}
		return itemStacks;
	}

	@Nullable
	private static JsonObject load(Identifier identifier) {
		if (!CACHE.containsKey(identifier)) {
			JsonObject lootTable = null;
			try (final InputStream inputStream = LootTables.class.getResourceAsStream(String.format("/loot_tables/%s/%s.json", identifier.getNamespace(), identifier.getPath()))) {
				if (inputStream != null) {
					lootTable = new JsonParser().parse(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).getAsJsonObject();
				}
			} catch (Exception e) {
				DummyClass.logException(e);
			}
			CACHE.put(identifier, lootTable);
		}
		return CACHE.get(identifier);
	}

	@Nullable
	private static Item getItem(String name) {
		final Item item = (Item) Item.itemRegistry.getObject(name);
		if (item == null) {
			// Forge gives everything in this mod the same namespace
			return Item.getItemFromBlock((Block) Block.blockRegistry.getObject("mtr:" + name.substring(name.indexOf(':') + 1)));
		} else {
			return item;
		}
	}

	private static int getCount(@Nullable JsonArray functions, StateData state) {
		int count = 1;
		if (functions != null) {
			for (final JsonElement functionElement : functions) {
				final JsonObject functionObject = functionElement.getAsJsonObject();
				// The other function, explosion_decay, is already applied to all drops in this version
				if (functionObject.get("function").getAsString().equals(MINECRAFT_PREFIX + "set_count") && testAll(functionObject.getAsJsonArray("conditions"), state)) {
					count = functionObject.get("count").getAsInt();
				}
			}
		}
		return count;
	}

	private static boolean testAll(@Nullable JsonArray conditions, StateData state) {
		if (conditions != null) {
			for (final JsonElement condition : conditions) {
				if (!test(condition.getAsJsonObject(), state)) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean test(JsonObject condition, StateData state) {
		final String type = condition.get("condition").getAsString();
		switch (type) {
			case MINECRAFT_PREFIX + "block_state_property":
				for (final Map.Entry<String, JsonElement> entry : condition.getAsJsonObject("properties").entrySet()) {
					if (!entry.getValue().getAsString().equals(state.getValueName(entry.getKey()))) {
						return false;
					}
				}
				return true;
			case MINECRAFT_PREFIX + "@condition@":
				// The name of this condition ("any of") depends on the version
				for (final JsonElement term : condition.getAsJsonArray("terms")) {
					if (test(term.getAsJsonObject(), state)) {
						return true;
					}
				}
				return false;
			default:
				return true;
		}
	}
}
