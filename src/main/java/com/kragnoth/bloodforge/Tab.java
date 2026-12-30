package com.kragnoth.bloodforge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.casting.Slates;
import com.kragnoth.bloodforge.metal.Alloys;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bloodforge's creative tab. It holds only what can be had with the mods that are here. */
final class Tab {
    private Tab() {}

    static void register(IEventBus modBus) {
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Bloodforge.MOD_ID);
        tabs.register("bloodforge", () -> CreativeModeTab.builder().title(Component.translatable("bloodforge.configuration.title"))
                .icon(() -> Feature.ALLOYS.available() && !Alloys.ALL.isEmpty() ? Alloys.ALL.values().iterator().next().ingot().toStack() : new ItemStack(Feature.UMBRELLAS.available() ? BuiltInRegistries.ITEM.get(Bloodforge.id("iron_umbrella")) : Items.IRON_AXE))
                .displayItems((parameters, output) -> {
                    if (Feature.SLATE_LINE.on()) output.accept(Slates.SEARED.get());
                    if (Feature.ALLOYS.on()) Alloys.show(output);
                }).build());
        tabs.register(modBus);
    }
}
