package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.metal.Alloys;
import com.titammods.titamlib.client.FluidModels;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;

public final class AlloyClient {
    private AlloyClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterFluidModelsEvent event) -> {
            var model = FluidModels.tinted(texture("molten_metal"), texture("molten_metal_flow"));
            Alloys.ALL.values().forEach(forms -> FluidModels.register(event, model, forms.molten()));
        });
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("hephaestus", "fluid/liquid/" + name);
    }
}
