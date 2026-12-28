package com.kragnoth.bloodforge.mixin.arsenal;

import net.minecraft.world.item.Item;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.kragnoth.bloodforge.metal.AlloyRounds;
import com.kragnoth.creativeengineering.content.arsenal.GunItem;
import com.kragnoth.creativeengineering.registry.ModArsenal;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GunItem.class)
abstract class GunItemMixin {
    @ModifyReturnValue(method = "chooseAmmo", at = @At("RETURN"))
    private static Item bloodforge$oneTip(Item chosen, @Local(argsOnly = true) ItemStack gun) {
        if (!ModList.get().isLoaded("neovitae")) return chosen;
        return AlloyRounds.choose(chosen, gun.getOrDefault(ModArsenal.AMMO_TYPE.get(), GunItem.stats(gun).ammo().get()), GunItem.loaded(gun) == 0);
    }

    @WrapOperation(method = "discharge", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean bloodforge$tip(ServerLevel level, Entity bullet, Operation<Boolean> add, @Local(argsOnly = true) ItemStack gun) {
        if (ModList.get().isLoaded("neovitae")) AlloyRounds.load(bullet, gun.get(ModArsenal.AMMO_TYPE.get()));
        return add.call(level, bullet);
    }
}
