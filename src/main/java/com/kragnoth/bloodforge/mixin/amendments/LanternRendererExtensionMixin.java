package com.kragnoth.bloodforge.mixin.amendments;

import com.kragnoth.bloodforge.lantern.HeldLantern;
import com.kragnoth.bloodforge.lantern.LanternItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mehvahdjukaar.amendments.client.renderers.LanternRendererExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Amendments changed this method's arguments in 2.3. */
@Mixin(LanternRendererExtension.class)
abstract class LanternRendererExtensionMixin {
    @Group(name = "bloodforge$lantern", min = 1, max = 1)
    @Inject(method = "renderLanternModel(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void bloodforge$lastLantern(LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light, CallbackInfo ci) {
        if (bloodforge$draw(stack, pose, buffer, light)) ci.cancel();
    }

    @Group(name = "bloodforge$lantern", min = 1, max = 1)
    @Inject(method = "renderLanternModel(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZ)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void bloodforge$lastLantern(LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light, boolean left, CallbackInfo ci) {
        if (bloodforge$draw(stack, pose, buffer, light)) ci.cancel();
    }

    @Unique
    private static boolean bloodforge$draw(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!(stack.getItem() instanceof LanternItem)) return false;
        pose.pushPose();
        pose.translate(-0.5f, -0.5f, -0.5f);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(HeldLantern.of(stack), pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        return true;
    }
}
