package org.mtr.mod.solid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Models only define where the floors and doorways are. This finds the walls, the ceiling and the furniture from the cubes of the model.
 * <br>
 * The car is divided into columns of 1/16 block. Columns with a floor, a doorway or a gangway can be walked on, everything else is a wall.
 * Then everything that stands on the floor is added, unless it is too small (poles, handles) or it would block the way to a door.
 */
final class CarShapeBuilder {

	private static final int RESOLUTION = 16;
	private static final int PADDING = 6;
	private static final double PLAYER_HEIGHT = 1.8;
	/**
	 * Half of the width of a player in columns, rounded up
	 */
	private static final int PLAYER_HALF_WIDTH = 5;
	/**
	 * Lower things keep their own height, higher things reach the ceiling
	 */
	private static final double MAX_LOW_HEIGHT = 1;
	/**
	 * Things that start above this height hang from the ceiling
	 */
	private static final double MIN_HANGING_HEIGHT = 1.35;
	private static final double THRESHOLD_HEIGHT = 0.125;
	private static final int MAX_POLE_SIZE = 4;
	private static final int WALL_SKIN = 2;
	private static final double CHECK_BELOW_FLOOR = 0.5;
	private static final int CHECK_HEIGHT = (int) (4.5 * RESOLUTION);
	private static final double DEFAULT_CEILING = 2.5;
	private static final double MIN_CEILING_THICKNESS = 0.1875;
	private static final double BODY_DEPTH = 0.9;
	private static final double RAIL_CLEARANCE = 0.1;
	private static final double WALL_THICKNESS = 0.1875;
	private static final double GANGWAY_WALL_THICKNESS = 0.25;
	private static final double MAX_WALL_EXTENSION = 0.5;
	/**
	 * Thin, because players walk below the upper floor
	 */
	private static final double STOREY_FLOOR_THICKNESS = 0.125;
	/**
	 * Some floors do not reach their doorways along the whole width of the door
	 */
	private static final double MAX_DOORWAY_GAP = 0.375;
	private static final int HEIGHT_STEPS = 8;
	private static final int FULL = 99;

	private final List<SolidBox> floors;
	private final List<SolidBox> doorways;
	private final double carWidth;
	private final double carLength;

	private int sizeX;
	private int sizeZ;
	private int startX;
	private int startZ;
	private double floorY;
	/**
	 * Height of the floor, or NaN where nobody can walk
	 */
	private double[] floorHeights;
	private boolean[] walkable;
	private boolean[] doorColumns;
	private final List<int[]> doorRectangles = new ArrayList<>();
	private SolidBox gangway1;
	private SolidBox gangway2;
	private final List<int[]> gangwayRectangles = new ArrayList<>();

	private CarShapeBuilder(List<SolidBox> floors, List<SolidBox> doorways, double carWidth, double carLength) {
		this.floors = floors;
		this.doorways = doorways;
		this.carWidth = carWidth;
		this.carLength = carLength;
	}

	/**
	 * @param roofY the highest point of the parts of the model that are not made of cubes, or NaN
	 */
	static CarShape build(List<SolidBox> floors, List<SolidBox> doorways, List<Cube> cubes, boolean hasGangway1, boolean hasGangway2, double carWidth, double carLength, double roofY) {
		return new CarShapeBuilder(floors, doorways, carWidth, carLength).build(cubes, hasGangway1, hasGangway2, roofY);
	}

