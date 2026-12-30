package com.kragnoth.bloodforge.client;

import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.metal.Hammers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Sentient hammers glow while they are awake. */
public final class HammerClient {
    private HammerClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            for (Hammers.Size size : Hammers.Size.values()) {
                ItemProperties.register(BuiltInRegistries.ITEM.get(Bloodforge.id(Hammers.name(Hammers.Metal.SENTIENT, size))), ResourceLocation.fromNamespaceAndPath("neovitae", "sigil_activated"),
                        (stack, level, holder, seed) -> stack.getOrDefault(NVDataComponents.SIGIL_ACTIVATED.get(), false) ? 1 : 0);
            }
        }));
    }
}
