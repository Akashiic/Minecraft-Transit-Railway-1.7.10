package org.mtr.mapping.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import org.apache.commons.io.IOUtils;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.registry.Registry;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registers the original recipe files. Tags become entries of the ore dictionary. Items that do not exist in this version are replaced by similar ones, unless another mod has them.
 */
public final class Recipes {

	private static final String PATH = "/recipes/mtr.json";
	private static final String[] COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	private static final Map<String, Object> INGREDIENTS = new HashMap<>();

	private Recipes() {
	}

	/**
	 * Call this after all mods have registered their items to the ore dictionary.
	 */
	public static void register() {
		// Other mods dye eight blocks around a dye too, and Et Futurum even sorts its recipes before the vanilla ones
		RecipeSorter.register("mtr:station_color", StationColorRecipe.class, RecipeSorter.Category.SHAPED, "before:etfuturum:shaped before:minecraft:shaped");
		registerIngredients();
		try (final InputStream inputStream = Recipes.class.getResourceAsStream(PATH)) {
			for (final JsonElement element : new JsonParser().parse(IOUtils.toString(inputStream, StandardCharsets.UTF_8)).getAsJsonArray()) {
				try {
					register(element.getAsJsonObject());
				} catch (Exception e) {
					DummyClass.logException(e);
				}
			}
		} catch (Exception e) {
			DummyClass.logException(e);
		}
	}

	private static void register(JsonObject jsonObject) {
		final JsonObject resultObject = jsonObject.getAsJsonObject("result");
		final ItemStack result = new ItemStack(getItem(resultObject.get("item").getAsString()), resultObject.has("count") ? resultObject.get("count").getAsInt() : 1);
		final List<Object> parameters = new ArrayList<>();

		if (jsonObject.get("type").getAsString().equals("minecraft:crafting_shaped")) {
			for (final JsonElement row : jsonObject.getAsJsonArray("pattern")) {
				parameters.add(row.getAsString());
			}
			jsonObject.getAsJsonObject("key").entrySet().forEach(entry -> {
				parameters.add(entry.getKey().charAt(0));
				parameters.add(getIngredient(entry.getValue()));
			});
			final boolean isStationColorDyeing = resultObject.get("item").getAsString().startsWith("mtr:station_color_") && parameters.contains('D');
			GameRegistry.addRecipe(isStationColorDyeing ? new StationColorRecipe(result, parameters.toArray()) : new ShapedOreRecipe(result, parameters.toArray()));
		} else {
			final JsonArray ingredients = jsonObject.getAsJsonArray("ingredients");
			for (final JsonElement ingredient : ingredients) {
				parameters.add(getIngredient(ingredient));
			}
			GameRegistry.addRecipe(new ShapelessOreRecipe(result, parameters.toArray()));
		}
	}

	private static Object getIngredient(JsonElement element) {
		final JsonObject jsonObject = element.getAsJsonObject();
		final String name = jsonObject.has("tag") ? "#" + jsonObject.get("tag").getAsString() : jsonObject.get("item").getAsString();
		final Object ingredient = INGREDIENTS.get(name);
		return ingredient == null ? new ItemStack(getItem(name), 1, OreDictionary.WILDCARD_VALUE) : ingredient;
	}

	private static Item getItem(String name) {
		// Forge does not allow registering items with the namespace of another mod, so those of this mod may have a different name
		final Item mappedItem = Registry.getItems().get(new Identifier(name));
		final Item item = mappedItem == null ? (Item) Item.itemRegistry.getObject(name) : mappedItem;
		if (item == null) {
			throw new IllegalArgumentException(String.format("Unknown item %s", name));
		}
		return item;
	}