	private CarShape build(List<Cube> cubes, boolean hasGangway1, boolean hasGangway2, double roofY) {
		final boolean hasStoreys = createColumns(hasGangway1, hasGangway2);
		final List<SolidBox> boxes = new ArrayList<>();
		final double ceilingY;
		final double topY;
		final boolean hasCeiling;
		final int[] obstacles;

		if (hasStoreys) {
			hasCeiling = false;
			ceilingY = floors.stream().mapToDouble(floor -> floor.maxY).max().orElse(floorY) + DEFAULT_CEILING;
			topY = ceilingY;
			obstacles = new int[sizeX * sizeZ];
		} else {
			final Voxels voxels = new Voxels(cubes);
			obstacles = findObstacles(voxels);
			final double ceilingHeight = voxels.getMedianCeiling();
			final double meshTopY = voxels.getMedianTop();
			if (!Double.isNaN(ceilingHeight)) {
				hasCeiling = true;
				ceilingY = floorY + ceilingHeight;
				topY = Math.max(ceilingY + MIN_CEILING_THICKNESS, meshTopY);
			} else if (roofY > floorY + PLAYER_HEIGHT + MIN_CEILING_THICKNESS) {
				hasCeiling = true;
				ceilingY = Math.min(floorY + DEFAULT_CEILING, roofY - MIN_CEILING_THICKNESS);
				topY = roofY;
			} else {
				hasCeiling = false;
				ceilingY = floorY + DEFAULT_CEILING;
				topY = ceilingY;
			}
		}

		final double floorMinX = floors.stream().mapToDouble(floor -> floor.minX).min().orElse(-carWidth / 2);
		final double floorMaxX = floors.stream().mapToDouble(floor -> floor.maxX).max().orElse(carWidth / 2);
		final double floorMinZ = floors.stream().mapToDouble(floor -> floor.minZ).min().orElse(-carLength / 2);
		final double floorMaxZ = floors.stream().mapToDouble(floor -> floor.maxZ).max().orElse(carLength / 2);
		// A wall that is wider than the doorways would push players off the platform
		final double doorMinX = doorways.stream().filter(doorway -> doorway.minX + doorway.maxX < 0).mapToDouble(doorway -> doorway.minX).min().orElse(Math.max(-carWidth / 2, floorMinX - MAX_WALL_EXTENSION));
		final double doorMaxX = doorways.stream().filter(doorway -> doorway.minX + doorway.maxX > 0).mapToDouble(doorway -> doorway.maxX).max().orElse(Math.min(carWidth / 2, floorMaxX + MAX_WALL_EXTENSION));
		final int hullMinX = Math.min(toColumnX(doorMinX), toColumnX(floorMinX) - 1);
		final int hullMaxX = Math.max(toColumnX(doorMaxX), toColumnX(floorMaxX) + 1);
		final int hullMinZ = toColumnZ(Math.min(-carLength / 2, floorMinZ - WALL_THICKNESS));
		final int hullMaxZ = toColumnZ(Math.max(carLength / 2, floorMaxZ + WALL_THICKNESS));
		final double lowestFloorY = floors.stream().mapToDouble(floor -> floor.maxY).min().orElse(floorY);
		final double bottomY = lowestFloorY > RAIL_CLEARANCE + 0.25 ? Math.max(RAIL_CLEARANCE, lowestFloorY - BODY_DEPTH) : lowestFloorY - 0.25;

		// Floors
		if (hasStoreys) {
			floors.forEach(floor -> boxes.add(new SolidBox(floor.minX, floor.maxY - STOREY_FLOOR_THICKNESS, floor.minZ, floor.maxX, floor.maxY, floor.maxZ)));
			doorways.forEach(doorway -> {
				boxes.add(new SolidBox(doorway.minX, doorway.maxY - STOREY_FLOOR_THICKNESS, doorway.minZ, doorway.maxX, doorway.maxY, doorway.maxZ));
				// The wall above the door, otherwise players on the upper floor could step on the door and leave
				final double doorTopY = doorway.maxY + DEFAULT_CEILING;
				final double wallTopY = doorways.stream()
						.filter(other -> other.maxY > doorway.maxY + 1 && other.minX < doorway.maxX && other.maxX > doorway.minX && other.minZ < doorway.maxZ && other.maxZ > doorway.minZ)
						.mapToDouble(other -> other.maxY - STOREY_FLOOR_THICKNESS)
						.min().orElse(topY);
				if (wallTopY > doorTopY) {
					boxes.add(new SolidBox(doorway.minX, doorTopY, doorway.minZ, doorway.maxX, wallTopY, doorway.maxZ));
				}
			});
		} else {
			final List<Double> heights = new ArrayList<>();
			final int[] heightIndices = new int[sizeX * sizeZ];
			for (int i = 0; i < heightIndices.length; i++) {
				if (walkable[i]) {
					int index = heights.indexOf(floorHeights[i]);
					if (index < 0) {
						index = heights.size();
						heights.add(floorHeights[i]);
					}
					heightIndices[i] = index + 1;
				}
			}
			mergeRectangles(heightIndices, 0, sizeX, 0, sizeZ).forEach(rectangle -> boxes.add(toBox(rectangle, bottomY, heights.get(rectangle[4] - 1))));
		}

		// Walls and furniture
		final int[] walls = new int[sizeX * sizeZ];
		for (int i = 0; i < walls.length; i++) {
			walls[i] = walkable[i] ? 0 : FULL;
		}
		mergeRectangles(walls, hullMinX, hullMaxX, hullMinZ, hullMaxZ).forEach(rectangle -> boxes.add(toBox(rectangle, bottomY, topY)));
		mergeRectangles(obstacles, 0, sizeX, 0, sizeZ).forEach(rectangle -> {
			if ((rectangle[1] - rectangle[0]) * (rectangle[3] - rectangle[2]) >= 3) {
				boxes.add(toBox(rectangle, bottomY, rectangle[4] == FULL ? ceilingY : floorHeights[rectangle[0] * sizeZ + rectangle[2]] + (double) rectangle[4] / HEIGHT_STEPS));
			}
		});

		final SolidBox hull = new SolidBox(toX(hullMinX), bottomY, toZ(hullMinZ), toX(hullMaxX), topY, toZ(hullMaxZ));
		if (hasCeiling) {
			boxes.add(new SolidBox(hull.minX, ceilingY, hull.minZ, hull.maxX, topY, hull.maxZ));
		}

		final List<SolidBox> doors = new ArrayList<>();
		doorways.forEach(doorway -> doors.add(new SolidBox(doorway.minX, doorway.maxY, doorway.minZ, doorway.maxX, Math.max(doorway.maxY + PLAYER_HEIGHT, hasStoreys ? doorway.maxY + DEFAULT_CEILING : ceilingY), doorway.maxZ)));
		return new CarShape(
				List.copyOf(boxes), List.copyOf(doors),
				doorways.stream().map(CarShape::toHolder).toList(),
				gangway1 == null ? null : new SolidBox(gangway1.minX, gangway1.maxY, hull.minZ, gangway1.maxX, ceilingY, hull.minZ),
				gangway2 == null ? null : new SolidBox(gangway2.minX, gangway2.maxY, hull.maxZ, gangway2.maxX, ceilingY, hull.maxZ),
				hull, lowestFloorY, ceilingY
		);
	}

