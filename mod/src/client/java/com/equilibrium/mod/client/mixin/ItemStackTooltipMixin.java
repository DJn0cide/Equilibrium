package com.equilibrium.mod.client.mixin;

import com.equilibrium.mod.client.ItemLooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;

/** Our tooltip lines. Not Fabric's tooltip event: depending on the load order, Farm & Charm ends the tooltip of the vanilla stews before the event runs. */
@Mixin(ItemStack.class)
abstract class ItemStackTooltipMixin {
    @WrapMethod(method = "getTooltipLines")
    private List<Component> equilibrium$lines(Item.TooltipContext context, Player player, TooltipFlag flag, Operation<List<Component>> original) {
        return ItemLooks.withOurs((ItemStack) (Object) this, original.call(context, player, flag));
    }
}
