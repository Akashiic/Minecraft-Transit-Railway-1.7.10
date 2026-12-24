package org.mtr.mapping.render;

import org.mtr.mapping.tool.DummyClass;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Asks Angelica, which adds shader packs to this version and has the API of Iris. The mod also works without it.
 */
public final class ShaderMod {

	private static final MethodHandle IS_RENDERING_SHADOW_PASS = findMethod();

	private ShaderMod() {
	}

	public static boolean isRenderingShadows() {
		if (IS_RENDERING_SHADOW_PASS == null) {
			return false;
		}
		try {
			return (boolean) IS_RENDERING_SHADOW_PASS.invokeExact();
		} catch (Throwable e) {
			throw new IllegalStateException(e);
		}
	}

	private static MethodHandle findMethod() {
		try {
			final Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			final MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			final Object api = lookup.findStatic(apiClass, "getInstance", MethodType.methodType(apiClass)).invoke();
			return lookup.findVirtual(apiClass, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(api);
		} catch (ClassNotFoundException ignored) {
			return null;
		} catch (Throwable e) {
			DummyClass.logException(e instanceof Exception exception ? exception : new Exception(e));
			return null;
		}
	}
}
