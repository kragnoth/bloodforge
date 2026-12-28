package com.kragnoth.bloodforge.mixin.blightworks;

import com.kragnoth.bloodforge.links.Loams;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.blightworks.block.loam.LoamConversion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;


@Mixin(LoamConversion.class)
abstract class LoamConversionMixin {
    @ModifyReturnValue(method = "targetFor", at = @At("RETURN"))
    private static Block bloodforge$more(Block target, ItemStack stack) {
        return Loams.conversion(stack, target);
    }
}
