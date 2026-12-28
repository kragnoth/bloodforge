package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.Deeds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.titammods.common.blockentities.module.EntityMeltingModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityMeltingModule.class)
@SuppressWarnings("removal")
abstract class EntityMeltingModuleMixin {
    @Shadow
    @Final
    private EntityMeltingModule.SmelteryParent parent;

    @WrapOperation(method = "interactWithEntities", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int bloodforge$bled(IFluidHandler tank, FluidStack fluid, IFluidHandler.FluidAction action, Operation<Integer> fill) {
        int filled = fill.call(tank, fluid, action);
        if (filled > 0 && BuiltInRegistries.FLUID.getKey(fluid.getFluid()).getNamespace().equals("neovitae")) Deeds.near(parent.getLevel(), parent.getBlockPos(), "melted_mob");
        return filled;
    }
}
