package com.equilibrium.mod.test;

import com.equilibrium.mod.item.ClothingKinds;
import com.equilibrium.mod.item.ClothingValue;
import com.equilibrium.mod.item.FoodKinds;
import com.equilibrium.mod.item.FoodValue;
import com.equilibrium.mod.net.KindsPayload;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** Spec sections 8 and 9: values of food and clothing. */
public final class KindsGameTest implements FabricGameTest {
    private static void food(GameTestHelper h, ItemStack s, double hydration, double warmth) {
        h.assertValueEqual(FoodKinds.of(s), new FoodValue(hydration, warmth), s.toString());
    }

    private static void clothing(GameTestHelper h, ItemStack s, double insulation, double breathability) {
        h.assertValueEqual(ClothingKinds.of(s), new ClothingValue(insulation, breathability), s.toString());
    }

    /** Foods, drinks and wearables of this namespace (null: all) without a listed kind. */
    static List<String> missing(String namespace) {
        List<String> out = new ArrayList<>();
        for (Item i : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(i);
            if (namespace != null && !namespace.equals(id.getNamespace()) || id.getNamespace().equals("equilibrium")) continue;
            ItemStack s = i.getDefaultInstance();
            UseAnim use = s.getUseAnimation();
            if ((s.has(DataComponents.FOOD) || use == UseAnim.EAT || use == UseAnim.DRINK) && !FoodKinds.KINDS.table().containsKey(i)) out.add("food " + id);
            Equipable e = Equipable.get(s);
            if (e != null && e.getEquipmentSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !(i instanceof BlockItem) && !ClothingKinds.KINDS.table().containsKey(i)) out.add("clothing " + id);
        }
        return out;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void values(GameTestHelper h) {
        food(h, new ItemStack(Items.BREAD), -1, 0);
        food(h, new ItemStack(Items.APPLE), 1, 0);
        food(h, new ItemStack(Items.MELON_SLICE), 2, -1);
        food(h, new ItemStack(Items.MUSHROOM_STEW), 4, 5);
        food(h, new ItemStack(Items.MILK_BUCKET), 4, 0);
        food(h, PotionContents.createItemStack(Items.POTION, Potions.HEALING), 4, 0);
        h.assertTrue(FoodKinds.of(WaterGameTest.bottle()) == null, "a water bottle is water, not food");
        h.assertTrue(FoodKinds.of(new ItemStack(Items.DIRT)) == null, "dirt is no food");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pieces(GameTestHelper h) {
        clothing(h, new ItemStack(Items.LEATHER_BOOTS), 1, 1.25);
        clothing(h, new ItemStack(Items.CHAINMAIL_LEGGINGS), 0.25, 1.5);
        clothing(h, new ItemStack(Items.IRON_CHESTPLATE), 0, 0);
        clothing(h, new ItemStack(Items.TURTLE_HELMET), 0, 0);
        clothing(h, new ItemStack(Items.ELYTRA), 0, 2);
        clothing(h, ItemStack.EMPTY, 0, 2);
        clothing(h, new ItemStack(Items.CARVED_PUMPKIN), 0, 2);
        h.succeed();
    }

    /** The test mod tags a stick and an apple as soup, and lists the apple a second time. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void tagAndOrder(GameTestHelper h) {
        food(h, new ItemStack(Items.STICK), 4, 5);
        food(h, new ItemStack(Items.APPLE), 1, 0);
        food(h, new ItemStack(Items.FEATHER), 9, 9);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void payload(GameTestHelper h) {
        KindsPayload sent = KindsPayload.current();
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        KindsPayload.CODEC.encode(buf, sent);
        KindsPayload got = KindsPayload.CODEC.decode(buf);
        h.assertTrue(sent.food().size() > 30 && sent.clothing().size() > 20, "sent " + sent.food().size() + " foods, " + sent.clothing().size() + " clothes");
        h.assertValueEqual(got, sent, "tables after sending");
        h.assertValueEqual(buf.readableBytes(), 0, "bytes left");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaComplete(GameTestHelper h) {
        h.assertTrue(missing("minecraft").isEmpty(), "no values: " + missing("minecraft"));
        h.succeed();
    }
}
