package org.mtr.mapping.holder;

@FunctionalInterface
public interface ItemColorProvider {

	int getColor2(ItemStack itemStack, int tintIndex);
}
