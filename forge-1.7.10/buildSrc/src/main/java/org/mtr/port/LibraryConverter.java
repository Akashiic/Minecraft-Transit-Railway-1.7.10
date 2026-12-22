package org.mtr.port;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * The simulation core uses methods of the logger that do not exist in the version of Log4j that comes with Minecraft 1.7.10. This redirects them to {@code org.mtr.mapping.impl.LoggerBridge}.
 */
public final class LibraryConverter {

	private static final String LOGGER = "org/apache/logging/log4j/Logger";
	private static final String BRIDGE = "org/mtr/mapping/impl/LoggerBridge";
	private static final String FORMAT_PREFIX = "(Ljava/lang/String;Ljava/lang/Object;";

	private LibraryConverter() {
	}

	public static void convert(Path input, Path output) throws IOException {
		Files.createDirectories(output.getParent());
		try (final JarFile jarFile = new JarFile(input.toFile()); final JarOutputStream outputStream = new JarOutputStream(Files.newOutputStream(output))) {
			final Enumeration<JarEntry> entries = jarFile.entries();
			while (entries.hasMoreElements()) {
				final JarEntry entry = entries.nextElement();
				if (!entry.isDirectory()) {
					final byte[] data = jarFile.getInputStream(entry).readAllBytes();
					final JarEntry newEntry = new JarEntry(entry.getName());
					newEntry.setTime(entry.getTime());
					outputStream.putNextEntry(newEntry);
					outputStream.write(entry.getName().endsWith(".class") ? convertClass(data) : data);
					outputStream.closeEntry();
				}
			}
		}
	}

	private static byte[] convertClass(byte[] data) {
		final ClassReader classReader = new ClassReader(data);
		final ClassWriter classWriter = new ClassWriter(classReader, 0);
		classReader.accept(new ClassVisitor(Opcodes.ASM9, classWriter) {
			@Override
			public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
				return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
					@Override
					public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
						if (owner.equals(LOGGER) && descriptor.startsWith(FORMAT_PREFIX)) {
							super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, name, String.format("(L%s;%s", LOGGER, descriptor.substring(1)), false);
						} else {
							super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
						}
					}
				};
			}
		}, 0);
		return classWriter.toByteArray();
	}
}
