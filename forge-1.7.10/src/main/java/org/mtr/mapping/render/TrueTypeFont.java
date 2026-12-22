package org.mtr.mapping.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.mtr.mapping.impl.TextStyle;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads fonts that are defined the same way as in newer versions, for example {@code assets/mtr/font/mtr.json}. Only TrueType fonts are supported.
 */
public final class TrueTypeFont {

	private final List<Provider> providers = new ArrayList<>();
	private final Map<Integer, Glyph> glyphs = new HashMap<>();

	private static final Map<ResourceLocation, TrueTypeFont> FONTS = new HashMap<>();
	private static final List<Page> PAGES = new ArrayList<>();
	private static final int PAGE_SIZE = 512;
	private static final int PADDING = 1;
	private static final int MAX_REFERENCE_DEPTH = 2;
	/**
	 * Newer versions draw glyphs this much higher than the position of the text.
	 */
	private static final int BASELINE_OFFSET = 3;
	private static final int LINE_HEIGHT = 9;
	private static final float SHADOW_BRIGHTNESS = 0.25F;
	private static final float ITALIC_SLANT = 0.25F;
	private static final int SPACE_WIDTH = 4;

	private TrueTypeFont(ResourceLocation identifier) {
		load(identifier, 0);
	}

	/**
	 * @return {@code null} if the font does not exist, in which case the default font should be used
	 */
	@Nullable
	public static TrueTypeFont get(ResourceLocation identifier) {
		final TrueTypeFont trueTypeFont = FONTS.computeIfAbsent(identifier, TrueTypeFont::new);
		return trueTypeFont.providers.isEmpty() ? null : trueTypeFont;
	}

	/**
	 * Called when resource packs are reloaded.
	 */
	public static void clear() {
		FONTS.clear();
		PAGES.forEach(page -> TextureUtil.deleteTexture(page.textureId));
		PAGES.clear();
	}

