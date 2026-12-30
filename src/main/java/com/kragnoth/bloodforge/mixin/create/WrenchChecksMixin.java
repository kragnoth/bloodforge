package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.metal.Wrenchbrella;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Where Create asks for its own wrench by name, the Wrenchbrella's hook counts too. */
@Mixin(value = ItemProviderEntry.class, remap = false)
abstract class WrenchChecksMixin {
    @ModifyReturnValue(method = "isIn", at = @At("RETURN"))
    private boolean bloodforge$wrenchbrella(boolean is, ItemStack stack) {
        return is || Wrenchbrella.wrenches(stack) && (Object) this == AllItems.WRENCH;
    }
}
