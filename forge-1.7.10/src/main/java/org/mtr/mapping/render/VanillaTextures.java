package org.mtr.mapping.render;

import com.google.common.collect.ImmutableSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Makes textures of Minecraft available at the paths of newer versions. Textures that do not exist yet in this version are created from similar ones.
 */
public final class VanillaTextures implements IResourcePack {

	private static final String BLOCK_PATH = "textures/block/";
	private static final String ITEM_PATH = "textures/item/";
	private static final String BOAT_PATH = "textures/entity/boat/";
	private static final String EXTENSION = ".png";
	private static final int DEFAULT_SIZE = 16;
	private static final int BOAT_WIDTH = 128;
	private static final int BOAT_HEIGHT = 64;
	/**
	 * Position in the texture and size of every part of the boat model: hull, stern, bow, right side, left side, paddles and the ends of the paddles.
	 */
	private static final int[][] BOAT_PARTS = {{0, 0, 28, 16, 3}, {0, 19, 18, 6, 2}, {0, 27, 16, 6, 2}, {0, 35, 28, 6, 2}, {0, 43, 28, 6, 2}, {62, 0, 2, 2, 18}, {62, 20, 2, 2, 18}, {62, 0, 1, 6, 7}, {62, 20, 1, 6, 7}};
	private static final int BOAT_EDGE_BRIGHTNESS = -22;
	private static final Map<String, String> ITEMS = new HashMap<>();
	private static final Map<String, Texture> BLOCKS = new HashMap<>();
	private static final Map<String, Texture> BOATS = new HashMap<>();

	static {
		copy("birch_log", "log_birch");
		copy("oak_log", "log_oak");
		copy("chiseled_quartz_block", "quartz_block_chiseled");
		copy("chiseled_quartz_block_top", "quartz_block_chiseled_top");
		copy("chiseled_stone_bricks", "stonebrick_carved");
		copy("cracked_stone_bricks", "stonebrick_cracked");
		copy("dispenser_front", "dispenser_front_horizontal");
		copy("quartz_pillar", "quartz_block_lines");
		copy("quartz_pillar_top", "quartz_block_lines_top");
		copy("rail", "rail_normal");
		copy("smooth_stone", "stone_slab_top");
		copy("stone_bricks", "stonebrick");
		copy("white_stained_glass", "glass_white");
		copy("white_wool", "wool_colored_white");
		copy("yellow_stained_glass", "glass_yellow");

		noise("gray_concrete", 0x373A3E, 1);
		noise("green_concrete", 0x495B24, 1);
		noise("light_blue_concrete", 0x2489C7, 1);
		noise("lime_concrete", 0x5EA918, 1);
		noise("orange_concrete", 0xE06101, 1);
		noise("white_concrete", 0xCFD5D6, 1);
		noise("white_concrete_powder", 0xE2E3E4, 5);
		noise("yellow_concrete", 0xF1AF15, 1);

		tint("andesite", "stone", 0x888889, 1.6F, null);
		tint("diorite", "stone", 0xBDBCBD, 3, null);
		tint("polished_andesite", "stone", 0x848784, 0.6F, Border.TILE);
		tint("polished_diorite", "stone", 0xC1C1C3, 1.2F, Border.TILE);
		tint("polished_blackstone_bricks", "stonebrick", 0x302B32, 0.4F, null);
		tint("quartz_bricks", "quartz_block_side", 0xEBE5DE, 1, Border.BRICKS);
		tint("bone_block_side", "quartz_block_lines", 0xE5E1CF, 1.5F, null);
		tint("bone_block_top", "quartz_block_lines_top", 0xD1CEB3, 1.5F, null);

		tint("cherry_planks", "planks_oak", 0xE2B2AC, 1, null);
		tint("mangrove_planks", "planks_oak", 0x753630, 0.6F, null);

		boat("acacia", () -> open("blocks", "planks_acacia"));
		boat("birch", () -> open("blocks", "planks_birch"));
		boat("cherry", BLOCKS.get("cherry_planks"));
		boat("dark_oak", () -> open("blocks", "planks_big_oak"));
		boat("jungle", () -> open("blocks", "planks_jungle"));
		boat("mangrove", BLOCKS.get("mangrove_planks"));
		boat("oak", () -> open("blocks", "planks_oak"));
		boat("spruce", () -> open("blocks", "planks_spruce"));

		final String[] newColors = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
		for (final String color : newColors) {
			ITEMS.put(color + "_dye", "dye_powder_" + (color.equals("light_gray") ? "silver" : color));
		}
	}

