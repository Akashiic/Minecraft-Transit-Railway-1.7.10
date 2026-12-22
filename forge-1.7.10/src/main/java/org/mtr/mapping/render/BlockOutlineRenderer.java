package org.mtr.mapping.render;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import org.lwjgl.opengl.GL11;
import org.mtr.mapping.holder.BlockAbstractMapping;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.ShapeContext;
import org.mtr.mapping.impl.StateData;
import org.mtr.mapping.impl.WorldUtilities;

import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * Draws the edges of the whole shape of a block. Minecraft 1.7.10 only draws one box around it.
 */
public final class BlockOutlineRenderer {

	private static final float LINE_WIDTH = 2;
	private static final float ALPHA = 0.4F;
	private static final double EXPANSION = 0.002;
	private static final double EPSILON = 1E-6;

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void drawBlockHighlight(DrawBlockHighlightEvent event) {
		if (event.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || event.subID != 0) {
			return;
		}

		final EntityPlayer player = event.player;
		final int x = event.target.blockX;
		final int y = event.target.blockY;
		final int z = event.target.blockZ;
		final Block block = player.worldObj.getBlock(x, y, z);
		final StateData state = WorldUtilities.getState(player.worldObj, x, y, z);

		if (block instanceof BlockAbstractMapping blockAbstractMapping && state.block == blockAbstractMapping.getPrimaryBlock()) {
			final List<AxisAlignedBB> boxes = blockAbstractMapping.getPrimaryBlock().getOutlineShape2(new BlockState(state), new BlockView(player.worldObj), new BlockPos(x, y, z), new ShapeContext(player)).data.getBoxes(0, 0, 0);
			GL11.glEnable(GL11.GL_BLEND);
			OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
			GL11.glColor4f(0, 0, 0, ALPHA);
			GL11.glLineWidth(LINE_WIDTH);
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			GL11.glDepthMask(false);
			GL11.glPushMatrix();
			GL11.glTranslated(x + 0.5 - RenderManager.renderPosX, y + 0.5 - RenderManager.renderPosY, z + 0.5 - RenderManager.renderPosZ);
			GL11.glScaled(1 + EXPANSION * 2, 1 + EXPANSION * 2, 1 + EXPANSION * 2);
			GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
			final Tessellator tessellator = Tessellator.instance;
			tessellator.startDrawing(GL11.GL_LINES);
			drawEdges(tessellator, boxes);
			tessellator.draw();
			GL11.glPopMatrix();
			GL11.glDepthMask(true);
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			GL11.glDisable(GL11.GL_BLEND);
			event.setCanceled(true);
		}
	}

	/**
	 * Splits the shape into a grid. There is an edge wherever the four cells around a line are not a flat surface.
	 */
	private static void drawEdges(Tessellator tessellator, List<AxisAlignedBB> boxes) {
		final double[][] coordinates = {
				getCoordinates(boxes, 0),
				getCoordinates(boxes, 1),
				getCoordinates(boxes, 2),
		};
		for (int axis = 0; axis < 3; axis++) {
			final int axisU = (axis + 1) % 3;
			final int axisV = (axis + 2) % 3;
			for (int i = 0; i < coordinates[axisU].length; i++) {
				for (int j = 0; j < coordinates[axisV].length; j++) {
					for (int k = 0; k + 1 < coordinates[axis].length; k++) {
						int corners = 0;
						for (int corner = 0; corner < 4; corner++) {
							final double[] center = new double[3];
							center[axis] = getCenter(coordinates[axis], k);
							center[axisU] = getCenter(coordinates[axisU], i - (corner & 1));
							center[axisV] = getCenter(coordinates[axisV], j - (corner >> 1));
							if (isInside(boxes, center)) {
								corners |= 1 << corner;
							}
						}
						final int count = Integer.bitCount(corners);
						// 0b0110 and 0b1001 are two cells that only touch each other at the line
						if (count % 2 == 1 || corners == 0b0110 || corners == 0b1001) {
							final double[] position = new double[3];
							position[axisU] = coordinates[axisU][i];
							position[axisV] = coordinates[axisV][j];
							position[axis] = coordinates[axis][k];
							tessellator.addVertex(position[0], position[1], position[2]);
							position[axis] = coordinates[axis][k + 1];
							tessellator.addVertex(position[0], position[1], position[2]);
						}
					}
				}
			}
		}
	}

	private static double[] getCoordinates(List<AxisAlignedBB> boxes, int axis) {
		final TreeSet<Double> coordinates = new TreeSet<>();
		boxes.forEach(box -> {
			coordinates.add(getMin(box, axis));
			coordinates.add(getMax(box, axis));
		});
		final double[] result = coordinates.stream().mapToDouble(Double::doubleValue).toArray();
		int count = 0;
		for (final double coordinate : result) {
			if (count == 0 || coordinate - result[count - 1] > EPSILON) {
				result[count++] = coordinate;
			}
		}
		return Arrays.copyOf(result, count);
	}

	private static double getCenter(double[] coordinates, int index) {
		return index < 0 || index + 1 >= coordinates.length ? Double.NaN : (coordinates[index] + coordinates[index + 1]) / 2;
	}

	private static boolean isInside(List<AxisAlignedBB> boxes, double[] position) {
		return boxes.stream().anyMatch(box -> {
			for (int i = 0; i < 3; i++) {
				if (!(position[i] > getMin(box, i) && position[i] < getMax(box, i))) {
					return false;
				}
			}
			return true;
		});
	}

	private static double getMin(AxisAlignedBB box, int axis) {
		return axis == 0 ? box.minX : axis == 1 ? box.minY : box.minZ;
	}

	private static double getMax(AxisAlignedBB box, int axis) {
		return axis == 0 ? box.maxX : axis == 1 ? box.maxY : box.maxZ;
	}
}
