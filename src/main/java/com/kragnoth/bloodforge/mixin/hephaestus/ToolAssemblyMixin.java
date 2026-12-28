package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.casting.Quenching;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.titammods.hephaestus_tools.table.ToolAssembly;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ToolAssembly.class, remap = false)
abstract class ToolAssemblyMixin {
    @WrapOperation(method = "craftVariant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void bloodforge$count(ItemStack part, int amount, Operation<Void> shrink, @Share("quenched") LocalIntRef quenched) {
        if (part.has(Quenching.QUENCHED)) quenched.set(quenched.get() + 1);
        shrink.call(part, amount);
    }

    @ModifyExpressionValue(method = "craftVariant", at = @At(value = "INVOKE", target = "Lcom/titammods/hephaestus_tools/tools/nbt/ToolStack;createTool(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bloodforge$quenched(ItemStack tool, @Share("quenched") LocalIntRef quenched) {
        return Quenching.Tools.build(tool, quenched.get());
    }
}
