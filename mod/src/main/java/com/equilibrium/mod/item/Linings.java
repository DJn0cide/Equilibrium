package com.equilibrium.mod.item;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.water.ModItems;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Blocks;

/** Linings of armour: {@code data/<ns>/equilibrium/lining/*.json}, whose items are what goes into the crafting grid. */
public final class Linings {
    private Linings() {}

    public static final int WOOL_PER_CLOTH = 2;

    public static final ItemKinds<Lining> KINDS = new ItemKinds<>("lining", id -> Lining.CODEC);

    /** The item sewn in. An id, so armour survives if the mod it comes from is removed. */
    private static final DataComponentType<ResourceLocation> LINING = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Equilibrium.id("lining"),
            DataComponentType.<ResourceLocation>builder().persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build());

    static final RecipeSerializer<LiningRecipe> LINE = RecipeSerializer.register("equilibrium:lining", new SimpleCraftingRecipeSerializer<>(LiningRecipe::new));
    static final RecipeSerializer<UnliningRecipe> UNLINE = RecipeSerializer.register("equilibrium:unlining", new SimpleCraftingRecipeSerializer<>(UnliningRecipe::new));

    public static void register() {
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> {
            ItemStack s = p.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator() || p.isShiftKeyDown() || !makesCloth(s) || s.getCount() < WOOL_PER_CLOTH || !level.getBlockState(hit.getBlockPos()).is(Blocks.LOOM)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                s.consume(WOOL_PER_CLOTH, p);
                p.getInventory().placeItemBackInInventory(new ItemStack(ModItems.WOOL_CLOTH));
                level.playSound(null, hit.getBlockPos(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    /** Linen counts as wool, but lines armour as it is. */
    static boolean makesCloth(ItemStack s) { return s.is(ItemTags.WOOL) && KINDS.of(s.getItem()) == null; }

    /** The item sewn in, or air. */
    public static Item material(ItemStack armour) {
        ResourceLocation id = armour.get(LINING);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    /** The lining in a piece, or null. */
    public static Lining of(ItemStack armour) { return isLined(armour) ? KINDS.of(material(armour)) : null; }

    /** Null takes it out. */
    static void set(ItemStack armour, Item material) {
        if (material == null) armour.remove(LINING);
        else armour.set(LINING, BuiltInRegistries.ITEM.getKey(material));
    }

    static boolean isLined(ItemStack s) { return s.has(LINING); }

    /** Armour that takes a lining. */
    static boolean fits(ItemStack s) { return ClothingKinds.isArmour(s.getItem()) && !ClothingKinds.of(s).equals(ClothingValue.BARE) && !isLined(s); }
}
