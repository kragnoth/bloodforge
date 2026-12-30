package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.metal.Wrenchbrella;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link WrenchChecksMixin}, for train bogeys. */
@Mixin(AbstractBogeyBlock.class)
abstract class BogeyWrenchMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean bloodforge$wrenchbrella(ItemStack stack, Item item, Operation<Boolean> is) {
        return is.call(stack, item) || Wrenchbrella.wrenches(stack) && item == AllItems.WRENCH.get();
    }
}
