package com.kragnoth.bloodforge.mixin.amendments;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.LastLantern;
import net.mehvahdjukaar.amendments.client.ItemHoldingAnimationsManager;
import net.mehvahdjukaar.amendments.client.renderers.LanternRendererExtension;
import net.mehvahdjukaar.amendments.configs.ClientConfigs;
import net.mehvahdjukaar.moonlight.api.item.IThirdPersonSpecialItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemHoldingAnimationsManager.class)
abstract class ItemHoldingAnimationsManagerMixin {
    @Inject(method = "addAnimations", at = @At(value = "FIELD", target = "Lnet/mehvahdjukaar/amendments/client/ItemHoldingAnimationsManager;animAdded:Z", opcode = 179))
    private static void bloodforge$lastLantern(CallbackInfo ci) {
        if (!Feature.HELD_LANTERN.on() || !ClientConfigs.LANTERN_HOLDING.get()) return;
        var held = new LanternRendererExtension();
        IThirdPersonSpecialItemRenderer.attachToItem(LastLantern.LANTERN.get(), held);
    }
}
