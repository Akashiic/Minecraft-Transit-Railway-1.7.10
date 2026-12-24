package org.mtr.mapping.mapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.FallbackResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.tool.DummyClass;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

public final class ResourceManagerHelper extends DummyClass {

	/**
	 * There is no automatic conversion of resource packs, so this is always the version of the game.
	 */
	private static final int RESOURCE_PACK_VERSION = 1;

	public static void readResource(Identifier identifier, Consumer<InputStream> consumer) {
		try {
			readResource(Minecraft.getMinecraft().getResourceManager().getResource(identifier.data), consumer);
		} catch (FileNotFoundException ignored) {
			// Same as newer versions, the consumer is not called
		} catch (Exception e) {
			logException(e);
		}
	}

	public static String readResource(Identifier identifier) {
		final String[] string = {""};
		readResource(identifier, inputStream -> {
			try {
				string[0] = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
			} catch (Exception e) {
				logException(e);
			}
		});
		return string[0];
	}

	/**
	 * Reads the resource from every resource pack that has it, starting with the one with the lowest priority.
	 */
	public static void readAllResources(Identifier identifier, Consumer<InputStream> consumer) {
		try {
			for (final Object resource : Minecraft.getMinecraft().getResourceManager().getAllResources(identifier.data)) {
				readResource((IResource) resource, consumer);
			}
		} catch (FileNotFoundException ignored) {
			// Nothing to read
		} catch (Exception e) {
			logException(e);
		}
	}

	/**
	 * Minecraft 1.7.10 cannot list resources, so this only finds the ones in files and folders, not the ones that are created by other mods.
	 */
	public static void readDirectory(String path, BiConsumer<Identifier, InputStream> consumer) {
		if (Minecraft.getMinecraft().getResourceManager() instanceof SimpleReloadableResourceManager resourceManager) {
			resourceManager.domainResourceManagers.forEach((domain, fallbackResourceManager) -> {
				final Set<String> resourcePaths = new TreeSet<>();
				final String prefix = String.format("assets/%s/", domain);
				for (final Object resourcePack : (List<?>) ((FallbackResourceManager) fallbackResourceManager).resourcePacks) {
					if (resourcePack instanceof AbstractResourcePack abstractResourcePack) {
						try {
							listResources(abstractResourcePack.resourcePackFile, prefix, path, resourcePaths);
						} catch (Exception e) {
							logException(e);
						}
					}
				}
				resourcePaths.forEach(resourcePath -> {
					final Identifier identifier = new Identifier(new ResourceLocation((String) domain, resourcePath));
					readAllResources(identifier, inputStream -> consumer.accept(identifier, inputStream));
				});
			});
		}
	}

	public static int getResourcePackVersion() {
		return RESOURCE_PACK_VERSION;
	}

	public static int getDataPackVersion() {
		return 0;
	}

	private static void listResources(File resourcePack, String prefix, String path, Set<String> resourcePaths) throws IOException {
		if (resourcePack.isDirectory()) {
			final Path root = resourcePack.toPath().resolve(prefix);
			final Path directory = root.resolve(path);
			if (Files.isDirectory(directory)) {
				try (final Stream<Path> stream = Files.walk(directory)) {
					stream.filter(Files::isRegularFile).forEach(file -> resourcePaths.add(root.relativize(file).toString().replace('\\', '/')));
				}
			}
		} else if (resourcePack.isFile()) {
			try (final ZipFile zipFile = new ZipFile(resourcePack)) {
				zipFile.stream().filter(entry -> !entry.isDirectory() && entry.getName().startsWith(prefix + path + "/")).forEach(entry -> resourcePaths.add(entry.getName().substring(prefix.length())));
			}
		}
	}

	private static void readResource(IResource resource, Consumer<InputStream> consumer) {
		try (final InputStream inputStream = resource.getInputStream()) {
			consumer.accept(inputStream);
		} catch (Exception e) {
			logException(e);
		}
	}
}
