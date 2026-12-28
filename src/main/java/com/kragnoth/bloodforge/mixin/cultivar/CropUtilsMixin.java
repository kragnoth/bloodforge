package com.kragnoth.bloodforge.mixin.cultivar;

import com.kragnoth.bloodforge.golem.Plants;
import com.leclowndu93150.thaumaturge.content.golem.CropUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CropUtils.class)
abstract class CropUtilsMixin {
    @Inject(method = "isGrownCrop", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$cultivarCrop(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (Plants.isPlant(level, pos)) {
            cir.setReturnValue(Plants.golemMayHarvest(level, pos));
        }
    }
}
