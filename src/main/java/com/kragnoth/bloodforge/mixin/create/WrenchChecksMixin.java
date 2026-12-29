package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.metal.Wrenchbrella;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Where Create asks for its own wrench by name, the Wrenchbrella's hook counts too. */
@Mixin(targets = {
        "com.simibubi.create.content.contraptions.AbstractContraptionEntity",
        "com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour",
        "com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock",
        "com.simibubi.create.content.contraptions.glue.SuperGlueHandler",
        "com.simibubi.create.content.contraptions.minecart.MinecartCouplingItem",
        "com.simibubi.create.content.contraptions.minecart.MinecartEvents",
        "com.simibubi.create.content.contraptions.mounted.MinecartContraptionItem",
        "com.simibubi.create.content.contraptions.wrench.RadialWrenchMenuSubmitPacket",
        "com.simibubi.create.content.decoration.girder.GirderBlock",
        "com.simibubi.create.content.equipment.blueprint.BlueprintEntity",
        "com.simibubi.create.content.equipment.wrench.WrenchEventHandler",
        "com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock",
        "com.simibubi.create.content.kinetics.crank.ValveHandleBlock",
        "com.simibubi.create.content.kinetics.deployer.DeployerBlock",
        "com.simibubi.create.content.kinetics.deployer.DeployerMovingInteraction",
        "com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlock",
        "com.simibubi.create.content.logistics.depot.EjectorBlock",
        "com.simibubi.create.content.logistics.packager.PackagerBlock",
        "com.simibubi.create.content.redstone.diodes.BrassDiodeBlock",
        "com.simibubi.create.content.redstone.diodes.ToggleLatchBlock",
        "com.simibubi.create.content.redstone.link.LinkHandler",
        "com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock",
        "com.simibubi.create.content.trains.bogey.AbstractBogeyBlock",
        "com.simibubi.create.content.trains.station.StationBlock"
})
abstract class WrenchChecksMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean bloodforge$wrenchbrella(ItemStack stack, Object item, Operation<Boolean> is) {
        return is.call(stack, item) || item == AllItems.WRENCH.get() && Wrenchbrella.wrenches(stack);
    }
}
