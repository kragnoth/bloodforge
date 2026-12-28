package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.leclowndu93150.thaumaturge.api.taint.ITaintOrigin;
import com.leclowndu93150.thaumaturge.content.taint.TaintHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

@Mixin(TaintHelper.class)
abstract class TaintHelperMixin {
    @Inject(method = "attemptFibreGrowth", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$noFibres(ServerLevel level, BlockPos pos, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (bloodforge$heldBack(level, pos)) cir.setReturnValue(false);
    }

    @Inject(method = "growFromOrigin", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$noGrowth(ServerLevel level, BlockPos pos, ITaintOrigin origin, CallbackInfoReturnable<Boolean> cir) {
        if (bloodforge$heldBack(level, pos)) cir.setReturnValue(false);
    }

    @Inject(method = "trySpawnSatelliteSeed", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$noSeeds(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (bloodforge$heldBack(level, pos)) cir.setReturnValue(false);
    }

    // Which of the two is there depends on Thaumaturge's version; the short one calls the long one.
    @Inject(method = "plantSeed(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;F)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void bloodforge$noNewSeeds(ServerLevel level, BlockPos pos, float reserve, CallbackInfoReturnable<Boolean> cir) {
        if (bloodforge$heldBack(level, pos)) cir.setReturnValue(false);
    }

    @Inject(method = "plantSeed(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FLjava/util/function/BooleanSupplier;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void bloodforge$noPaidSeeds(ServerLevel level, BlockPos pos, float reserve, BooleanSupplier pay, CallbackInfoReturnable<Boolean> cir) {
        if (bloodforge$heldBack(level, pos)) cir.setReturnValue(false);
    }

    @Unique
    private static boolean bloodforge$heldBack(ServerLevel level, BlockPos pos) {
        return Feature.LAST_LANTERN.on() && LastLantern.holdsBackTaint(level, pos);
    }
}
