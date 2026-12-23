package com.equilibrium.mod.item;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A piece of armour and a lining material, anywhere in the grid. */
final class LiningRecipe extends CustomRecipe {
    LiningRecipe(CraftingBookCategory category) { super(category); }

    @Override public boolean matches(CraftingInput in, Level level) { return !assemble(in, null).isEmpty(); }

    @Override public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
        if (in.ingredientCount() != 2) return ItemStack.EMPTY;
        ItemStack armour = ItemStack.EMPTY, material = ItemStack.EMPTY;
        for (ItemStack s : in.items()) {
            if (Linings.fits(s)) armour = s;
            else if (Linings.KINDS.of(s.getItem()) != null) material = s;
        }
        if (armour.isEmpty() || material.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = armour.copyWithCount(1);
        Linings.set(out, material.getItem());
        return out;
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }

    @Override public RecipeSerializer<?> getSerializer() { return Linings.LINE; }
}
