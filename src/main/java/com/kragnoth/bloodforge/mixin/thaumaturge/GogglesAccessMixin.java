package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.Flame;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.leclowndu93150.thaumaturge.api.items.GogglesAccess;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GogglesAccess.class)
abstract class GogglesAccessMixin {
    @Inject(method = "wearsRevealingGear", at = @At("RETURN"), cancellable = true)
    private static void bloodforge$lantern(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && Feature.LAST_LANTERN.on() && LastLantern.isBurning(entity, Flame.VIS)) cir.setReturnValue(true);
    }
}