	/**
	 * Call this before the textures are loaded.
	 */
	@SuppressWarnings("unchecked")
	public static void register() {
		final Minecraft minecraft = Minecraft.getMinecraft();
		final VanillaTextures vanillaTextures = new VanillaTextures();
		minecraft.defaultResourcePacks.add(vanillaTextures);
		if (minecraft.getResourceManager() instanceof SimpleReloadableResourceManager resourceManager) {
			resourceManager.reloadResourcePack(vanillaTextures);
		}
	}

	@Override
	public InputStream getInputStream(ResourceLocation location) throws IOException {
		final String path = location.getResourcePath();
		if (path.startsWith(ITEM_PATH)) {
			final String name = getName(path, ITEM_PATH);
			return open("items", ITEMS.getOrDefault(name, name));
		} else if (path.startsWith(BLOCK_PATH)) {
			final String name = getName(path, BLOCK_PATH);
			final Texture texture = BLOCKS.get(name);
			return texture == null ? open("blocks", name) : texture.open();
		} else if (path.startsWith(BOAT_PATH) && BOATS.containsKey(getName(path, BOAT_PATH))) {
			return BOATS.get(getName(path, BOAT_PATH)).open();
		} else {
			throw new FileNotFoundException(path);
		}
	}

	@Override
	public boolean resourceExists(ResourceLocation location) {
		final String path = location.getResourcePath();
		if (!path.endsWith(EXTENSION) || !path.startsWith(BLOCK_PATH) && !path.startsWith(ITEM_PATH) && !path.startsWith(BOAT_PATH)) {
			return false;
		}
		try (final InputStream inputStream = getInputStream(location)) {
			return inputStream != null;
		} catch (IOException ignored) {
			return false;
		}
	}

	@Override
	public Set<String> getResourceDomains() {
		return ImmutableSet.of("minecraft");
	}

	@Nullable
	@Override
	public IMetadataSection getPackMetadata(IMetadataSerializer metadataSerializer, String section) {
		return null;
	}

	@Override
	public BufferedImage getPackImage() throws IOException {
		throw new FileNotFoundException("pack.png");
	}

	@Override
	public String getPackName() {
		return "Minecraft Transit Railway: textures of newer versions";
	}

	private static String getName(String path, String prefix) {
		return path.substring(prefix.length(), path.length() - EXTENSION.length());
	}

