package org.mtr.mapping.holder;

import org.mtr.mapping.tool.HolderBase;

/**
 * Most of these colors do not exist in Minecraft 1.7.10, so the RGB values of newer versions are used directly.
 */
public final class MapColor extends HolderBase<Integer> {

	public MapColor(int color) {
		super(color);
	}

	public int getColorMapped() {
		return data;
	}

	public static MapColor getPalePurpleMapped() {
		return new MapColor(0xA0A0FF);
	}

	public static MapColor getIronGrayMapped() {
		return new MapColor(0xA7A7A7);
	}

	public static MapColor getWhiteMapped() {
		return new MapColor(0xFFFFFF);
	}

	public static MapColor getStoneGrayMapped() {
		return new MapColor(0x707070);
	}

	public static MapColor getOakTanMapped() {
		return new MapColor(0x8F7748);
	}

	public static MapColor getOffWhiteMapped() {
		return new MapColor(0xFFFCF5);
	}

	public static MapColor getOrangeMapped() {
		return new MapColor(0xD87F33);
	}

	public static MapColor getMagentaMapped() {
		return new MapColor(0xB24CD8);
	}

	public static MapColor getLightBlueMapped() {
		return new MapColor(0x6699D8);
	}

	public static MapColor getYellowMapped() {
		return new MapColor(0xE5E533);
	}

	public static MapColor getLimeMapped() {
		return new MapColor(0x7FCC19);
	}

	public static MapColor getPinkMapped() {
		return new MapColor(0xF27FA5);
	}

	public static MapColor getGrayMapped() {
		return new MapColor(0x4C4C4C);
	}

	public static MapColor getLightGrayMapped() {
		return new MapColor(0x999999);
	}

	public static MapColor getCyanMapped() {
		return new MapColor(0x4C7F99);
	}

	public static MapColor getPurpleMapped() {
		return new MapColor(0x7F3FB2);
	}

	public static MapColor getBlueMapped() {
		return new MapColor(0x334CB2);
	}

	public static MapColor getBrownMapped() {
		return new MapColor(0x664C33);
	}

	public static MapColor getGreenMapped() {
		return new MapColor(0x667F33);
	}

	public static MapColor getRedMapped() {
		return new MapColor(0x993333);
	}

	public static MapColor getBlackMapped() {
		return new MapColor(0x191919);
	}

	public static MapColor getDiamondBlueMapped() {
		return new MapColor(0x5CDBD5);
	}

	public static MapColor getEmeraldGreenMapped() {
		return new MapColor(0x00D93A);
	}
}
