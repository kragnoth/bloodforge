package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.leclowndu93150.thaumaturge.content.taint.spread.TaintSprouting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

/** Flux outbreaks plant seeds here without asking TaintHelper. */
@Mixin(TaintSprouting.class)
abstract class TaintSproutingMixin {
    @Inject(method = "plant(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FLjava/util/function/BooleanSupplier;)Z", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$noSeeds(ServerLevel level, BlockPos pos, float reserve, BooleanSupplier pay, CallbackInfoReturnable<Boolean> cir) {
        if (Feature.LAST_LANTERN.on() && LastLantern.holdsBackTaint(level, pos)) cir.setReturnValue(false);
    }
}
