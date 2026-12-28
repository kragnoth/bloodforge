package com.kragnoth.bloodforge.mixin.cultivar;

import com.kragnoth.bloodforge.golem.Plants;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.golem.seals.behavior.HarvestBehavior;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HarvestBehavior.class)
abstract class HarvestBehaviorMixin {
    @Shadow
    @Final
    private static int HARVEST_XP;

    /** Picks in place, and never reaches the code that breaks the block: that would lose the plant's genome. */
    @Inject(method = "harvest", at = @At("HEAD"), cancellable = true)
    private void bloodforge$pickCultivarCrop(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task, CallbackInfo ci) {
        if (Plants.isPlant(level, task.pos())) {
            if (Plants.golemMayHarvest(level, task.pos())) {
                Plants.pick(level, golem, task.pos());
                golem.addRankXp(HARVEST_XP);
            }
            ci.cancel();
        }
    }
}