	/**
	 * @return whether there are floors above each other
	 */
	private boolean createColumns(boolean hasGangway1, boolean hasGangway2) {
		double minX = -carWidth / 2;
		double minZ = -carLength / 2;
		double maxX = carWidth / 2;
		double maxZ = carLength / 2;
		for (final Collection<SolidBox> collection : List.of(floors, doorways)) {
			for (final SolidBox box : collection) {
				minX = Math.min(minX, box.minX);
				minZ = Math.min(minZ, box.minZ);
				maxX = Math.max(maxX, box.maxX);
				maxZ = Math.max(maxZ, box.maxZ);
			}
		}
		startX = (int) Math.floor(minX * RESOLUTION) - PADDING;
		startZ = (int) Math.floor(minZ * RESOLUTION) - PADDING;
		sizeX = (int) Math.ceil(maxX * RESOLUTION) + PADDING - startX;
		sizeZ = (int) Math.ceil(maxZ * RESOLUTION) + PADDING - startZ;
		floorHeights = new double[sizeX * sizeZ];
		walkable = new boolean[sizeX * sizeZ];
		doorColumns = new boolean[sizeX * sizeZ];
		Arrays.fill(floorHeights, Double.NaN);

		boolean hasStoreys = false;
		for (final SolidBox floor : floors) {
			final int[] rectangle = toRectangle(floor);
			for (int x = rectangle[0]; x < rectangle[1]; x++) {
				for (int z = rectangle[2]; z < rectangle[3]; z++) {
					final int i = x * sizeZ + z;
					if (walkable[i]) {
						hasStoreys = hasStoreys || Math.abs(floorHeights[i] - floor.maxY) > 1;
						floorHeights[i] = Math.max(floorHeights[i], floor.maxY);
					} else {
						walkable[i] = true;
						floorHeights[i] = floor.maxY;
					}
				}
			}
		}
		final double[] sortedHeights = Arrays.stream(floorHeights).filter(height -> !Double.isNaN(height)).sorted().toArray();
		floorY = sortedHeights.length == 0 ? doorways.isEmpty() ? 1 : doorways.get(0).maxY : sortedHeights[sortedHeights.length / 2];

		for (final SolidBox doorway : doorways) {
			final int[] rectangle = toRectangle(doorway);
			doorRectangles.add(rectangle);
			for (int x = rectangle[0]; x < rectangle[1]; x++) {
				for (int z = rectangle[2]; z < rectangle[3]; z++) {
					final int i = x * sizeZ + z;
					doorColumns[i] = true;
					if (!walkable[i]) {
						walkable[i] = true;
						floorHeights[i] = doorway.maxY;
					}
				}
			}
		}
		doorRectangles.forEach(this::fillDoorwayGap);

		// Same floors as in GangwayMovementPositions
		if (hasGangway1) {
			gangway1 = floors.stream().min(Comparator.comparingDouble(floor -> floor.minZ)).orElse(null);
			if (gangway1 != null) {
				final int[] rectangle = toRectangle(gangway1);
				addGangway(rectangle[0], rectangle[1], 0, rectangle[2], rectangle[2], gangway1.maxY);
			}
		}
		if (hasGangway2) {
			gangway2 = floors.stream().max(Comparator.comparingDouble(floor -> floor.maxZ)).orElse(null);
			if (gangway2 != null) {
				final int[] rectangle = toRectangle(gangway2);
				addGangway(rectangle[0], rectangle[1], rectangle[3], sizeZ, rectangle[3], gangway2.maxY);
			}
		}

		return hasStoreys;
	}