	private static void registerIngredients() {
		for (int i = 0; i < COLORS.length; i++) {
			final StringBuilder oreName = new StringBuilder("dye");
			for (final String part : COLORS[i].split("_")) {
				oreName.append(part.substring(0, 1).toUpperCase(Locale.ENGLISH)).append(part.substring(1));
			}
			INGREDIENTS.put(String.format("#c:%s_dyes", COLORS[i]), oreName.toString());
			INGREDIENTS.put(String.format("minecraft:%s_stained_glass_pane", COLORS[i]), new ItemStack(Blocks.stained_glass_pane, 1, i));
		}
		INGREDIENTS.put("#c:dyes", "dye");

		INGREDIENTS.put("#c:diamond_blocks", "blockDiamond");
		INGREDIENTS.put("#c:glowstone_dusts", "dustGlowstone");
		INGREDIENTS.put("#c:gold_blocks", "blockGold");
		INGREDIENTS.put("#c:iron_blocks", "blockIron");
		INGREDIENTS.put("#c:iron_ingots", "ingotIron");
		INGREDIENTS.put("#c:lapis_blocks", "blockLapis");
		INGREDIENTS.put("#c:redstone_blocks", "blockRedstone");
		INGREDIENTS.put("#c:redstone_dusts", "dustRedstone");
		INGREDIENTS.put("#c:stained_glass", any(Blocks.stained_glass));
		INGREDIENTS.put("#c:wood_sticks", "stickWood");
		INGREDIENTS.put("#minecraft:beds", new ItemStack(Items.bed));
		INGREDIENTS.put("#minecraft:birch_logs", new ItemStack(Blocks.log, 1, 2));
		INGREDIENTS.put("#minecraft:fences", new ItemStack(Blocks.fence));
		INGREDIENTS.put("#minecraft:logs", "logWood");
		INGREDIENTS.put("#minecraft:planks", "plankWood");
		INGREDIENTS.put("#minecraft:signs", new ItemStack(Items.sign));
		INGREDIENTS.put("#minecraft:wool", any(Blocks.wool));
		INGREDIENTS.put("#minecraft:rails", registerOre("mtrRails", new ItemStack(Blocks.rail), new ItemStack(Blocks.golden_rail), new ItemStack(Blocks.detector_rail), new ItemStack(Blocks.activator_rail)));
		INGREDIENTS.put("#c:nodes", registerOre("mtrNodes", new ItemStack(getItem("mtr:rail")), new ItemStack(getItem("mtr:boat_node"))));

		INGREDIENTS.put("minecraft:bricks", new ItemStack(Blocks.brick_block));
		INGREDIENTS.put("minecraft:chiseled_quartz_block", new ItemStack(Blocks.quartz_block, 1, 1));
		INGREDIENTS.put("minecraft:chiseled_stone_bricks", new ItemStack(Blocks.stonebrick, 1, 3));
		INGREDIENTS.put("minecraft:cracked_stone_bricks", new ItemStack(Blocks.stonebrick, 1, 2));
		INGREDIENTS.put("minecraft:quartz_block", new ItemStack(Blocks.quartz_block));
		INGREDIENTS.put("minecraft:quartz_pillar", new ItemStack(Blocks.quartz_block, 1, 2));
		INGREDIENTS.put("minecraft:smooth_sandstone", new ItemStack(Blocks.sandstone, 1, 2));
		INGREDIENTS.put("minecraft:smooth_stone", new ItemStack(Blocks.stone_slab));
		INGREDIENTS.put("minecraft:smooth_stone_slab", new ItemStack(Blocks.stone_slab));
		INGREDIENTS.put("minecraft:snow_block", new ItemStack(Blocks.snow));
		INGREDIENTS.put("minecraft:stone", new ItemStack(Blocks.stone));
		INGREDIENTS.put("minecraft:stone_bricks", new ItemStack(Blocks.stonebrick));
		INGREDIENTS.put("minecraft:white_wool", new ItemStack(Blocks.wool));

		// Concrete powder is made of sand and gravel, and gravel already makes another station color block
		final Item concretePowder = (Item) Item.itemRegistry.getObject("etfuturum:concrete_powder");
		INGREDIENTS.put("#c:concrete_powders", concretePowder == null ? any(Blocks.sand) : registerOre("mtrConcretePowders", any(Blocks.sand), new ItemStack(concretePowder, 1, OreDictionary.WILDCARD_VALUE)));
		putNewItem("#c:concretes", null, any(Blocks.stained_hardened_clay));
		putNewItem("#c:iron_nuggets", "nuggetIron", new ItemStack(Items.gold_nugget));
		putNewItem("minecraft:andesite", "stoneAndesite", new ItemStack(Blocks.mossy_cobblestone));
		putNewItem("minecraft:blackstone", "stoneBlackstone", new ItemStack(Blocks.nether_brick));
		putNewItem("minecraft:bone_block", null, new ItemStack(Items.bone));
		putNewItem("minecraft:chain", null, new ItemStack(Blocks.iron_bars));
		putNewItem("minecraft:dark_prismarine", "blockPrismarineDark", new ItemStack(Blocks.packed_ice));
		putNewItem("minecraft:diorite", "stoneDiorite", new ItemStack(Blocks.stone_slab, 1, 3));
		putNewItem("minecraft:polished_andesite", "stoneAndesitePolished", new ItemStack(Blocks.stone_slab, 1, 5));
		putNewItem("minecraft:polished_diorite", "stoneDioritePolished", new ItemStack(Blocks.stone_slab, 1, 7));
		putNewItem("minecraft:prismarine", "blockPrismarine", new ItemStack(Blocks.packed_ice));
		putNewItem("minecraft:purpur_block", null, new ItemStack(Blocks.end_stone));
		putNewItem("minecraft:purpur_pillar", null, new ItemStack(Blocks.nether_brick));
		putNewItem("minecraft:quartz_bricks", null, new ItemStack(Blocks.quartz_stairs));
		putNewItem("minecraft:smooth_quartz", null, new ItemStack(Items.quartz));
	}

	private static ItemStack any(Block block) {
		return new ItemStack(block, 1, OreDictionary.WILDCARD_VALUE);
	}

	private static String registerOre(String oreName, ItemStack... itemStacks) {
		for (final ItemStack itemStack : itemStacks) {
			OreDictionary.registerOre(oreName, itemStack);
		}
		return oreName;
	}

	/**
	 * @param oreName the name used by mods that add the item to this version
	 */
	private static void putNewItem(String name, @Nullable String oreName, ItemStack replacement) {
		final Item item = name.startsWith("#") ? null : (Item) Item.itemRegistry.getObject(name);
		if (item != null) {
			INGREDIENTS.put(name, new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE));
		} else {
			INGREDIENTS.put(name, oreName == null || OreDictionary.getOres(oreName).isEmpty() ? replacement : oreName);
		}
	}

	/**
	 * A recipe that takes priority over recipes of other mods with the same shape.
	 */
	private static final class StationColorRecipe extends ShapedOreRecipe {

		private StationColorRecipe(ItemStack result, Object... parameters) {
			super(result, parameters);
		}
	}
}
