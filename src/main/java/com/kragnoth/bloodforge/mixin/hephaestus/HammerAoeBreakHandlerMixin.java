package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.metal.HammerDig;
import com.titammods.hephaestus_tools.tools.aoe.HammerAoeBreakHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = HammerAoeBreakHandler.class, remap = false)
abstract class HammerAoeBreakHandlerMixin {
    /** Vein hammers and broad axes too: FTB Ultimine's shape is the whole dig. */
    @Inject(method = "extraBlocks", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$ultimine(ServerPlayer player, BlockPos center, CallbackInfoReturnable<List<BlockPos>> info) {
        if (HammerDig.ultimining(player)) info.setReturnValue(List.of());
    }
}
