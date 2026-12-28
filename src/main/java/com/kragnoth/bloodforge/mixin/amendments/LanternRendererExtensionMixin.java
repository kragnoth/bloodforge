package com.kragnoth.bloodforge.mixin.amendments;

import com.kragnoth.bloodforge.lantern.HeldLantern;
import com.kragnoth.bloodforge.lantern.LanternItem;
import net.mehvahdjukaar.amendments.client.renderers.LanternRendererExtension;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LanternRendererExtension.class)
abstract class LanternRendererExtensionMixin {
    @Inject(method = "lanternState", at = @At("HEAD"), cancellable = true)
    private static void bloodforge$lastLantern(ItemStack stack, CallbackInfoReturnable<BlockState> cir) {
        if (stack.getItem() instanceof LanternItem) cir.setReturnValue(HeldLantern.of(stack));
    }
}
