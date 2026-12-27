package org.mtr.mod.solid;

import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.Box;
import org.mtr.mapping.mapper.OptimizedModel;
import org.mtr.mod.Init;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * The shapes of a vehicle resource. They are kept after the model has been unloaded.
 */
public final class CarShapeCache {

	private final Map<Integer, CompletableFuture<CarShape>> shapes = new HashMap<>();

	private static final int VERTICES_PER_CUBE = 24;
	private static final int MAX_CARS = 1 << 15;

	/**
	 * Finding the walls takes some time, so it is not done in the client thread.
	 *
	 * @param materialGroups the cubes of the model without the doors
	 * @param objModels      the other parts of the model
	 */
	public void create(
			int carNumber, int totalCars, ObjectArrayList<Box> floors, ObjectArrayList<Box> doorways,
			Stream<OptimizedModel.MaterialGroup> materialGroups, Stream<OptimizedModel.ObjModel> objModels,
			boolean hasGangway1, boolean hasGangway2, double width, double length, String id
	) {
		shapes.computeIfAbsent(getKey(carNumber, totalCars), key -> {
			final List<SolidBox> solidFloors = floors.stream().map(CarShapeCache::toSolidBox).toList();
			final List<SolidBox> solidDoorways = doorways.stream().map(CarShapeCache::toSolidBox).toList();
			final List<double[][]> cubes = new ArrayList<>();
			materialGroups.forEach(materialGroup -> {
				final List<double[]> vertices = new ArrayList<>();
				materialGroup.iterateVertices((x, y, z) -> vertices.add(new double[]{-x, -y, z}));
				for (int i = 0; i + VERTICES_PER_CUBE <= vertices.size(); i += VERTICES_PER_CUBE) {
					cubes.add(vertices.subList(i, i + VERTICES_PER_CUBE).toArray(new double[0][]));
				}
			});
			final double[] roofY = {Double.NaN};
			objModels.forEach(objModel -> objModel.iterateVertices((x, y, z) -> roofY[0] = Double.isNaN(roofY[0]) ? -y : Math.max(roofY[0], -y)));
			return CompletableFuture.supplyAsync(() -> CarShapeBuilder.build(solidFloors, solidDoorways, cubes.stream().map(CarShapeBuilder.Cube::new).toList(), hasGangway1, hasGangway2, width, length, roofY[0])).whenComplete((shape, throwable) -> {
				if (throwable != null) {
					Init.LOGGER.error("[{}] Cannot find the walls of this vehicle, players will fall through it", id, throwable);
				}
			});
		});
	}

	/**
	 * @param wait whether to wait until the shape is ready
	 */
	@Nullable
	public CarShape get(int carNumber, int totalCars, boolean wait) {
		final CompletableFuture<CarShape> shape = shapes.get(getKey(carNumber, totalCars));
		if (shape == null || shape.isCompletedExceptionally()) {
			return null;
		}
		return wait ? shape.exceptionally(throwable -> null).join() : shape.getNow(null);
	}

	public boolean contains(int carNumber, int totalCars) {
		return shapes.containsKey(getKey(carNumber, totalCars));
	}

	private static int getKey(int carNumber, int totalCars) {
		return totalCars * MAX_CARS + carNumber;
	}

	private static SolidBox toSolidBox(Box box) {
		return new SolidBox(box.getMinXMapped(), box.getMinYMapped(), box.getMinZMapped(), box.getMaxXMapped(), box.getMaxYMapped(), box.getMaxZMapped());
	}
}
