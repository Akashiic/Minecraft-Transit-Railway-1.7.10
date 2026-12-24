package org.mtr.mapping.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.mtr.mapping.holder.ClientWorld;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.ItemColorProvider;
import org.mtr.mapping.holder.LivingEntity;
import org.mtr.mapping.impl.ItemImplementation;
import org.mtr.mapping.registry.RegistryClient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The models, colors and predicates of all items in the mod. Flat items are rendered by Minecraft itself.
 */
public final class ItemModels {

	private static final int WHITE = 0xFFFFFF;
	private static final Map<Item, ItemModel> MODELS = new HashMap<>();
	private static final Map<Item, ItemColorProvider> COLORS = new HashMap<>();
	private static final Map<Item, Map<ResourceLocation, RegistryClient.ModelPredicateProvider>> PREDICATES = new HashMap<>();

	private ItemModels() {
	}

	public static void registerColor(Item item, ItemColorProvider itemColorProvider) {
		COLORS.put(item, itemColorProvider);
	}

	public static void registerPredicate(Item item, ResourceLocation predicate, RegistryClient.ModelPredicateProvider modelPredicateProvider) {
		PREDICATES.computeIfAbsent(item, key -> new HashMap<>()).put(predicate, modelPredicateProvider);
	}

	/**
	 * Minecraft calls this before the textures are loaded to find out which atlas the item belongs to.
	 */
	public static boolean isFlat(Item item) {
		return item instanceof ItemImplementation.MappedItem mappedItem && mappedItem.getIdentifier() != null && JsonModel.get(getModelName(mappedItem.getIdentifier())).isFlat;
	}

	public static boolean isHandheld(Item item) {
		return item instanceof ItemImplementation.MappedItem mappedItem && mappedItem.getIdentifier() != null && JsonModel.get(getModelName(mappedItem.getIdentifier())).isHandheld;
	}

	static boolean isHiddenInFirstPerson(ItemStack itemStack) {
		final ItemModelVariant variant = getVariant(itemStack.getItem(), itemStack);
		return variant != null && variant.isHiddenInFirstPerson;
	}

	public static void registerIcons(Item item, Identifier identifier, IIconRegister iconRegister) {
		final TextureRegister textureRegister = new TextureRegister(iconRegister);
		final String modelName = getModelName(identifier);
		final List<ItemModelOverride> overrides = new ArrayList<>();
		JsonModel.get(modelName).overrides.forEach(override -> overrides.add(new ItemModelOverride(override.predicates(), createVariant(override.model(), textureRegister))));
		MODELS.put(item, new ItemModel(createVariant(modelName, textureRegister), overrides));
	}

	public static int getPassCount(Item item) {
		final ItemModel itemModel = MODELS.get(item);
		return itemModel == null ? 1 : Math.max(1, Math.max(itemModel.variant.icons.size(), itemModel.overrides.stream().mapToInt(override -> override.variant.icons.size()).max().orElse(1)));
	}

	public static IIcon getIcon(Item item, @Nullable ItemStack itemStack, int pass) {
		final ItemModelVariant variant = getVariant(item, itemStack);
		if (variant != null) {
			if (!variant.icons.isEmpty()) {
				return variant.icons.get(Math.min(pass, variant.icons.size() - 1));
			} else if (variant.bakedModel != null && variant.bakedModel.particleIcon() != null) {
				return variant.bakedModel.particleIcon();
			}
		}
		return ((TextureMap) Minecraft.getMinecraft().getTextureManager().getTexture(isFlat(item) ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture)).getAtlasSprite("missingno");
	}

	public static int getColor(Item item, ItemStack itemStack, int tintIndex) {
		final ItemColorProvider itemColorProvider = COLORS.get(item);
		return itemColorProvider == null ? WHITE : itemColorProvider.getColor2(new org.mtr.mapping.holder.ItemStack(itemStack), tintIndex) & WHITE;
	}

	/**
	 * @return the model or {@code null} if the item is flat
	 */
	@Nullable
	static BakedModel getBakedModel(ItemStack itemStack) {
		final ItemModelVariant variant = getVariant(itemStack.getItem(), itemStack);
		return variant == null ? null : variant.bakedModel;
	}

	@Nullable
	private static ItemModelVariant getVariant(Item item, @Nullable ItemStack itemStack) {
		final ItemModel itemModel = MODELS.get(item);
		if (itemModel == null) {
			return null;
		}

		final Map<ResourceLocation, RegistryClient.ModelPredicateProvider> predicates = PREDICATES.get(item);
		if (itemStack != null && predicates != null) {
			final Minecraft minecraft = Minecraft.getMinecraft();
			// Same as newer versions, the last matching model is used
			for (int i = itemModel.overrides.size() - 1; i >= 0; i--) {
				final ItemModelOverride override = itemModel.overrides.get(i);
				if (override.predicates.entrySet().stream().allMatch(entry -> {
					final RegistryClient.ModelPredicateProvider modelPredicateProvider = predicates.get(entry.getKey());
					return modelPredicateProvider != null && modelPredicateProvider.call(new org.mtr.mapping.holder.ItemStack(itemStack), minecraft.theWorld == null ? null : new ClientWorld(minecraft.theWorld), minecraft.thePlayer == null ? null : new LivingEntity(minecraft.thePlayer)) >= entry.getValue();
				})) {
					return override.variant;
				}
			}
		}

		return itemModel.variant;
	}

	private static ItemModelVariant createVariant(String modelName, TextureRegister textureRegister) {
		final JsonModel jsonModel = JsonModel.get(modelName);
		if (jsonModel.isFlat) {
			return new ItemModelVariant(jsonModel.getLayers().stream().map(textureRegister::register).toList(), null, jsonModel.isHiddenInFirstPerson);
		} else {
			return new ItemModelVariant(new ArrayList<>(), ModelBaker.bake(modelName, 0, 0, false, textureRegister), jsonModel.isHiddenInFirstPerson);
		}
	}

	private static String getModelName(Identifier identifier) {
		return String.format("%s:item/%s", identifier.getNamespace(), identifier.getPath());
	}

	private record ItemModel(ItemModelVariant variant, List<ItemModelOverride> overrides) {
	}

	private record ItemModelOverride(Map<ResourceLocation, Float> predicates, ItemModelVariant variant) {
	}

	private record ItemModelVariant(List<IIcon> icons, @Nullable BakedModel bakedModel, boolean isHiddenInFirstPerson) {
	}
}
