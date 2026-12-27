package org.mtr.mapping.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.mtr.core.data.Depot;
import org.mtr.core.data.PathData;
import org.mtr.core.data.Siding;
import org.mtr.core.data.Vehicle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArraySet;
import org.mtr.mapping.impl.PathVersion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;

/**
 * A cable car depot sends out a cabin every eight seconds. If the route repeats indefinitely, the cabins never come back, so there were more and more of them until the server froze or crashed.
 * This stops when the cabins have filled the whole loop. Worlds that already have too many of them lose the ones in between.
 *
 * @see FileLoaderMixin for the path version
 */
@Mixin(value = Siding.class, remap = false)
public abstract class SidingMixin implements PathVersion {

	@Shadow
	@Final
	private ObjectArraySet<Vehicle> vehicles;
	@Shadow
	@Final
	private ObjectArrayList<PathData> pathMainRoute;

	/**
	 * Saved cabins may be slightly closer to each other than the interval because the simulation is not continuous.
	 */
	@Unique
	private static final double MTR$MIN_SPACING = 0.9;
	@Unique
	private int mtr$pathVersion;

	@Shadow
	public abstract double getTimeAlongRoute(double railProgress);

	@Shadow
	abstract long getRepeatInterval(long defaultAmount);

	@Inject(method = "simulateTrain", at = @At("HEAD"))
	private void mtr$removeExcessCabins(CallbackInfo callbackInfo) {
		final long maxCabins = mtr$getMaxCabins();
		if (vehicles.size() > maxCabins) {
			final ObjectArrayList<Vehicle> sortedVehicles = new ObjectArrayList<>(vehicles);
			sortedVehicles.removeIf(vehicle -> !vehicle.getIsOnRoute());
			sortedVehicles.sort(Comparator.comparingDouble(SidingMixin::mtr$getRailProgress));
			vehicles.clear();
			double lastTime = Double.NEGATIVE_INFINITY;
			for (final Vehicle vehicle : sortedVehicles) {
				final double time = getTimeAlongRoute(mtr$getRailProgress(vehicle));
				if (vehicles.size() < maxCabins && time - lastTime >= getRepeatInterval(0) * MTR$MIN_SPACING) {
					vehicles.add(vehicle);
					lastTime = time;
				}
			}
		}
	}

	/**
	 * The first call is about removing vehicles, the second one is about adding them.
	 */
	@ModifyExpressionValue(method = "simulateTrain", at = @At(value = "INVOKE", target = "Lorg/mtr/core/data/Siding;getIsUnlimited()Z", ordinal = 1))
	private boolean mtr$limitCabins(boolean isUnlimited) {
		return isUnlimited && vehicles.size() < mtr$getMaxCabins();
	}

	@Inject(method = "finishGeneratingPath", at = @At("RETURN"))
	private void mtr$markPathAsChanged(boolean failed, CallbackInfo callbackInfo) {
		mtr$increasePathVersion();
		final Depot depot = mtr$getThis().area;
		if (depot != null) {
			((PathVersion) (Object) depot).mtr$increasePathVersion();
		}
	}

	@Override
	public int mtr$getPathVersion() {
		return mtr$pathVersion;
	}

	@Override
	public void mtr$increasePathVersion() {
		mtr$pathVersion++;
	}

	@Unique
	private long mtr$getMaxCabins() {
		final Siding siding = mtr$getThis();
		if (siding.area == null || !siding.area.getRepeatInfinitely() || !siding.getTransportMode().continuousMovement) {
			return Long.MAX_VALUE;
		}
		if (pathMainRoute.isEmpty()) {
			return 1;
		}
		final double loopTime = getTimeAlongRoute(pathMainRoute.get(pathMainRoute.size() - 1).getEndDistance()) - getTimeAlongRoute(pathMainRoute.get(0).getStartDistance());
		return Math.max(1, (long) (loopTime / getRepeatInterval(0)));
	}

	@Unique
	private Siding mtr$getThis() {
		return (Siding) (Object) this;
	}

	@Unique
	private static double mtr$getRailProgress(Vehicle vehicle) {
		return ((VehicleSchemaAccessor) vehicle).mtr$getRailProgress();
	}
}
