package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.config.Feature;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.titammods.common.blockentities.module.EntityMeltingModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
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

    /** The part of the damage that got through. A killing blow counts in full. */
    @WrapOperation(method = "interactWithEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean bloodforge$harm(LivingEntity mob, ServerLevel level, DamageSource source, float damage, Operation<Boolean> hurt, @Share("harm") LocalFloatRef harm) {
        float before = mob.getHealth();
        boolean hit = hurt.call(mob, level, source, damage);
        harm.set(mob.isDeadOrDying() || damage <= 0 ? 1 : Math.clamp((before - mob.getHealth()) / damage, 0, 1));
        return hit;
    }

    @WrapOperation(method = "interactWithEntities", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int bloodforge$bled(IFluidHandler tank, FluidStack fluid, IFluidHandler.FluidAction action, Operation<Integer> fill, @Share("harm") LocalFloatRef harm) {
        if (Feature.MELT_BY_HARM.on()) fluid = fluid.copyWithAmount((int) (fluid.getAmount() * harm.get() + 0.01F));
        if (fluid.isEmpty()) return 0;
        int filled = fill.call(tank, fluid, action);
        if (filled > 0 && BuiltInRegistries.FLUID.getKey(fluid.getFluid()).getNamespace().equals("neovitae")) Deeds.near(parent.getLevel(), parent.getBlockPos(), "melted_mob");
        return filled;
    }
}
