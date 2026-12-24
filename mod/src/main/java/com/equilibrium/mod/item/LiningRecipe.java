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

    /** Asked of every recipe whenever a crafting grid changes. */
    @Override public boolean matches(CraftingInput in, Level level) { return in.ingredientCount() == 2 && !armour(in).isEmpty() && !material(in).isEmpty(); }

    private static ItemStack armour(CraftingInput in) {
        for (ItemStack s : in.items()) if (Linings.fits(s)) return s;
        return ItemStack.EMPTY;
    }

    private static ItemStack material(CraftingInput in) {
        for (ItemStack s : in.items()) if (!Linings.fits(s) && Linings.KINDS.of(s.getItem()) != null) return s;
        return ItemStack.EMPTY;
    }

    @Override public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
        if (!matches(in, null)) return ItemStack.EMPTY;
        ItemStack out = armour(in).copyWithCount(1);
        Linings.set(out, material(in).getItem());
        return out;
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }

    @Override public RecipeSerializer<?> getSerializer() { return Linings.LINE; }
}
