package com.kragnoth.bloodforge.links;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the magic crops give and feed on. The plants themselves are data. */
public final class Garden {
    private Garden() {}

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        DeferredItem<Item> meal = Feature.BLOOD_CROPS.available() ? items.registerSimpleItem("blood_meal") : null;
        DeferredItem<Item> petal = Feature.AURA_CROPS.available() ? items.registerSimpleItem("aura_petal") : null;
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().identifier().equals(Bloodforge.id("bloodforge"))) return;
            if (meal != null && Feature.BLOOD_CROPS.on()) event.accept(meal);
            if (petal != null && Feature.AURA_CROPS.on()) event.accept(petal);
        });
    }
}
