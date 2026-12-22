package com.equilibrium.mod.item;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Lined armour and shears: the lining stays in the grid, the shears wear a little. */
final class UnliningRecipe extends CustomRecipe {
    UnliningRecipe(CraftingBookCategory category) { super(category); }

    @Override public boolean matches(CraftingInput in, Level level) { return !assemble(in, null).isEmpty(); }

    @Override public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
        if (in.ingredientCount() != 2) return ItemStack.EMPTY;
        ItemStack armour = ItemStack.EMPTY;
        boolean shears = false;
        for (ItemStack s : in.items()) {
            if (Linings.isLined(s)) armour = s;
            else if (s.is(Items.SHEARS)) shears = true;
        }
        if (armour.isEmpty() || !shears) return ItemStack.EMPTY;
        ItemStack out = armour.copyWithCount(1);
        Linings.set(out, null);
        return out;
    }

    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput in) {
        NonNullList<ItemStack> out = NonNullList.withSize(in.size(), ItemStack.EMPTY);
        for (int i = 0; i < in.size(); i++) {
            ItemStack s = in.getItem(i);
            if (Linings.isLined(s)) out.set(i, new ItemStack(Linings.material(s)));
            else if (s.is(Items.SHEARS)) {
                ItemStack worn = s.copyWithCount(1);
                if (worn.isDamageableItem()) worn.setDamageValue(worn.getDamageValue() + 1);
                if (!worn.isDamageableItem() || worn.getDamageValue() < worn.getMaxDamage()) out.set(i, worn);
            }
        }
        return out;
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }

    @Override public RecipeSerializer<?> getSerializer() { return Linings.UNLINE; }
}