	private void fillDoorwayGap(int[] rectangle) {
		final boolean isLeft = isLeft(rectangle);
		final int step = isLeft ? 1 : -1;
		final int startX = isLeft ? rectangle[1] : rectangle[0] - 1;
		for (int z = rectangle[2]; z < rectangle[3]; z++) {
			int gap = 0;
			while (gap <= toColumns(MAX_DOORWAY_GAP) && startX + gap * step >= 0 && startX + gap * step < sizeX && !walkable[(startX + gap * step) * sizeZ + z]) {
				gap++;
			}
			if (gap <= toColumns(MAX_DOORWAY_GAP) && startX + gap * step >= 0 && startX + gap * step < sizeX) {
				for (int i = 0; i < gap; i++) {
					final int column = (startX + i * step) * sizeZ + z;
					walkable[column] = true;
					floorHeights[column] = floorHeights[(startX - step) * sizeZ + z];
				}
			}
		}
	}

	private void addGangway(int minX, int maxX, int minZ, int maxZ, int openingZ, double height) {
		gangwayRectangles.add(new int[]{minX, maxX, openingZ});
		// The part outside of the car belongs to the gangway itself, see SolidCar
		final int hullMinZ = toColumnZ(-carLength / 2);
		final int hullMaxZ = toColumnZ(carLength / 2);
		for (int x = minX; x < maxX; x++) {
			for (int z = Math.max(minZ, Math.min(hullMinZ, openingZ - toColumns(WALL_THICKNESS))); z < Math.min(maxZ, Math.max(hullMaxZ, openingZ + toColumns(WALL_THICKNESS))); z++) {
				final int i = x * sizeZ + z;
				if (!walkable[i]) {
					walkable[i] = true;
					floorHeights[i] = height;
				}
			}
		}
	}

	/**
	 * @return the height of everything that stands on the floor in {@code 1 / HEIGHT_STEPS} blocks, {@link #FULL} for things up to the ceiling and 0 for nothing
	 */
	private int[] findObstacles(Voxels voxels) {
		final int count = sizeX * sizeZ;
		final boolean[] blocked = new boolean[count];
		for (int i = 0; i < count; i++) {
			final double height = voxels.obstacleHeights[i];
			blocked[i] = walkable[i] && height > THRESHOLD_HEIGHT && voxels.firstHeights[i] < MIN_HANGING_HEIGHT;
		}

		// Ignore poles and things that are only part of the wall
		final boolean[] inner = invert(grow(invert(walkable), WALL_SKIN));
		for (final List<Integer> component : getComponents(blocked)) {
			int minX = Integer.MAX_VALUE;
			int maxX = 0;
			int minZ = Integer.MAX_VALUE;
			int maxZ = 0;
			boolean isInside = false;
			for (final int i : component) {
				minX = Math.min(minX, i / sizeZ);
				maxX = Math.max(maxX, i / sizeZ);
				minZ = Math.min(minZ, i % sizeZ);
				maxZ = Math.max(maxZ, i % sizeZ);
				isInside = isInside || inner[i];
			}
			if (!isInside || maxX - minX < MAX_POLE_SIZE && maxZ - minZ < MAX_POLE_SIZE) {
				component.forEach(i -> blocked[i] = false);
			}
		}

		// Nothing can be in front of a door or a gangway
		final boolean[] outside = new boolean[count];
		for (final int[] rectangle : doorRectangles) {
			final boolean isLeft = isLeft(rectangle);
			final int insideMinX = isLeft ? rectangle[0] : Math.max(0, rectangle[0] - 2 * PLAYER_HALF_WIDTH);
			final int insideMaxX = isLeft ? Math.min(sizeX, rectangle[1] + 2 * PLAYER_HALF_WIDTH) : rectangle[1];
			fill(blocked, insideMinX, insideMaxX, rectangle[2], rectangle[3], false);
			fill(outside, isLeft ? 0 : rectangle[0], isLeft ? rectangle[1] : sizeX, rectangle[2], rectangle[3], true);
		}
		for (final int[] rectangle : gangwayRectangles) {
			fill(blocked, rectangle[0], rectangle[1], Math.max(0, rectangle[2] - 2 * PLAYER_HALF_WIDTH), Math.min(sizeZ, rectangle[2] + 2 * PLAYER_HALF_WIDTH), false);
		}

		final boolean[] area = new boolean[count];
		for (int i = 0; i < count; i++) {
			area[i] = walkable[i] || outside[i];
		}
		connectDoors(area, blocked);
		openPartitions(area, blocked);

		final int[] obstacles = new int[count];
		for (int i = 0; i < count; i++) {
			if (blocked[i]) {
				obstacles[i] = voxels.obstacleHeights[i] > MAX_LOW_HEIGHT ? FULL : Math.max(1, (int) Math.ceil(voxels.obstacleHeights[i] * HEIGHT_STEPS - 1E-6));
			}
		}
		simplify(obstacles);
		return obstacles;
	}

