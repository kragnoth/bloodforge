package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.casting.SpoutCasting;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpoutBlockEntity.class)
abstract class SpoutBlockEntityMixin implements SpoutCasting.Spout {
    @Shadow
    SmartFluidTankBehaviour tank;

    @Override
    public FluidStack bloodforge$fluid() {
        return tank.getPrimaryHandler().getFluid().copy();
    }

    @Override
    public void bloodforge$setFluid(FluidStack fluid) {
        tank.getPrimaryHandler().setFluid(fluid);
    }

    @Inject(method = {"onItemReceived", "whenItemHeld"}, at = @At("HEAD"), cancellable = true)
    private void bloodforge$cast(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler, CallbackInfoReturnable<ProcessingResult> cir) {
        if (!ModList.get().isLoaded("hephaestus")) return;
        ProcessingResult result = SpoutCasting.work((SpoutBlockEntity) (Object) this, item, handler);
        if (result != null) cir.setReturnValue(result);
    }
}
