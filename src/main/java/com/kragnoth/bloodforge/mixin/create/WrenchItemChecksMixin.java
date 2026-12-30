package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.metal.Wrenchbrella;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link WrenchChecksMixin}, where Create compares the items themselves. */
@Mixin(targets = {"com.simibubi.create.content.contraptions.wrench.RadialWrenchHandler", "com.simibubi.create.content.kinetics.deployer.DeployerMovingInteraction"})
abstract class WrenchItemChecksMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item bloodforge$wrenchbrella(ItemStack stack, Operation<Item> item) {
        return Wrenchbrella.wrenches(stack) ? AllItems.WRENCH.get() : item.call(stack);
    }
}
