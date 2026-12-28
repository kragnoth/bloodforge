package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.casting.Slates;
import com.kragnoth.bloodforge.config.Feature;
import com.titammods.titamlib.fluid.FluidSet;
import com.titammods.titamlib.fluid.HotFluidType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumMap;
import java.util.Map;

public final class Alloys {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Bloodforge.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Bloodforge.MOD_ID);
    private static final FluidSet.Registers FLUIDS = new FluidSet.Registers(
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bloodforge.MOD_ID),
            DeferredRegister.create(Registries.FLUID, Bloodforge.MOD_ID), BLOCKS, ITEMS);

    public record Forms(DeferredItem<Item> ingot, DeferredItem<Item> nugget, DeferredItem<Item> plate, DeferredBlock<Block> block, FluidSet molten) {}

    public static final Map<Alloy, Forms> ALL = new EnumMap<>(Alloy.class);

    private Alloys() {}

    public static void register(IEventBus modBus) {
        for (Alloy alloy : Alloy.values()) {
            if (alloy.available()) ALL.put(alloy, forms(alloy));
        }
        TABS.register("bloodforge", () -> CreativeModeTab.builder().title(Component.translatable("bloodforge.configuration.title"))
                .icon(() -> ALL.values().iterator().next().ingot().toStack())
                .displayItems((parameters, output) -> {
                    if (Feature.SLATE_LINE.on()) output.accept(Slates.SEARED.get());
                    if (!Feature.ALLOYS.on()) return;
                    for (Forms forms : ALL.values()) {
                        output.accept(forms.ingot());
                        output.accept(forms.nugget());
                        output.accept(forms.plate());
                        output.accept(forms.block());
                        output.accept(forms.molten().bucket);
                    }
                }).build());
        FLUIDS.types().register(modBus);
        FLUIDS.fluids().register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        if (!ALL.isEmpty()) TABS.register(modBus);
    }

    private static Forms forms(Alloy alloy) {
        String name = alloy.id();
        var block = BLOCKS.registerSimpleBlock(name + "_block", BlockBehaviour.Properties.of().strength(5, 1200).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops());
        ITEMS.registerSimpleBlockItem(block);
        return new Forms(ITEMS.registerSimpleItem(name + "_ingot"), ITEMS.registerSimpleItem(name + "_nugget"), ITEMS.registerSimpleItem(name + "_plate"), block,
                new FluidSet(FLUIDS, "molten_" + name, "flowing_molten_" + name, () -> new HotFluidType(
                        HotFluidType.lavaLike().temperature(alloy.temperature).density(2000).viscosity(10000).lightLevel(10), alloy.color), 10));
    }
}
