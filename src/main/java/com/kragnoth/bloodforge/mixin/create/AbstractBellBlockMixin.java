package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.rite.Tolling;
import com.simibubi.create.content.equipment.bell.AbstractBellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBellBlock.class)
abstract class AbstractBellBlockMixin {
    @Inject(method = "ring", at = @At("RETURN"))
    private void bloodforge$rung(Level level, BlockPos pos, Direction direction, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && level instanceof ServerLevel server && ModList.get().isLoaded("neovitae")) Tolling.rung(server, pos);
    }
}
