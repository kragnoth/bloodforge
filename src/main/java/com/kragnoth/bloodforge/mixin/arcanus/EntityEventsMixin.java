package com.kragnoth.bloodforge.mixin.arcanus;

import com.kragnoth.bloodforge.fix.Soulbound;
import com.stal111.forbidden_arcanus.common.event.EntityEvents;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityEvents.class, remap = false)
abstract class EntityEventsMixin {
    @Inject(method = "onLivingDeath", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$wait(LivingDeathEvent event, CallbackInfo info) {
        if (Soulbound.waits()) info.cancel();
    }
}
