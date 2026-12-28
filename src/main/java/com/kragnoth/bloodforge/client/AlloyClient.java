package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.metal.Alloys;
import com.titammods.titamlib.client.FluidModels;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

public final class AlloyClient {
    private AlloyClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) -> {
            var model = FluidModels.tinted(texture("molten_metal"), texture("molten_metal_flow"));
            Alloys.ALL.values().forEach(forms -> FluidModels.register(event, model, forms.molten()));
        });
        modBus.addListener((RegisterColorHandlersEvent.Item event) ->
                Alloys.ALL.values().forEach(forms -> event.register(new DynamicFluidContainerModel.Colors(), forms.molten().bucket)));
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("hephaestus", "fluid/liquid/" + name);
    }
}