	/**
	 * Removes obstacles until a player can walk between all doors and gangways.
	 */
	private void connectDoors(boolean[] area, boolean[] blocked) {
		if (!areDoorsConnected(area, blocked)) {
			final List<List<Integer>> components = getComponents(blocked);
			components.sort(Comparator.comparingInt(List::size));
			int removed = 0;
			while (removed < components.size() && !areDoorsConnected(area, blocked)) {
				components.get(removed).forEach(i -> blocked[i] = false);
				removed++;
			}
			// Put back everything that was not the problem
			for (int i = removed - 1; i >= 0; i--) {
				final List<Integer> component = components.get(i);
				component.forEach(column -> blocked[column] = true);
				if (!areDoorsConnected(area, blocked)) {
					component.forEach(column -> blocked[column] = false);
				}
			}
		}
	}

	/**
	 * The doors of driver's cabs and between compartments are often part of the wall. Removes walls if there is a floor behind them that cannot be reached in another way.
	 */
	private void openPartitions(boolean[] area, boolean[] blocked) {
		final boolean[] reachableWithoutObstacles = getReachable(getFreeNodes(area));
		while (true) {
			final boolean[] freeNodes = getFreeNodes(subtract(area, blocked));
			final boolean[] reachable = getReachable(freeNodes);
			final boolean[] lost = new boolean[sizeX * sizeZ];
			boolean hasLost = false;
			for (int x = 0; x < sizeX; x++) {
				for (int z = 0; z < sizeZ; z++) {
					final int node = x * (sizeZ + 1) + z;
					if (reachableWithoutObstacles[node] && freeNodes[node] && !reachable[node]) {
						lost[x * sizeZ + z] = true;
						hasLost = true;
					}
				}
			}
			if (!hasLost) {
				return;
			}
			final boolean[] near = grow(lost, PLAYER_HALF_WIDTH + 1);
			boolean changed = false;
			for (final List<Integer> component : getComponents(blocked)) {
				if (component.stream().anyMatch(i -> near[i])) {
					component.forEach(i -> blocked[i] = false);
					changed = true;
				}
			}
			if (!changed) {
				return;
			}
		}
	}

	private boolean areDoorsConnected(boolean[] area, boolean[] blocked) {
		return doorRectangles.isEmpty() && gangwayRectangles.isEmpty() || !getCommonGroups(getGroups(getFreeNodes(subtract(area, blocked)))).isEmpty();
	}

	/**
	 * A node is the corner between four columns. It is free if a player can stand there.
	 */
	private boolean[] getFreeNodes(boolean[] area) {
		final int[] sums = new int[(sizeX + 1) * (sizeZ + 1)];
		final int width = sizeZ + 1;
		for (int x = 0; x < sizeX; x++) {
			for (int z = 0; z < sizeZ; z++) {
				sums[(x + 1) * width + z + 1] = sums[x * width + z + 1] + sums[(x + 1) * width + z] - sums[x * width + z] + (area[x * sizeZ + z] ? 0 : 1);
			}
		}
		final boolean[] freeNodes = new boolean[sums.length];
		for (int x = PLAYER_HALF_WIDTH; x <= sizeX - PLAYER_HALF_WIDTH; x++) {
			for (int z = PLAYER_HALF_WIDTH; z <= sizeZ - PLAYER_HALF_WIDTH; z++) {
				final int x1 = (x - PLAYER_HALF_WIDTH) * width;
				final int x2 = (x + PLAYER_HALF_WIDTH) * width;
				freeNodes[x * width + z] = sums[x2 + z + PLAYER_HALF_WIDTH] - sums[x1 + z + PLAYER_HALF_WIDTH] - sums[x2 + z - PLAYER_HALF_WIDTH] + sums[x1 + z - PLAYER_HALF_WIDTH] == 0;
			}
		}
		return freeNodes;
	}

	/**
	 * @return a number for each node, nodes with the same number are connected and 0 is not free
	 */
	private int[] getGroups(boolean[] freeNodes) {
		final int[] groups = new int[freeNodes.length];
		final int width = sizeZ + 1;
		final ArrayDeque<Integer> queue = new ArrayDeque<>();
		int group = 0;
		for (int i = 0; i < freeNodes.length; i++) {
			if (freeNodes[i] && groups[i] == 0) {
				group++;
				groups[i] = group;
				queue.add(i);
				while (!queue.isEmpty()) {
					final int node = queue.remove();
					// The nodes at the border are never free, so there is no need to check for it
					for (final int next : new int[]{node - width, node + width, node - 1, node + 1}) {
						if (next >= 0 && next < groups.length && freeNodes[next] && groups[next] == 0) {
							groups[next] = group;
							queue.add(next);
						}
					}
				}
			}
		}
		return groups;
	}

