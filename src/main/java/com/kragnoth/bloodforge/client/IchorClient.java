package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.fuel.Ichor;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;

public final class IchorClient {
    private IchorClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterFluidModelsEvent event) -> event.register(new FluidModel.Unbaked(
                new Material(Bloodforge.id("block/ichor_still")), new Material(Bloodforge.id("block/ichor_flow")), null, null), Ichor.SOURCE, Ichor.FLOWING));
    }
}
