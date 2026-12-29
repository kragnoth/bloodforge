package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.metal.Wrenchbrella;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link WrenchChecksMixin}, on the player's side. */
@Mixin(targets = {
        "com.simibubi.create.content.contraptions.chassis.ChassisRangeDisplay",
        "com.simibubi.create.content.contraptions.wrench.RadialWrenchHandler",
        "com.simibubi.create.content.decoration.girder.GirderWrenchBehavior",
        "com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler",
        "com.simibubi.create.content.logistics.depot.EjectorTargetHandler",
        "com.simibubi.create.content.logistics.packagePort.PackagePortTargetSelectionHandler",
        "com.simibubi.create.content.trains.entity.TrainRelocatorClient",
        "com.simibubi.create.content.trains.track.CurvedTrackInteraction"
})
abstract class WrenchChecksClientMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean bloodforge$wrenchbrella(ItemStack stack, Object item, Operation<Boolean> is) {
        return is.call(stack, item) || item == AllItems.WRENCH.get() && Wrenchbrella.wrenches(stack);
    }
}
