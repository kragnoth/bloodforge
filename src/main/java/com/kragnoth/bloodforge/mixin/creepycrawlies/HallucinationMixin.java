package com.kragnoth.bloodforge.mixin.creepycrawlies;

import com.kragnoth.bloodforge.client.WarpBugs;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.creepycrawlies.Hallucination;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hallucination.class)
abstract class HallucinationMixin {
    @ModifyReturnValue(method = "scaled", at = @At("RETURN"))
    private static int bloodforge$swarm(int count) {
        return Feature.WARP_BUGS.on() ? WarpBugs.more(count) : count;
    }
}
