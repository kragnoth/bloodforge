package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.lantern.Flame;
import com.kragnoth.bloodforge.lantern.LastLantern;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class LanternClient {
    private LanternClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(LastLantern.LANTERN.get(), Bloodforge.id("lantern_flame"),
                (stack, level, holder, seed) -> stack.getOrDefault(LastLantern.FLAME, Flame.NONE).ordinal() / 4f)));
    }
}
