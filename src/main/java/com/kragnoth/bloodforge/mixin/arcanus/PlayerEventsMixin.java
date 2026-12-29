package com.kragnoth.bloodforge.mixin.arcanus;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.fix.Soulbound;
import com.stal111.forbidden_arcanus.common.event.PlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerEvents.class, remap = false)
abstract class PlayerEventsMixin {
    /** Leaving the End counts as a respawn too. */
    @Inject(method = "onPlayerRespawn", at = @At("HEAD"), cancellable = true)
    private void bloodforge$once(PlayerEvent.PlayerRespawnEvent event, CallbackInfo info) {
        if (!Feature.SOULBOUND.on()) return;
        if (event.getEntity() instanceof ServerPlayer player) Soulbound.giveBack(player);
        info.cancel();
    }
}
