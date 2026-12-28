package com.kragnoth.bloodforge.links;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.block.loam.LoamVariantBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Grave soil that raises another mod's monsters in place of the biome's. */
public final class Loams {
    private static final List<Loam> ALL = new ArrayList<>();

    private Loams() {}

    private record Loam(Feature feature, String item, DeferredBlock<LoamVariantBlock> block, Map<String, Integer> monsters) {}

    public static void register(IEventBus modBus) {
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(Bloodforge.MOD_ID);
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        add(blocks, items, Feature.TAINTED_LOAM, "thaumaturge:tainted_goo", MapColor.COLOR_PURPLE,
                Map.of("thaumaturge:taint_crawler", 10, "thaumaturge:taint_swarm", 3, "thaumaturge:taint_pig", 3, "thaumaturge:taint_sheep", 3));
        add(blocks, items, Feature.DEMON_LOAM, "neovitae:raw_crystal_shard", MapColor.COLOR_RED,
                Map.of("neovitae:daemonium_animaris", 10, "neovitae:daemonium_cruoris", 6, "neovitae:daemonium_pestis", 6, "neovitae:daemonium_rancoris", 3));
        blocks.register(modBus);
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().location().equals(Bloodforge.id("bloodforge"))) return;
            for (Loam loam : ALL) if (loam.feature.on()) event.accept(loam.block);
        });
        NeoForge.EVENT_BUS.addListener(Loams::spawns);
    }

    private static void add(DeferredRegister.Blocks blocks, DeferredRegister.Items items, Feature feature, String item, MapColor color, Map<String, Integer> monsters) {
        if (!feature.available()) return;
        var block = blocks.registerBlock(feature.getSerializedName(), props -> new LoamVariantBlock(props, LoamKind.GRAVE),
                BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SOIL).mapColor(color).strength(0.5f).randomTicks().isValidSpawn((state, level, pos, type) -> false));
        items.registerSimpleBlockItem(block);
        ALL.add(new Loam(feature, item, block, monsters));
    }

    public static @Nullable Block conversion(ItemStack stack, @Nullable Block theirs) {
        for (Loam loam : ALL) {
            if (loam.feature.on() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(loam.item)) return loam.block.get();
        }
        return theirs;
    }

    private static void spawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER) return;
        var soil = event.getLevel().getBlockState(event.getPos().below());
        for (Loam loam : ALL) {
            if (!soil.is(loam.block.get()) || !loam.feature.on()) continue;
            List.copyOf(event.getSpawnerDataList()).forEach(event::removeSpawnerData);
            loam.monsters.forEach((id, weight) -> BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id))
                    .ifPresent(type -> event.addSpawnerData(new SpawnerData(type, weight, 1, 1))));
        }
    }
}
