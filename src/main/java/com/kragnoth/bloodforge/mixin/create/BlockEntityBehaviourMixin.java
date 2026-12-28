package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.line.Stations;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityBehaviour.class)
abstract class BlockEntityBehaviourMixin {
    @Inject(method = "get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;",
            at = @At("RETURN"), cancellable = true)
    private static void bloodforge$station(BlockGetter reader, BlockPos pos, BehaviourType<?> type, CallbackInfoReturnable<BlockEntityBehaviour> cir) {
        if (type == BeltProcessingBehaviour.TYPE && cir.getReturnValue() == null) cir.setReturnValue(Stations.find(reader, pos));
    }
}