	/**
	 * @return the groups that touch all doors and gangways
	 */
	private Set<Integer> getCommonGroups(int[] groups) {
		Set<Integer> commonGroups = null;
		final List<int[]> targets = new ArrayList<>(doorRectangles);
		gangwayRectangles.forEach(rectangle -> targets.add(new int[]{rectangle[0], rectangle[1], Math.max(0, rectangle[2] - 1), rectangle[2] + 1}));
		for (final int[] target : targets) {
			final Set<Integer> targetGroups = new HashSet<>();
			for (int x = target[0]; x <= Math.min(sizeX, target[1]); x++) {
				for (int z = target[2]; z <= Math.min(sizeZ, target[3]); z++) {
					final int group = groups[x * (sizeZ + 1) + z];
					if (group > 0) {
						targetGroups.add(group);
					}
				}
			}
			if (commonGroups == null) {
				commonGroups = targetGroups;
			} else {
				commonGroups.retainAll(targetGroups);
			}
		}
		return commonGroups == null ? Set.of() : commonGroups;
	}

	private boolean[] getReachable(boolean[] freeNodes) {
		final int[] groups = getGroups(freeNodes);
		final Set<Integer> commonGroups = getCommonGroups(groups);
		final boolean[] reachable = new boolean[freeNodes.length];
		for (int i = 0; i < reachable.length; i++) {
			reachable[i] = commonGroups.isEmpty() ? freeNodes[i] : commonGroups.contains(groups[i]);
		}
		return reachable;
	}

	/**
	 * Low furniture only has up to two heights, such as the cushion and the back of a seat.
	 */
	private void simplify(int[] obstacles) {
		final boolean[] low = new boolean[obstacles.length];
		for (int i = 0; i < low.length; i++) {
			low[i] = obstacles[i] > 0 && obstacles[i] < FULL;
		}
		for (final List<Integer> component : getComponents(low)) {
			final int[] cushionHeights = component.stream().mapToInt(i -> obstacles[i]).filter(height -> height <= HEIGHT_STEPS * 5 / 8).sorted().toArray();
			final int cushionHeight = cushionHeights.length == 0 ? 0 : cushionHeights[(cushionHeights.length - 1) * 9 / 10];
			final int maxHeight = component.stream().mapToInt(i -> obstacles[i]).max().orElse(0);
			component.forEach(i -> obstacles[i] = obstacles[i] <= HEIGHT_STEPS * 5 / 8 ? cushionHeight : maxHeight);
		}
	}

	/**
	 * Joins neighbouring columns with the same value.
	 *
	 * @return the start and end of X, the start and end of Z, and the value
	 */
	private List<int[]> mergeRectangles(int[] values, int minX, int maxX, int minZ, int maxZ) {
		final int[] remaining = values.clone();
		final List<int[]> rectangles = new ArrayList<>();
		for (int x = Math.max(0, minX); x < Math.min(sizeX, maxX); x++) {
			for (int z = Math.max(0, minZ); z < Math.min(sizeZ, maxZ); z++) {
				final int value = remaining[x * sizeZ + z];
				if (value > 0) {
					int endZ = z + 1;
					while (endZ < Math.min(sizeZ, maxZ) && remaining[x * sizeZ + endZ] == value) {
						endZ++;
					}
					int endX = x + 1;
					while (endX < Math.min(sizeX, maxX) && isFilledWith(remaining, endX, z, endZ, value)) {
						endX++;
					}
					for (int i = x; i < endX; i++) {
						Arrays.fill(remaining, i * sizeZ + z, i * sizeZ + endZ, 0);
					}
					rectangles.add(new int[]{x, endX, z, endZ, value});
				}
			}
		}
		return rectangles;
	}

	private boolean isFilledWith(int[] values, int x, int minZ, int maxZ, int value) {
		for (int z = minZ; z < maxZ; z++) {
			if (values[x * sizeZ + z] != value) {
				return false;
			}
		}
		return true;
	}

	/**
	 * @return groups of columns that touch each other, also diagonally
	 */
	private List<List<Integer>> getComponents(boolean[] columns) {
		final boolean[] visited = new boolean[columns.length];
		final List<List<Integer>> components = new ArrayList<>();
		final ArrayDeque<Integer> queue = new ArrayDeque<>();
		for (int i = 0; i < columns.length; i++) {
			if (columns[i] && !visited[i]) {
				final List<Integer> component = new ArrayList<>();
				visited[i] = true;
				queue.add(i);
				while (!queue.isEmpty()) {
					final int column = queue.remove();
					component.add(column);
					for (int x = Math.max(0, column / sizeZ - 1); x < Math.min(sizeX, column / sizeZ + 2); x++) {
						for (int z = Math.max(0, column % sizeZ - 1); z < Math.min(sizeZ, column % sizeZ + 2); z++) {
							final int next = x * sizeZ + z;
							if (columns[next] && !visited[next]) {
								visited[next] = true;
								queue.add(next);
							}
						}
					}
				}
				components.add(component);
			}
		}
		return components;
	}

