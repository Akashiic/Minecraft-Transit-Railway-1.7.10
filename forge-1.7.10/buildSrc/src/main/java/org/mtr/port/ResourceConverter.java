package org.mtr.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Converts the few upstream resources whose format does not exist in Minecraft 1.7.10. Everything else is packaged as it is.
 */
public final class ResourceConverter {

	private ResourceConverter() {
	}

	/**
	 * @param fabric       {@code fabric/src/main}
	 * @param translations the translations that the upstream build downloads from Crowdin
	 * @param vanillaTranslations the names of newer vanilla blocks that are used by the mod
	 * @param output       the generated resources directory
	 */
	public static void convert(Path fabric, Path translations, Path vanillaTranslations, Path output) throws IOException {
		convertLanguages(output.resolve("assets/mtr/lang"), fabric.resolve("resources/assets/mtr/lang"), translations, vanillaTranslations);
		SourceGenerator.write(output.resolve("assets/mtr/mtr_custom_resources.json"), SourceGenerator.generateCustomResources(fabric));
		SourceGenerator.write(output.resolve("assets/mtr/font/mtr.json"), SourceGenerator.read(fabric.resolve("font_template.json")).replace("@type@", "legacy_unicode"));
		SourceGenerator.write(output.resolve("assets/mtr/sounds.json"), convertSounds(SourceGenerator.read(fabric.resolve("resources/assets/mtr/sounds.json"))));
		SourceGenerator.write(output.resolve("recipes/mtr.json"), collectRecipes(fabric.resolve("resources/data")));
	}

	/**
	 * In Minecraft 1.7.10, the volume category is a part of the sound instead of being chosen when it is played. The mod always uses the same one.
	 */
	private static String convertSounds(String sounds) {
		final JsonObject jsonObject = JsonParser.parseString(sounds).getAsJsonObject();
		jsonObject.entrySet().forEach(entry -> entry.getValue().getAsJsonObject().addProperty("category", "block"));
		return jsonObject.toString();
	}

	/**
	 * Puts all recipes into one file because the files in a mod cannot be listed.
	 */
	private static String collectRecipes(Path data) throws IOException {
		final List<Path> files;
		try (final Stream<Path> stream = Files.walk(data)) {
			files = stream.filter(path -> path.getParent().getFileName().toString().equals("recipes") && path.toString().endsWith(".json")).sorted().toList();
		}
		final JsonArray jsonArray = new JsonArray();
		for (final Path file : files) {
			jsonArray.add(JsonParser.parseString(SourceGenerator.read(file)));
		}
		return jsonArray.toString();
	}

	/**
	 * {@code en_us.json} to {@code en_US.lang}
	 *
	 * @param inputs folders with translations, which are merged for each language
	 */
	private static void convertLanguages(Path output, Path... inputs) throws IOException {
		final Map<String, StringBuilder> languages = new TreeMap<>();
		for (final Path input : inputs) {
			final List<Path> files;
			try (final Stream<Path> stream = Files.list(input)) {
				files = stream.filter(path -> path.toString().endsWith(".json")).sorted().toList();
			}

			for (final Path file : files) {
				final String[] code = file.getFileName().toString().replace(".json", "").split("_");
				final StringBuilder stringBuilder = languages.computeIfAbsent(code[0] + "_" + code[1].toUpperCase(Locale.ENGLISH), key -> new StringBuilder());
				JsonParser.parseString(SourceGenerator.read(file)).getAsJsonObject().entrySet().forEach(entry -> stringBuilder.append(entry.getKey()).append('=').append(entry.getValue().getAsString().replace("\r", "").replace("\n", "\\n")).append('\n'));
			}
		}

		for (final Map.Entry<String, StringBuilder> language : languages.entrySet()) {
			SourceGenerator.write(output.resolve(language.getKey() + ".lang"), language.getValue().toString());
		}
	}
}
