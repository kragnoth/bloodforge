package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.config.Feature;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.titammods.hephaestus_tools.event.MasteryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MasteryEvents.class, remap = false)
abstract class MasteryEventsMixin {
    /** The bonus is rolled for a bare hand, so with Silk Touch the ore block came back and the bonus came on top. */
    @WrapOperation(method = "afterBlockBreak", at = @At(value = "INVOKE", target = "Lcom/titammods/hephaestus_tools/event/MasteryEvents;canBonusDrop(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean bloodforge$notWithSilkTouch(BlockState mined, Operation<Boolean> original, ServerPlayer player, BlockPos pos, BlockState state) {
        return original.call(mined) && !(Feature.VEIN_BONUS.on() && player.getMainHandItem()
                .getEnchantmentLevel(player.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH)) > 0);
    }
}
