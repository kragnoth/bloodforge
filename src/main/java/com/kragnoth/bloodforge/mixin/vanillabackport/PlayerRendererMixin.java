package com.kragnoth.bloodforge.mixin.vanillabackport;

import com.kragnoth.bloodforge.metal.Umbrella;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla Backport levels every spear in the arms; an open umbrella is held up like a shield. */
@Mixin(value = PlayerRenderer.class, priority = 1500)
abstract class PlayerRendererMixin {
    @ModifyReturnValue(method = "getArmPose", at = @At("RETURN"))
    private static HumanoidModel.ArmPose bloodforge$raised(HumanoidModel.ArmPose pose, AbstractClientPlayer player, InteractionHand hand) {
        return Umbrella.raised(player) && player.getUsedItemHand() == hand ? HumanoidModel.ArmPose.BLOCK : pose;
    }
}