	private void load(ResourceLocation identifier, int depth) {
		final JsonObject fontObject;
		try (final InputStream inputStream = open(identifier.getResourceDomain(), String.format("font/%s.json", identifier.getResourcePath()))) {
			fontObject = new JsonParser().parse(new InputStreamReader(inputStream, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			DummyClass.logException(e);
			return;
		}

		for (final JsonElement providerElement : fontObject.getAsJsonArray("providers")) {
			try {
				final JsonObject providerObject = providerElement.getAsJsonObject();
				final String type = providerObject.get("type").getAsString();
				if (type.equals("ttf")) {
					providers.add(new Provider(providerObject));
				} else if (type.equals("reference") && depth < MAX_REFERENCE_DEPTH) {
					load(new ResourceLocation(providerObject.get("id").getAsString()), depth + 1);
				}
			} catch (Exception e) {
				DummyClass.logException(e);
			}
		}
	}

	public float draw(String text, TextStyle style, float x, float y, int color, boolean shadow) {
		if (shadow) {
			final int shadowColor = color & 0xFF000000 | scaleColor(color >> 16) << 16 | scaleColor(color >> 8) << 8 | scaleColor(color);
			draw(text, style, x + 1, y + 1, shadowColor);
		}
		return draw(text, style, x, y, color);
	}

	private float draw(String text, TextStyle style, float x, float y, int color) {
		final Tessellator tessellator = Tessellator.instance;
		float currentX = x;
		int lastTextureId = -1;

		// Creating a glyph binds a texture, so this has to happen before anything is drawn
		final Glyph[] textGlyphs = text.codePoints().mapToObj(this::getGlyph).toArray(Glyph[]::new);
		for (final Glyph glyph : textGlyphs) {
			if (glyph.page != null) {
				if (glyph.page.textureId != lastTextureId) {
					if (lastTextureId >= 0) {
						tessellator.draw();
					}
					lastTextureId = glyph.page.textureId;
					GL11.glBindTexture(GL11.GL_TEXTURE_2D, lastTextureId);
					GL11.glColor4f(1, 1, 1, 1);
					tessellator.startDrawingQuads();
				}
				tessellator.setColorRGBA(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >> 24 & 0xFF);
				glyph.draw(tessellator, currentX, y, style.italic());
				if (style.bold()) {
					glyph.draw(tessellator, currentX + 1, y, style.italic());
				}
			}
			currentX += glyph.advance + (style.bold() ? 1 : 0);
		}
		if (lastTextureId >= 0) {
			tessellator.draw();
		}

		if (style.underlined() || style.strikethrough()) {
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			tessellator.startDrawingQuads();
			tessellator.setColorRGBA(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >> 24 & 0xFF);
			if (style.underlined()) {
				drawLine(tessellator, x, currentX, y + LINE_HEIGHT - 1);
			}
			if (style.strikethrough()) {
				drawLine(tessellator, x, currentX, y + LINE_HEIGHT / 2F - 1);
			}
			tessellator.draw();
			GL11.glEnable(GL11.GL_TEXTURE_2D);
		}
		return currentX;
	}

	public float getWidth(String text, TextStyle style) {
		float width = 0;
		for (final int codePoint : text.codePoints().toArray()) {
			width += getGlyph(codePoint).advance + (style.bold() ? 1 : 0);
		}
		return width;
	}

	private Glyph getGlyph(int codePoint) {
		return glyphs.computeIfAbsent(codePoint, key -> {
			for (final Provider provider : providers) {
				if (provider.font.canDisplay(codePoint)) {
					return provider.createGlyph(codePoint);
				}
			}
			return new Glyph(null, SPACE_WIDTH, 0, 0, 0, 0, 0, 0, 0, 0);
		});
	}

	private static void drawLine(Tessellator tessellator, float x1, float x2, float y) {
		tessellator.addVertex(x1, y + 1, 0);
		tessellator.addVertex(x2, y + 1, 0);
		tessellator.addVertex(x2, y, 0);
		tessellator.addVertex(x1, y, 0);
	}

	private static int scaleColor(int component) {
		return (int) ((component & 0xFF) * SHADOW_BRIGHTNESS);
	}

	private static InputStream open(String namespace, String path) throws Exception {
		return Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(namespace, path)).getInputStream();
	}

	private static final class Provider {

		private final Font font;
		private final float oversample;
		private final float ascent;
		private final float shiftX;
		private final float shiftY;
		private static final FontRenderContext FONT_RENDER_CONTEXT = new FontRenderContext(null, true, true);
		private static final int DEFAULT_SIZE = 11;
		private static final int REFERENCE_SIZE = 100;

		private Provider(JsonObject providerObject) throws Exception {
			final ResourceLocation file = new ResourceLocation(providerObject.get("file").getAsString());
			final float size = providerObject.has("size") ? providerObject.get("size").getAsFloat() : DEFAULT_SIZE;
			oversample = providerObject.has("oversample") ? providerObject.get("oversample").getAsFloat() : 1;
			final JsonArray shiftArray = providerObject.getAsJsonArray("shift");
			shiftX = shiftArray == null ? 0 : shiftArray.get(0).getAsFloat();
			shiftY = shiftArray == null ? 0 : shiftArray.get(1).getAsFloat();

			try (final InputStream inputStream = open(file.getResourceDomain(), "font/" + file.getResourcePath())) {
				// The size is the total height of the font, not the em size
				final Font referenceFont = Font.createFont(Font.TRUETYPE_FONT, inputStream).deriveFont((float) REFERENCE_SIZE);
				final LineMetrics referenceMetrics = referenceFont.getLineMetrics("A", FONT_RENDER_CONTEXT);
				final float scale = size * oversample / (referenceMetrics.getAscent() + referenceMetrics.getDescent());
				font = referenceFont.deriveFont(REFERENCE_SIZE * scale);
				ascent = referenceMetrics.getAscent() * scale;
			}
		}

		private Glyph createGlyph(int codePoint) {
			final GlyphVector glyphVector = font.createGlyphVector(FONT_RENDER_CONTEXT, new String(Character.toChars(codePoint)));
			final float advance = glyphVector.getGlyphMetrics(0).getAdvance() / oversample;
			final java.awt.Rectangle bounds = glyphVector.getPixelBounds(FONT_RENDER_CONTEXT, 0, 0);
			if (bounds.isEmpty()) {
				return new Glyph(null, advance, 0, 0, 0, 0, 0, 0, 0, 0);
			}

			final BufferedImage bufferedImage = new BufferedImage(Math.min(bounds.width, PAGE_SIZE - PADDING), Math.min(bounds.height, PAGE_SIZE - PADDING), BufferedImage.TYPE_INT_ARGB);
			final Graphics2D graphics = bufferedImage.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setColor(Color.WHITE);
			graphics.drawGlyphVector(glyphVector, -bounds.x, -bounds.y);
			graphics.dispose();

			return Page.add(
					bufferedImage,
					advance,
					bounds.x / oversample + shiftX,
					(ascent + bounds.y) / oversample + shiftY - BASELINE_OFFSET,
					bufferedImage.getWidth() / oversample,
					bufferedImage.getHeight() / oversample
			);
		}
	}

	private record Glyph(@Nullable Page page, float advance, float x, float y, float width, float height, float u1, float v1, float u2, float v2) {

		private void draw(Tessellator tessellator, float offsetX, float offsetY, boolean italic) {
			final float x1 = offsetX + x;
			final float y1 = offsetY + y;
			final float x2 = x1 + width;
			final float y2 = y1 + height;
			final float slantTop = italic ? 1 - ITALIC_SLANT * y : 0;
			final float slantBottom = italic ? 1 - ITALIC_SLANT * (y + height) : 0;
			tessellator.addVertexWithUV(x1 + slantTop, y1, 0, u1, v1);
			tessellator.addVertexWithUV(x1 + slantBottom, y2, 0, u1, v2);
			tessellator.addVertexWithUV(x2 + slantBottom, y2, 0, u2, v2);
			tessellator.addVertexWithUV(x2 + slantTop, y1, 0, u2, v1);
		}
	}

	private static final class Page {

		private int x;
		private int y;
		private int rowHeight;
		private final int textureId;

		private Page() {
			textureId = GL11.glGenTextures();
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, PAGE_SIZE, PAGE_SIZE, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, BufferUtils.createIntBuffer(PAGE_SIZE * PAGE_SIZE));
		}

		private static Glyph add(BufferedImage bufferedImage, float advance, float glyphX, float glyphY, float glyphWidth, float glyphHeight) {
			final int width = bufferedImage.getWidth();
			final int height = bufferedImage.getHeight();
			Page page = PAGES.isEmpty() ? null : PAGES.get(PAGES.size() - 1);
			if (page != null && page.x + width > PAGE_SIZE) {
				page.x = 0;
				page.y += page.rowHeight + PADDING;
				page.rowHeight = 0;
			}
			if (page == null || page.y + height > PAGE_SIZE) {
				page = new Page();
				PAGES.add(page);
			}

			final IntBuffer intBuffer = BufferUtils.createIntBuffer(width * height);
			intBuffer.put(bufferedImage.getRGB(0, 0, width, height, null, 0, width));
			intBuffer.flip();
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, page.textureId);
			GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, page.x, page.y, width, height, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, intBuffer);

			final Glyph glyph = new Glyph(
					page, advance, glyphX, glyphY, glyphWidth, glyphHeight,
					(float) page.x / PAGE_SIZE, (float) page.y / PAGE_SIZE,
					(float) (page.x + width) / PAGE_SIZE, (float) (page.y + height) / PAGE_SIZE
			);
			page.x += width + PADDING;
			page.rowHeight = Math.max(page.rowHeight, height);
			return glyph;
		}
	}
}
