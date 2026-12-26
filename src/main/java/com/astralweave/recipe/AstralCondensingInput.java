package com.astralweave.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * The two input slots of the Astral Condenser, in slot order (a, b).
 */
public record AstralCondensingInput(ItemStack first, ItemStack second) implements RecipeInput {
    public static AstralCondensingInput empty() {
        return new AstralCondensingInput(ItemStack.EMPTY, ItemStack.EMPTY);
    }

    @Override
    public ItemStack getItem(int index) {
        return switch (index) {
            case 0 -> this.first;
            case 1 -> this.second;
            default -> throw new IllegalArgumentException("No condenser input in slot " + index);
        };
    }

    @Override
    public int size() {
        return 2;
    }
}
