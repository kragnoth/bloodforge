package com.kragnoth.bloodforge.fuel;

import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.warp.WarpLedger;
import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Purifying fluid from an open pipe slowly eases the temporary warp of whoever stands in it. */
public final class PurifyingPipe {
    private static final int EVERY = 200;

    private PurifyingPipe() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> OpenPipeEffectHandler.REGISTRY.register(
                BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("thaumaturge", "purifying")), (level, area, fluid) -> {
                    if (level.isClientSide() || !Feature.PURIFYING_PIPE.on()) return;
                    for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
                        var data = player.getPersistentData();
                        if (level.getGameTime() < data.getLongOr("bloodforge_purified", 0)) continue;
                        data.putLong("bloodforge_purified", level.getGameTime() + EVERY);
                        if (WarpLedger.state(player).get(WarpType.TEMPORARY) > 0) Deeds.done(player, "eased_warp");
                        WarpLedger.change(player, -1, WarpType.TEMPORARY);
                    }
                })));
    }
}