	private boolean[] grow(boolean[] columns, int distance) {
		final boolean[] result = new boolean[columns.length];
		for (int x = 0; x < sizeX; x++) {
			for (int z = 0; z < sizeZ; z++) {
				if (columns[x * sizeZ + z]) {
					fill(result, Math.max(0, x - distance), Math.min(sizeX, x + distance + 1), Math.max(0, z - distance), Math.min(sizeZ, z + distance + 1), true);
				}
			}
		}
		return result;
	}

	private void fill(boolean[] columns, int minX, int maxX, int minZ, int maxZ, boolean value) {
		for (int x = minX; x < maxX; x++) {
			Arrays.fill(columns, x * sizeZ + minZ, x * sizeZ + maxZ, value);
		}
	}

	private boolean isLeft(int[] rectangle) {
		return toX(rectangle[0]) + toX(rectangle[1]) < 0;
	}

	private int[] toRectangle(SolidBox box) {
		return new int[]{toColumnX(box.minX), toColumnX(box.maxX), toColumnZ(box.minZ), toColumnZ(box.maxZ)};
	}

	private SolidBox toBox(int[] rectangle, double minY, double maxY) {
		return new SolidBox(toX(rectangle[0]), minY, toZ(rectangle[2]), toX(rectangle[1]), maxY, toZ(rectangle[3]));
	}

	private int toColumnX(double x) {
		return toColumns(x) - startX;
	}

	private int toColumnZ(double z) {
		return toColumns(z) - startZ;
	}

	private double toX(int column) {
		return (double) (column + startX) / RESOLUTION;
	}

	private double toZ(int column) {
		return (double) (column + startZ) / RESOLUTION;
	}

	private static int toColumns(double value) {
		return (int) Math.round(value * RESOLUTION);
	}

	private static boolean[] invert(boolean[] values) {
		final boolean[] result = new boolean[values.length];
		for (int i = 0; i < values.length; i++) {
			result[i] = !values[i];
		}
		return result;
	}

	private static boolean[] subtract(boolean[] values, boolean[] removedValues) {
		final boolean[] result = new boolean[values.length];
		for (int i = 0; i < values.length; i++) {
			result[i] = values[i] && !removedValues[i];
		}
		return result;
	}

	private static double getMedian(List<Double> values) {
		values.sort(null);
		return values.size() % 2 == 1 ? values.get(values.size() / 2) : (values.get(values.size() / 2 - 1) + values.get(values.size() / 2)) / 2;
	}

	/**
	 * Which parts of the space above the floor are filled by the model
	 */
	private final class Voxels {

		private final double startY = Math.min(floorY, floors.stream().mapToDouble(floor -> floor.maxY).min().orElse(floorY)) - CHECK_BELOW_FLOOR;
		private final boolean[] filled = new boolean[sizeX * sizeZ * CHECK_HEIGHT];
		/**
		 * How high a player has to climb to stand on top of everything in this column
		 */
		private final double[] obstacleHeights = new double[sizeX * sizeZ];
		/**
		 * The lowest part of the model above the floor
		 */
		private final double[] firstHeights = new double[sizeX * sizeZ];
		private final double[] ceilingHeights = new double[sizeX * sizeZ];

		private Voxels(List<Cube> cubes) {
			cubes.forEach(this::add);
			final int playerHeight = (int) (PLAYER_HEIGHT * RESOLUTION);
			for (int i = 0; i < obstacleHeights.length; i++) {
				final int floor = Math.max(0, Math.min(CHECK_HEIGHT - 1, (int) Math.round(((walkable[i] ? floorHeights[i] : floorY) - startY) * RESOLUTION)));
				firstHeights[i] = Double.MAX_VALUE;
				ceilingHeights[i] = Double.NaN;
				int freeStart = 0;
				// The first voxel is the surface of the floor itself
				for (int height = 1; height < CHECK_HEIGHT - floor; height++) {
					if (filled[i * CHECK_HEIGHT + floor + height]) {
						if (firstHeights[i] == Double.MAX_VALUE) {
							firstHeights[i] = (double) height / RESOLUTION;
						}
						if (height - freeStart >= playerHeight) {
							ceilingHeights[i] = (double) height / RESOLUTION;
							break;
						}
						freeStart = height + 1;
					}
				}
				obstacleHeights[i] = (double) freeStart / RESOLUTION;
			}
		}

