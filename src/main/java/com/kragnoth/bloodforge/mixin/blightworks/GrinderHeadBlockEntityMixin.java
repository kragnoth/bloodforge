package com.kragnoth.bloodforge.mixin.blightworks;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.links.BloodArbor;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GrinderHeadBlockEntity.class)
abstract class GrinderHeadBlockEntityMixin {
    @Inject(method = "destroy", at = @At("HEAD"))
    private void bloodforge$spill(CallbackInfo info) {
        if (Feature.BLOOD_ARBOR.available()) BloodArbor.spill((GrinderHeadBlockEntity) (Object) this);
    }
}
