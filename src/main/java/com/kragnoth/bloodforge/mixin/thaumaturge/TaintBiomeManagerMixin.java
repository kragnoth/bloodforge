package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TaintBiomeManager.class)
abstract class TaintBiomeManagerMixin {
    @Inject(method = "taintColumn", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$heldBack(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (Feature.LAST_LANTERN.on() && LastLantern.holdsBackTaint(level, pos)) cir.setReturnValue(false);
    }
}