		private void add(Cube cube) {
			final double[] start = {(double) startX / RESOLUTION, startY, (double) startZ / RESOLUTION};
			final int[] size = {sizeX, CHECK_HEIGHT, sizeZ};
			final int[] from = new int[3];
			final int[] to = new int[3];
			for (int i = 0; i < 3; i++) {
				final double min = (cube.min[i] - start[i]) * RESOLUTION;
				final double max = (cube.max[i] - start[i]) * RESOLUTION;
				if (cube.isRotated) {
					from[i] = (int) Math.floor(min);
					to[i] = (int) Math.ceil(max) + 1;
				} else if (max - min < 1) {
					// Something thin is still one voxel thick
					from[i] = (int) Math.floor((min + max) / 2 - 1E-4);
					to[i] = from[i] + 1;
				} else {
					from[i] = (int) Math.ceil(min - 0.5);
					to[i] = (int) Math.ceil(max - 0.5);
				}
				from[i] = Math.max(0, from[i]);
				to[i] = Math.min(size[i], to[i]);
			}
			for (int x = from[0]; x < to[0]; x++) {
				for (int z = from[2]; z < to[2]; z++) {
					for (int y = from[1]; y < to[1]; y++) {
						if (!cube.isRotated || cube.contains(start[0] + (x + 0.5) / RESOLUTION, start[1] + (y + 0.5) / RESOLUTION, start[2] + (z + 0.5) / RESOLUTION, 0.5 / RESOLUTION)) {
							filled[(x * sizeZ + z) * CHECK_HEIGHT + y] = true;
						}
					}
				}
			}
		}

		/**
		 * @return the height of the ceiling above the floor, or NaN if most of the car is open to the sky
		 */
		private double getMedianCeiling() {
			final List<Double> heights = new ArrayList<>();
			int count = 0;
			for (int i = 0; i < ceilingHeights.length; i++) {
				if (walkable[i]) {
					count++;
					if (!Double.isNaN(ceilingHeights[i])) {
						heights.add(ceilingHeights[i]);
					}
				}
			}
			return heights.size() > 0.3 * count ? getMedian(heights) : Double.NaN;
		}

		private double getMedianTop() {
			final List<Double> heights = new ArrayList<>();
			for (int i = 0; i < ceilingHeights.length; i++) {
				if (walkable[i] && !Double.isNaN(ceilingHeights[i])) {
					int height = CHECK_HEIGHT;
					while (!filled[i * CHECK_HEIGHT + height - 1]) {
						height--;
					}
					heights.add(startY + (double) height / RESOLUTION);
				}
			}
			return heights.isEmpty() ? Double.NaN : getMedian(heights);
		}
	}

	/**
	 * A part of the model that can be rotated in any direction
	 */
	static final class Cube {

		private final double[] centre = new double[3];
		private final double[][] axes = new double[3][3];
		private final double[] halfSizes = new double[3];
		private final double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
		private final double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
		private final boolean isRotated;

		/**
		 * @param vertices the four corners of all six faces
		 */
		Cube(double[][] vertices) {
			for (final double[] vertex : vertices) {
				for (int i = 0; i < 3; i++) {
					centre[i] += vertex[i] / vertices.length;
					min[i] = Math.min(min[i], vertex[i]);
					max[i] = Math.max(max[i], vertex[i]);
				}
			}

			// Flat cubes have faces without an area, so use the largest face
			double largestArea = -1;
			for (int i = 0; i < vertices.length; i += 4) {
				final double[] edge1 = subtract(vertices[i + 1], vertices[i]);
				final double[] edge2 = subtract(vertices[i + 2], vertices[i + 1]);
				final double area = getLength(edge1) * getLength(edge2);
				if (area > largestArea) {
					largestArea = area;
					axes[0] = normalize(edge1);
					axes[1] = normalize(edge2);
					axes[2] = new double[]{
							axes[0][1] * axes[1][2] - axes[0][2] * axes[1][1],
							axes[0][2] * axes[1][0] - axes[0][0] * axes[1][2],
							axes[0][0] * axes[1][1] - axes[0][1] * axes[1][0]
					};
				}
			}
			for (int i = 0; i < 3; i++) {
				for (final double[] vertex : vertices) {
					halfSizes[i] = Math.max(halfSizes[i], Math.abs(multiply(subtract(vertex, centre), axes[i])));
				}
			}
			isRotated = largestArea > 0 && Arrays.stream(axes).anyMatch(axis -> Math.max(Math.abs(axis[0]), Math.max(Math.abs(axis[1]), Math.abs(axis[2]))) < 0.999);
		}

		private boolean contains(double x, double y, double z, double minHalfSize) {
			final double[] offset = subtract(new double[]{x, y, z}, centre);
			for (int i = 0; i < 3; i++) {
				if (Math.abs(multiply(offset, axes[i])) > Math.max(halfSizes[i], minHalfSize) + 1E-6) {
					return false;
				}
			}
			return true;
		}

		private static double[] subtract(double[] vector1, double[] vector2) {
			return new double[]{vector1[0] - vector2[0], vector1[1] - vector2[1], vector1[2] - vector2[2]};
		}

		private static double multiply(double[] vector1, double[] vector2) {
			return vector1[0] * vector2[0] + vector1[1] * vector2[1] + vector1[2] * vector2[2];
		}

		private static double getLength(double[] vector) {
			return Math.sqrt(multiply(vector, vector));
		}

		private static double[] normalize(double[] vector) {
			final double length = getLength(vector);
			return length == 0 ? vector : new double[]{vector[0] / length, vector[1] / length, vector[2] / length};
		}
	}
}
