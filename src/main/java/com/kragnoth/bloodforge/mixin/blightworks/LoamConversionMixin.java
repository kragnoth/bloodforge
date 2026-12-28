package com.kragnoth.bloodforge.mixin.blightworks;

import com.kragnoth.bloodforge.links.Loams;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.blightworks.block.loam.LoamConversion;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(LoamConversion.class)
abstract class LoamConversionMixin {
    @ModifyReturnValue(method = "conversions", at = @At("RETURN"))
    private static Map<Item, Block> bloodforge$more(Map<Item, Block> map) {
        Loams.conversions(map);
        return map;
    }
}
