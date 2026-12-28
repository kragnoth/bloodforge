package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.fuel.Ichor;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class IchorClient {
    private static final ResourceLocation STILL = Bloodforge.id("block/ichor_still");
    private static final ResourceLocation FLOW = Bloodforge.id("block/ichor_flow");

    private IchorClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOW;
            }
        }, Ichor.TYPE.get()));
    }
}
