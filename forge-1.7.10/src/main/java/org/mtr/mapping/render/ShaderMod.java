package org.mtr.mapping.render;

import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Asks Angelica, which adds shader packs to this version and has the API of Iris. The mod also works without it.
 */
public final class ShaderMod {

	private static final String PROGRAMS_CLASS = "net.coderbot.iris.layer.GbufferPrograms";
	private static final MethodHandle IS_RENDERING_SHADOW_PASS = findShadowPassMethod();
	private static final MethodHandle SETUP_BEACON_BEAM = findSetupBeaconBeamMethod();
	private static final MethodHandle TEARDOWN_BEACON_BEAM = findTeardownBeaconBeamMethod();

	private static boolean hasLogged;

	private ShaderMod() {
	}

	static boolean isInstalled() {
		return IS_RENDERING_SHADOW_PASS != null;
	}

	public static boolean isRenderingShadows() {
		if (IS_RENDERING_SHADOW_PASS == null) {
			return false;
		}
		try {
			return (boolean) IS_RENDERING_SHADOW_PASS.invokeExact();
		} catch (Throwable e) {
			logOnce(e);
			return false;
		}
	}

	/**
	 * Shader packs draw beacon beams with a different program than entities. Newer versions of Iris recognise them by their render layer.
	 */
	static void beginBeaconBeam() {
		invoke(SETUP_BEACON_BEAM);
	}

	static void endBeaconBeam() {
		invoke(TEARDOWN_BEACON_BEAM);
	}

	private static void invoke(@Nullable MethodHandle methodHandle) {
		if (methodHandle != null) {
			try {
				methodHandle.invokeExact();
			} catch (Throwable e) {
				logOnce(e);
			}
		}
	}

	/**
	 * A problem in Angelica should not close the game, and these methods are called several times per frame.
	 */
	private static void logOnce(Throwable e) {
		if (!hasLogged) {
			hasLogged = true;
			DummyClass.logException(e instanceof Exception exception ? exception : new Exception(e));
		}
	}

	@Nullable
	private static MethodHandle findShadowPassMethod() {
		return find(lookup -> {
			final Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			final Object api = lookup.findStatic(apiClass, "getInstance", MethodType.methodType(apiClass)).invoke();
			return lookup.findVirtual(apiClass, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(api);
		});
	}

	@Nullable
	private static MethodHandle findSetupBeaconBeamMethod() {
		return find(lookup -> {
			final Class<?> conditionClass = Class.forName("net.coderbot.iris.gbuffer_overrides.matching.SpecialCondition");
			final Object condition = conditionClass.getField("BEACON_BEAM").get(null);
			return MethodHandles.insertArguments(lookup.findStatic(Class.forName(PROGRAMS_CLASS), "setupSpecialRenderCondition", MethodType.methodType(void.class, conditionClass)), 0, condition);
		});
	}

	@Nullable
	private static MethodHandle findTeardownBeaconBeamMethod() {
		return find(lookup -> lookup.findStatic(Class.forName(PROGRAMS_CLASS), "teardownSpecialRenderCondition", MethodType.methodType(void.class)));
	}

	@Nullable
	private static MethodHandle find(MethodHandleFinder finder) {
		try {
			return finder.find(MethodHandles.publicLookup());
		} catch (ClassNotFoundException ignored) {
			return null;
		} catch (Throwable e) {
			DummyClass.logException(e instanceof Exception exception ? exception : new Exception(e));
			return null;
		}
	}

	@FunctionalInterface
	private interface MethodHandleFinder {
		MethodHandle find(MethodHandles.Lookup lookup) throws Throwable;
	}
}
