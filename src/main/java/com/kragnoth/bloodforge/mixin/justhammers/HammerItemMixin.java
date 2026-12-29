package com.kragnoth.bloodforge.mixin.justhammers;

import com.kragnoth.bloodforge.metal.HammerDig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pro.mikey.justhammers.HammerItem;

@Mixin(value = HammerItem.class, remap = false)
abstract class HammerItemMixin {
    @Inject(method = "causeAoe", at = @At("HEAD"), cancellable = true)
    private void bloodforge$dig(Level level, BlockPos pos, BlockState state, ItemStack hammer, LivingEntity holder, CallbackInfo info) {
        if (!HammerDig.on()) return;
        info.cancel();
        if (holder instanceof ServerPlayer player) HammerDig.swing(player, hammer, (HammerItem) (Object) this, pos);
    }
}
