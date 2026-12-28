package com.kragnoth.bloodforge.mixin.hallmarked;

import com.google.gson.JsonObject;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.hallmarked.grade.DataStore;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DataStore.class)
abstract class DataStoreMixin {
    @ModifyReturnValue(method = "requiredModsPresent", at = @At("RETURN"))
    private static boolean bloodforge$switch(boolean present, JsonObject json) {
        return present && (Feature.ALLOY_INLAYS.on() || !GsonHelper.getAsString(json, "name", "").startsWith("bloodforge.inlay."));
    }
}
