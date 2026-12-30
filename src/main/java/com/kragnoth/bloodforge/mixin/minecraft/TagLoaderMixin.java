package com.kragnoth.bloodforge.mixin.minecraft;

import com.kragnoth.bloodforge.Resting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;

@Mixin(TagLoader.class)
abstract class TagLoaderMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private void bloodforge$leaveOut(ResourceManager resources, CallbackInfoReturnable<Map<ResourceLocation, List<TagLoader.EntryWithSource>>> info) {
        Resting.leaveOut(info.getReturnValue().values());
    }
}
