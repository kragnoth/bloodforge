package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.metal.HammerDig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.titammods.hephaestus_tools.tools.aoe.AoeBox;
import com.titammods.hephaestus_tools.tools.aoe.IAoeTool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Sledge hammers and the other area tools follow the same rules as Just Hammers' hammers. */
@Mixin(value = AoeBox.class, remap = false)
abstract class AoeBoxMixin {
    @ModifyReturnValue(method = "blocks", at = @At("RETURN"))
    private static List<BlockPos> bloodforge$keep(List<BlockPos> blocks, Level level, Player player, ItemStack stack, IAoeTool tool, BlockPos center, Direction side) {
        if (!HammerDig.on() || blocks.isEmpty()) return blocks;
        if (player != null && HammerDig.ultimining(player)) return List.of();
        return blocks.stream().filter(pos -> HammerDig.takes(level, pos)).toList();
    }

    @ModifyVariable(method = "isEffective", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static float bloodforge$reference(float hit) {
        return HammerDig.on() ? HammerDig.reference(hit) : hit;
    }
}
