package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.rite.SanguineInfusion;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(BlockEntityInfusionMatrix.class)
abstract class InfusionMatrixMixin {
    @WrapOperation(method = "craftCycle", at = @At(value = "INVOKE", target = "Lcom/leclowndu93150/thaumaturge/content/infusion/InstabilityEvents;trigger(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/util/List;F)V"))
    private void bloodforge$soothe(ServerLevel level, BlockPos matrix, List<BlockPos> pedestals, float stability, Operation<Void> trigger) {
        if (ModList.get().isLoaded("neovitae") && SanguineInfusion.soothe(level, matrix)) InstabilityEventsInvoker.bloodforge$teach(level, matrix);
        else trigger.call(level, matrix, pedestals, stability);
    }
}