	private static InputStream open(String directory, String name) throws IOException {
		return Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(String.format("textures/%s/%s%s", directory, name, EXTENSION))).getInputStream();
	}

	private static void copy(String name, String oldName) {
		BLOCKS.put(name, () -> open("blocks", oldName));
	}

	private static void noise(String name, int color, int strength) {
		BLOCKS.put(name, () -> {
			final BufferedImage image = new BufferedImage(DEFAULT_SIZE, DEFAULT_SIZE, BufferedImage.TYPE_INT_ARGB);
			final Random random = new Random(name.hashCode());
			for (int x = 0; x < DEFAULT_SIZE; x++) {
				for (int y = 0; y < DEFAULT_SIZE; y++) {
					image.setRGB(x, y, adjust(color, random.nextInt(strength * 2 + 1) - strength));
				}
			}
			return write(image);
		});
	}

	/**
	 * Uses the pattern of another texture.
	 *
	 * @param color    the average color
	 * @param contrast how much of the original pattern to keep
	 */
	private static void tint(String name, String oldName, int color, float contrast, @Nullable Border border) {
		BLOCKS.put(name, () -> {
			final BufferedImage oldImage;
			try (final InputStream inputStream = open("blocks", oldName)) {
				oldImage = ImageIO.read(inputStream);
			}
			final int size = oldImage.getWidth();
			long total = 0;
			for (int x = 0; x < size; x++) {
				for (int y = 0; y < size; y++) {
					total += getBrightness(oldImage.getRGB(x, y));
				}
			}
			final int average = (int) (total / (size * size));

			final BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			for (int x = 0; x < size; x++) {
				for (int y = 0; y < size; y++) {
					final int borderBrightness = border == null ? 0 : border.getBrightness(x * DEFAULT_SIZE / size, y * DEFAULT_SIZE / size);
					image.setRGB(x, y, adjust(color, Math.round((getBrightness(oldImage.getRGB(x, y)) - average) * contrast) + borderBrightness));
				}
			}
			return write(image);
		});
	}

	/**
	 * In this version, there is only one kind of boat and its texture has another layout. Boats are made of planks, so every part of the boat is filled with them and has a darker edge.
	 */
	private static void boat(String name, Texture planks) {
		BOATS.put(name, () -> {
			final BufferedImage planksImage;
			try (final InputStream inputStream = planks.open()) {
				planksImage = ImageIO.read(inputStream);
			}
			final int size = planksImage.getWidth();
			final int scale = Math.max(1, size / DEFAULT_SIZE);
			final BufferedImage image = new BufferedImage(BOAT_WIDTH * scale, BOAT_HEIGHT * scale, BufferedImage.TYPE_INT_ARGB);
			for (int x = 0; x < image.getWidth(); x++) {
				for (int y = 0; y < image.getHeight(); y++) {
					image.setRGB(x, y, planksImage.getRGB(x % size, y % size));
				}
			}
			for (final int[] part : BOAT_PARTS) {
				final int width = part[2];
				final int height = part[3];
				final int depth = part[4];
				final int sideY = part[1] + depth;
				drawEdge(image, scale, part[0] + depth, part[1], width, depth);
				drawEdge(image, scale, part[0] + depth + width, part[1], width, depth);
				drawEdge(image, scale, part[0], sideY, depth, height);
				drawEdge(image, scale, part[0] + depth, sideY, width, height);
				drawEdge(image, scale, part[0] + depth + width, sideY, depth, height);
				drawEdge(image, scale, part[0] + depth * 2 + width, sideY, width, height);
			}
			return write(image);
		});
	}

	/**
	 * Faces that are too thin to have a middle stay the same.
	 */
	private static void drawEdge(BufferedImage image, int scale, int startX, int startY, int width, int height) {
		if (width > 2 && height > 2) {
			for (int x = startX * scale; x < (startX + width) * scale; x++) {
				for (int y = startY * scale; y < (startY + height) * scale; y++) {
					if (x < (startX + 1) * scale || y < (startY + 1) * scale || x >= (startX + width - 1) * scale || y >= (startY + height - 1) * scale) {
						image.setRGB(x, y, adjust(image.getRGB(x, y), BOAT_EDGE_BRIGHTNESS));
					}
				}
			}
		}
	}

	private static int getBrightness(int color) {
		return ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3;
	}

	private static int adjust(int color, int amount) {
		int result = 0xFF;
		for (int shift = 16; shift >= 0; shift -= 8) {
			result = result << 8 | Math.max(0, Math.min(0xFF, (color >> shift & 0xFF) + amount));
		}
		return result;
	}

	private static InputStream write(BufferedImage image) throws IOException {
		final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		ImageIO.write(image, "png", outputStream);
		return new ByteArrayInputStream(outputStream.toByteArray());
	}

	private enum Border {
		TILE {
			@Override
			int getBrightness(int x, int y) {
				return x == DEFAULT_SIZE - 1 || y == DEFAULT_SIZE - 1 ? -24 : x == 0 || y == 0 ? 14 : 0;
			}
		},
		BRICKS {
			@Override
			int getBrightness(int x, int y) {
				final int row = y / 4;
				return y % 4 == 3 || (x + (row % 2 == 0 ? 0 : 4)) % 8 == 7 ? -26 : 0;
			}
		};

		abstract int getBrightness(int x, int y);
	}

	@FunctionalInterface
	private interface Texture {

		InputStream open() throws IOException;
	}
}
