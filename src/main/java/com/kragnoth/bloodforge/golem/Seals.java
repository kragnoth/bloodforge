package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;

/** Registers every seal whenever Thaumaturge is there, resting where the mod it works for is missing. */
public final class Seals {
    static final ResourceLocation THAUMATURGE_TAB = ResourceLocation.fromNamespaceAndPath("thaumaturge", "thaumaturge");

    private Seals() {}

    public static void register(IEventBus modBus) {
        ErrandBehavior.register();
        if (Feature.GARDENER_SEAL.available()) GolemFarming.register(modBus);
        else RestingSeals.registerFarming(modBus);
        if (Feature.ACOLYTE_SEAL.available()) AcolyteSeal.register(modBus);
        else RestingSeals.registerAcolyte(modBus);
    }
}
