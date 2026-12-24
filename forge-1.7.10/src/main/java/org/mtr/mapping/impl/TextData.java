package org.mtr.mapping.impl;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import org.mtr.mapping.holder.TextFormatting;

import java.util.ArrayList;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A text component with the features of newer versions. It is converted to a vanilla component when it leaves the mod.
 */
public final class TextData {

	private TextStyle style = TextStyle.EMPTY;
	private final String content;
	private final boolean isTranslatable;
	private final Object[] arguments;
	private final List<TextData> siblings = new ArrayList<>();

	private static final Pattern ARGUMENT_PATTERN = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

	private TextData(String content, boolean isTranslatable, Object... arguments) {
		this.content = content;
		this.isTranslatable = isTranslatable;
		this.arguments = arguments;
	}

	public static TextData literal(String text) {
		return new TextData(text, false);
	}

	/**
	 * @param arguments may contain other {@link TextData} objects
	 */
	public static TextData translatable(String key, Object... arguments) {
		// The only vanilla translation used by the mod that has another name in this version
		return new TextData(key.equals("selectWorld.edit") ? "selectServer.edit" : key, true, arguments);
	}

	public TextStyle getStyle() {
		return style;
	}

	public void setStyle(TextStyle style) {
		this.style = style;
	}

	public void append(TextData textData) {
		siblings.add(textData);
	}

	/**
	 * @return the translated text without any formatting
	 */
	public String getString() {
		final StringBuilder stringBuilder = new StringBuilder();
		visit(TextStyle.EMPTY, (text, segmentStyle) -> stringBuilder.append(text));
		return stringBuilder.toString();
	}

	/**
	 * @return the translated text with legacy formatting codes, for example for tooltips
	 */
	public String getFormattedString() {
		final StringBuilder stringBuilder = new StringBuilder();
		visit(TextStyle.EMPTY, (text, segmentStyle) -> {
			final String formattingCodes = segmentStyle.getFormattingCodes();
			stringBuilder.append(formattingCodes).append(text);
			if (!formattingCodes.isEmpty()) {
				stringBuilder.append(TextFormatting.RESET.data);
			}
		});
		return stringBuilder.toString();
	}

	public List<TextSegment> getSegments() {
		final List<TextSegment> segments = new ArrayList<>();
		visit(TextStyle.EMPTY, (text, segmentStyle) -> segments.add(new TextSegment(text, segmentStyle)));
		return segments;
	}

	public IChatComponent toChatComponent() {
		final IChatComponent chatComponent;
		if (isTranslatable) {
			final Object[] newArguments = new Object[arguments.length];
			for (int i = 0; i < arguments.length; i++) {
				newArguments[i] = arguments[i] instanceof TextData textData ? textData.toChatComponent() : arguments[i];
			}
			chatComponent = new ChatComponentTranslation(content, newArguments);
		} else {
			chatComponent = new ChatComponentText(content);
		}

		final ChatStyle chatStyle = new ChatStyle();
		final TextFormatting closestColor = style.getClosestColor();
		if (closestColor != null) {
			chatStyle.setColor(closestColor.data);
		}
		if (style.bold()) {
			chatStyle.setBold(true);
		}
		if (style.italic()) {
			chatStyle.setItalic(true);
		}
		if (style.underlined()) {
			chatStyle.setUnderlined(true);
		}
		if (style.strikethrough()) {
			chatStyle.setStrikethrough(true);
		}
		if (style.obfuscated()) {
			chatStyle.setObfuscated(true);
		}
		chatComponent.setChatStyle(chatStyle);
		siblings.forEach(sibling -> chatComponent.appendSibling(sibling.toChatComponent()));
		return chatComponent;
	}

	public static String translate(String key, Object... arguments) {
		final String translation = getTranslation(key);
		try {
			return String.format(translation, arguments);
		} catch (IllegalFormatException e) {
			return translation;
		}
	}

	private void visit(TextStyle parentStyle, BiConsumer<String, TextStyle> consumer) {
		final TextStyle combinedStyle = style.withParent(parentStyle);
		if (isTranslatable) {
			visitTranslation(combinedStyle, consumer);
		} else if (!content.isEmpty()) {
			consumer.accept(content, combinedStyle);
		}
		siblings.forEach(sibling -> sibling.visit(combinedStyle, consumer));
	}

	/**
	 * Arguments keep their own style.
	 */
	private void visitTranslation(TextStyle combinedStyle, BiConsumer<String, TextStyle> consumer) {
		final String translation = getTranslation(content);
		final Matcher matcher = ARGUMENT_PATTERN.matcher(translation);
		final List<Runnable> parts = new ArrayList<>();
		final StringBuilder stringBuilder = new StringBuilder();
		int position = 0;
		int nextArgument = 0;

		while (matcher.find()) {
			stringBuilder.append(translation, position, matcher.start());
			position = matcher.end();
			if (matcher.group().equals("%%")) {
				stringBuilder.append('%');
			} else {
				final int argumentIndex = matcher.group(1) == null ? nextArgument++ : Integer.parseInt(matcher.group(1)) - 1;
				if (!"s".equals(matcher.group(2)) || argumentIndex < 0 || argumentIndex >= arguments.length) {
					// Same as newer versions, show the translation as it is if it is invalid
					consumer.accept(translation, combinedStyle);
					return;
				} else if (arguments[argumentIndex] instanceof TextData textData) {
					final String text = stringBuilder.toString();
					stringBuilder.setLength(0);
					parts.add(() -> {
						if (!text.isEmpty()) {
							consumer.accept(text, combinedStyle);
						}
						textData.visit(combinedStyle, consumer);
					});
				} else {
					stringBuilder.append(arguments[argumentIndex]);
				}
			}
		}

		parts.forEach(Runnable::run);
		stringBuilder.append(translation, position, translation.length());
		if (!stringBuilder.isEmpty()) {
			consumer.accept(stringBuilder.toString(), combinedStyle);
		}
	}

	private static String getTranslation(String key) {
		// Line breaks are escaped because language files have one entry per line in this version
		return StatCollector.translateToLocal(key).replace("\\n", "\n");
	}

	/**
	 * Shows the translation key instead of the translation.
	 */
	@Override
	public String toString() {
		return isTranslatable ? String.format("TranslatableComponent{key='%s'}", content) : String.format("TextComponent{text='%s'}", content);
	}
}
